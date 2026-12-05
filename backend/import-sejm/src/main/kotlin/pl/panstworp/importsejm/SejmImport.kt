package pl.panstworp.importsejm

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import pl.panstworp.domain.LegislativeProcess
import pl.panstworp.domain.Proposer
import pl.panstworp.domain.Stage
import pl.panstworp.domain.Voting
import pl.panstworp.domain.hasActivityIn
import pl.panstworp.domain.keyDates
import pl.panstworp.domain.projectStatus
import pl.panstworp.importcore.RawFetcher
import pl.panstworp.importcore.SourceException
import pl.panstworp.persistence.ImportRuns
import pl.panstworp.persistence.Processes
import pl.panstworp.persistence.RawResponses
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

const val SEJM = "sejm"

/**
 * Import procesów legislacyjnych z API Sejmu w dwóch krokach (ADR-0001):
 * [fetch] zapisuje surowe odpowiedzi, [derive] wyprowadza z nich procesy i da się uruchomić ponownie bez pobierania.
 */
class SejmImport(
    private val fetcher: RawFetcher,
    private val raw: RawResponses,
    private val processes: Processes,
    private val runs: ImportRuns,
    private val baseUrl: String = "https://api.sejm.gov.pl",
) {
    /** Pobiera listę projektów ustaw kadencji i szczegóły tych, które mogły mieć etap w danym roku. */
    suspend fun fetch(runId: Long, term: Int, year: Int) {
        val list = fetcher.fetch(runId, SEJM, "processes/term$term", "$baseUrl/sejm/term$term/processes?documentType=projekt%20ustawy&limit=5000")
        // Proces z etapem w roku ma changeDate co najmniej z tego roku; reszty nie pobieramy.
        val candidates = Json.parseToJsonElement(list.body.decodeToString()).jsonArray
            .map { it.jsonObject }
            .filter { (it.str("changeDate") ?: "") >= "$year-01-01" }
            .mapNotNull { it.str("number") }
        for (number in candidates) {
            try {
                val detail = fetcher.fetch(runId, SEJM, processResource(term, number), "$baseUrl/sejm/term$term/processes/$number")
                // 200 z treścią inną niż JSON (np. strona przerwy technicznej) ma być błędem, a nie cichym brakiem procesu.
                if (!detail.json) throw SourceException("odpowiedź nie jest JSON-em: ${'$'}{detail.body.decodeToString().take(80)}")
            } catch (e: Exception) {
                runs.addError(runId, "druk $number", e.message ?: e.toString())
            }
        }
    }

    /** Wyprowadza procesy z aktywnością w [year] z najnowszych zapisanych odpowiedzi; zwraca ich liczbę. */
    fun derive(runId: Long?, term: Int, year: Int): Int {
        var count = 0
        for (stored in raw.latestJson(SEJM, "process/term$term/")) {
            val number = stored.resource.substringAfterLast('/')
            try {
                val json = Json.parseToJsonElement(stored.body).jsonObject
                val stages = parseStages(json["stages"] as? JsonArray)
                if (!hasActivityIn(stages, year)) continue
                val title = json.str("title") ?: error("brak tytułu")
                processes.upsert(
                    LegislativeProcess(
                        term = term,
                        number = number,
                        title = title,
                        proposer = Proposer.fromTitle(title),
                        keyDates = keyDates(stages),
                        changedAt = json.str("changeDate")?.let { LocalDateTime.parse(it).atZone(WARSAW).toInstant() },
                        status = projectStatus(stages),
                        eli = json.str("ELI"),
                    ),
                    stages,
                    stored.id,
                    stored.fetchedAt,
                )
                count++
            } catch (e: Exception) {
                if (runId != null) runs.addError(runId, "druk $number", "wyprowadzenie: ${e.message ?: e}")
            }
        }
        return count
    }

    private fun parseStages(array: JsonArray?): List<Stage> = array.orEmpty().map { el ->
        val o = el.jsonObject
        Stage(
            date = o.str("date")?.let { LocalDate.parse(it.take(10)) },
            type = o.str("stageType"),
            name = o.str("stageName") ?: "",
            decision = o.str("decision"),
            printNumber = o.str("printNumber"),
            voting = (o["voting"] as? JsonObject)?.let { Voting(it.int("yes"), it.int("no"), it.int("abstain")) },
            children = parseStages(o["children"] as? JsonArray),
        )
    }

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
    private fun JsonObject.int(key: String): Int = (this[key] as? JsonPrimitive)?.intOrNull ?: error("głosowanie bez pola $key")

    companion object {
        private val WARSAW = ZoneId.of("Europe/Warsaw")
        fun processResource(term: Int, number: String) = "process/term$term/$number"
    }
}

