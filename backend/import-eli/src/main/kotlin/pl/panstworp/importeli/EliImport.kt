package pl.panstworp.importeli

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import pl.panstworp.domain.LegalAct
import pl.panstworp.importcore.RawFetcher
import pl.panstworp.importcore.SourceException
import pl.panstworp.persistence.ImportRuns
import pl.panstworp.persistence.LegalActSource
import pl.panstworp.persistence.Processes
import pl.panstworp.persistence.RawResponses
import pl.panstworp.persistence.StoredJson
import java.time.LocalDate

const val ELI = "eli"

/**
 * Import ELI dla procesów z adresem ELI w dwóch krokach (ADR-0001): [fetch] zapisuje surowe odpowiedzi aktów,
 * [derive] wyprowadza z nich ustawę i akty zmieniane z dniem wejścia w życie.
 */
class EliImport(
    private val fetcher: RawFetcher,
    private val raw: RawResponses,
    private val processes: Processes,
    private val runs: ImportRuns,
    private val baseUrl: String = "https://api.sejm.gov.pl",
) {
    /** Pobiera ustawę, akty przez nią zmieniane i, dla obwieszczenia z tekstem jednolitym, akt bazowy. */
    suspend fun fetch(runId: Long, term: Int) {
        val fetched = mutableMapOf<String, JsonObject>()
        suspend fun act(eli: String): JsonObject = fetched.getOrPut(eli) {
            val response = fetcher.fetch(runId, ELI, actResource(eli), "$baseUrl/eli/acts/$eli")
            if (!response.json) throw SourceException("odpowiedź ELI nie jest JSON-em: ${response.body.decodeToString().take(80)}")
            Json.parseToJsonElement(response.body.decodeToString()).jsonObject
        }
        // shortcut: każdy przebieg pobiera ELI wszystkich ustaw od nowa (ok. 100 ustaw w roku); przyrostowo w zgłoszeniu 08 (harmonogram)
        for ((number, eli) in processes.eliAddresses(term)) {
            try {
                for (ref in act(eli).refs(AMENDED)) {
                    act(ref.id).refs(CONSOLIDATED_FOR).firstOrNull()?.let { act(it.id) }
                }
            } catch (e: Exception) {
                runs.addError(runId, "druk $number", "ELI: ${e.message ?: e}")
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
                if (runId != null) runs.addError(runId, "druk $number", "wyprowadzenie ELI: ${e.message ?: e}")
            }
        }
        return count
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
        private const val AMENDED = "Akty zmienione"
        private const val CONSOLIDATED_FOR = "Tekst jednolity dla aktu"
        private const val EXECUTIVE_ACTS = "Akty wykonawcze"
        private const val TRIBUNAL_RULINGS = "Orzeczenie TK"

        fun actResource(eli: String) = "act/$eli"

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
        private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
    }
}
