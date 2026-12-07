package pl.panstworp.importeli

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import pl.panstworp.domain.LegalAct
import pl.panstworp.importcore.RawFetcher
import pl.panstworp.importcore.addError
import pl.panstworp.importcore.progress
import pl.panstworp.importcore.str
import pl.panstworp.importsejm.SEJM
import pl.panstworp.importsejm.SejmImport
import pl.panstworp.persistence.ImportRuns
import pl.panstworp.persistence.LegalActSource
import pl.panstworp.persistence.Processes
import pl.panstworp.persistence.RawResponses
import pl.panstworp.persistence.StoredJson
import java.time.Clock
import java.time.LocalDate
import org.slf4j.LoggerFactory

const val ELI = "eli"

/**
 * Import ELI dla procesów z adresem ELI w dwóch krokach (ADR-0001): [fetch] zapisuje surowe odpowiedzi aktów,
 * [derive] wyprowadza z nich ustawę i akty zmieniane z dniem wejścia w życie. Dla projektów bez adresu ELI to samo
 * robi z aktami przywołanymi w tekście projektu (DOCX pobrany przez [SejmImport.fetchBillTexts]).
 */
class EliImport(
    private val fetcher: RawFetcher,
    private val raw: RawResponses,
    private val processes: Processes,
    private val runs: ImportRuns,
    private val baseUrl: String = "https://api.sejm.gov.pl",
    private val clock: Clock = Clock.systemUTC(),
) {
    /**
     * Pobiera ustawę, akty przez nią zmieniane i, dla obwieszczenia z tekstem jednolitym, akt bazowy. Akty już zapisane
     * bierze z surowych kopii, więc kolejny przebieg pyta ELI tylko o ustawy z nowym adresem ELI, ustawy jeszcze „niedojrzałe”
     * i nowe akty przywołane.
     */
    suspend fun fetch(runId: Long, term: Int) {
        // shortcut: zapisany akt przywołany lub zmieniany nie jest pobierany ponownie (status i liczba aktów wykonawczych się starzeją);
        // odświeżać okresowo, gdy UI pokaże je jako bieżące. Własny akt ustawy pobieramy ponownie, dopóki nie ma „Akty zmienione” albo nie wszedł w życie.
        val fetched = raw.latestJson(ELI, "act/").associateTo(mutableMapOf()) {
            it.resource.removePrefix("act/") to Json.parseToJsonElement(it.body).jsonObject
        }
        suspend fun act(eli: String): JsonObject = fetched.getOrPut(eli) {
            fetcher.fetch(runId, ELI, actResource(eli), "$baseUrl/eli/acts/$eli").requireJson("odpowiedź ELI").jsonObject
        }
        val today = LocalDate.now(clock)
        val laws = processes.eliAddresses(term)
        for ((i, entry) in laws.entries.withIndex()) {
            val (number, eli) = entry
            log.progress("Ustawy z adresem ELI", i + 1, laws.size)
            try {
                fetched[eli]?.let { stored ->
                    val inForce = stored.str("entryIntoForce")?.let(LocalDate::parse)?.let { it <= today } == true
                    if (stored.refs(AMENDED).isEmpty() || !inForce) fetched.remove(eli)
                }
                for (ref in act(eli).refs(AMENDED)) {
                    act(ref.id).refs(CONSOLIDATED_FOR).firstOrNull()?.let { act(it.id) }
                }
            } catch (e: Exception) {
                runs.addError(log, runId, "druk $number", e, prefix = "ELI: ")
            }
        }
        val texts = billTexts(term)
        for ((i, entry) in texts.entries.withIndex()) {
            val (number, text) = entry
            log.progress("Akty przywołane w projektach", i + 1, texts.size)
            try {
                for (address in citedAddresses(text)) {
                    act(address).refs(CONSOLIDATED_FOR).firstOrNull()?.let { act(it.id) }
                }
            } catch (e: Exception) {
                runs.addError(log, runId, "druk $number", e, prefix = "ELI (akty przywołane): ")
            }
        }
    }

    /** Wyprowadza ustawy i akty zmieniane z najnowszych zapisanych odpowiedzi; zwraca liczbę ustaw. */
    fun derive(runId: Long?, term: Int): Int {
        val acts = raw.latestJson(ELI, "act/").associateBy { it.resource.removePrefix("act/") }
        var count = 0
        for ((number, eli) in processes.eliAddresses(term)) {
            val law = acts[eli] ?: continue
            try {
                val amended = parse(law).refs(AMENDED).map { ref ->
                    val target = resolveConsolidated(acts[ref.id] ?: error("brak odpowiedzi ELI dla aktu ${ref.id}"), acts)
                    target.toSource() to ref.date
                }
                processes.saveLaw(term, number, law.toSource(), amended)
                count++
            } catch (e: Exception) {
                runs.addError(log, runId, "druk $number", e, prefix = "wyprowadzenie ELI: ")
            }
        }
        for ((number, text) in billTexts(term)) {
            try {
                processes.saveCitations(term, number, resolveCited(citedAddresses(text), acts).map { it.toSource() })
            } catch (e: Exception) {
                runs.addError(log, runId, "druk $number", e, prefix = "wyprowadzenie aktów przywołanych: ")
            }
        }
        return count
    }

    /** Teksty projektów bez adresu ELI: numer druku → tekst (ustawa ogłoszona bierze akty z ELI, nie z tekstu). */
    private fun billTexts(term: Int): Map<String, String> {
        val withoutEli = processes.numbersWithoutEli(term)
        return raw.latestFiles(SEJM, SejmImport.billTextResource(term, ""))
            .map { it.resource.substringAfterLast('/') to it }
            .filter { it.first in withoutEli }
            .associate { (number, file) -> number to SejmImport.billText(file.body) }
    }

    private fun StoredJson.toSource(): LegalActSource {
        val json = parse(this)
        return LegalActSource(
            LegalAct(
                eli = resource.removePrefix("act/"),
                title = json.str("title") ?: error("akt bez tytułu"),
                publishedIn = json.str("displayAddress"),
                status = json.str("status"),
                promulgatedOn = json.str("promulgation")?.let(LocalDate::parse),
                entryIntoForce = json.str("entryIntoForce")?.let(LocalDate::parse),
                executiveActs = json.refs(EXECUTIVE_ACTS).size,
                tribunalRulings = json.refs(TRIBUNAL_RULINGS).size,
                isapId = json.str("address"),
            ),
            id,
        )
    }

    companion object {
        private val log = LoggerFactory.getLogger(EliImport::class.java)
        private const val AMENDED = "Akty zmienione"
        private const val CONSOLIDATED_FOR = "Tekst jednolity dla aktu"
        private const val EXECUTIVE_ACTS = "Akty wykonawcze"
        private const val TRIBUNAL_RULINGS = "Orzeczenie TK"

        fun actResource(eli: String) = "act/$eli"

        // (?U): \s obejmuje twardą spację, której Word używa w „2026 r.”
        private val DU_CITATION = Regex("""(?U)Dz\.\s*U\.\s*z\s*(\d{4})\s*r\.\s*poz\.\s*(\d+)""")

        /**
         * Adresy ELI z przywołań „Dz. U. z RRRR r. poz. N” w tekście projektu, bez powtórzeń.
         * shortcut: pomija „Dz. U. poz. N” bez roku i kolejne pozycje po „i”/„,” (nowelizacje tekstu jednolitego); rozszerzyć, gdy zabraknie aktów.
         */
        internal fun citedAddresses(text: String): List<String> =
            DU_CITATION.findAll(text).map { "DU/${it.groupValues[1]}/${it.groupValues[2]}" }.distinct().toList()

        /** Akty przywołane po rozwiązaniu obwieszczeń; dwa przywołania tego samego aktu dają jeden akt. */
        internal fun resolveCited(addresses: List<String>, acts: Map<String, StoredJson>): List<StoredJson> =
            addresses.map { resolveConsolidated(acts[it] ?: error("brak odpowiedzi ELI dla aktu $it"), acts) }.distinctBy { it.id }

        /** Obwieszczenie z tekstem jednolitym zastępuje akt bazowy, który ujednolica; inne akty bez zmian. */
        internal fun resolveConsolidated(act: StoredJson, acts: Map<String, StoredJson>): StoredJson {
            val base = parse(act).refs(CONSOLIDATED_FOR).firstOrNull() ?: return act
            return acts[base.id] ?: error("brak odpowiedzi ELI dla aktu bazowego ${base.id}")
        }

        private fun parse(stored: StoredJson) = Json.parseToJsonElement(stored.body).jsonObject
        private class Ref(val id: String, val date: LocalDate?)
        private fun JsonObject.refs(kind: String): List<Ref> =
            ((this["references"] as? JsonObject)?.get(kind) as? JsonArray).orEmpty().map {
                val o = it.jsonObject
                Ref(o.str("id") ?: error("odesłanie bez id"), o.str("date")?.let(LocalDate::parse))
            }
    }
}
