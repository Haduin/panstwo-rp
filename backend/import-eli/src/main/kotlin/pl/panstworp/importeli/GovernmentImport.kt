package pl.panstworp.importeli

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.slf4j.LoggerFactory
import pl.panstworp.domain.ministerRoles
import pl.panstworp.importcore.PdfText
import pl.panstworp.importcore.PdftotextLayout
import pl.panstworp.importcore.RawFetcher
import pl.panstworp.importcore.SourceException
import pl.panstworp.importcore.recordOrNull
import pl.panstworp.importcore.isPdf
import pl.panstworp.importcore.str
import pl.panstworp.persistence.repositories.GovernmentRepository
import pl.panstworp.persistence.repositories.ImportRunRepository
import pl.panstworp.persistence.repositories.RawResponseRepository
import java.net.URLEncoder
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlin.text.Charsets.UTF_8

/**
 * Skład Rady Ministrów z postanowień Prezydenta w Monitorze Polskim, w dwóch krokach (ADR-0001): [fetch] zapisuje strony wyszukiwarki ELI
 * i PDF-y postanowień, [derive] odtwarza z nich urzędy ministrów w czasie.
 */
class GovernmentImport(
    private val fetcher: RawFetcher,
    private val raw: RawResponseRepository,
    private val government: GovernmentRepository,
    private val runs: ImportRunRepository,
    private val pdfText: PdfText = PdftotextLayout,
    private val baseUrl: String = "https://api.sejm.gov.pl",
    private val clock: Clock = Clock.systemUTC(),
) {
    /** Postanowienia z lat [FIRST_YEAR]..bieżący; zapisany PDF się nie zmienia, więc pobieramy tylko nowe. */
    suspend fun fetch(runId: Long) {
        val currentYear = LocalDate.now(clock).year
        for (year in FIRST_YEAR..currentYear) {
            val elis = runs.recordOrNull(log, runId, "M.P. $year", prefix = "skład rządu (wyszukiwanie): ") { decisions(runId, year, currentYear) }
            for (eli in elis.orEmpty()) {
                runs.recordOrNull(log, runId, eli, prefix = "skład rządu: ") { fetchDecisionPdf(runId, eli) }
            }
        }
    }

    /** PDF postanowienia, chyba że już zapisany (tekst ogłoszonego postanowienia się nie zmienia). */
    private suspend fun fetchDecisionPdf(runId: Long, eli: String) {
        if (raw.latestBytes(ELI, actResource(eli))?.body?.isPdf() == true) return
        val pdf = fetcher.fetch(runId, ELI, actResource(eli), "$baseUrl/eli/acts/$eli/text.pdf")
        if (!pdf.body.isPdf()) throw SourceException("tekst postanowienia nie jest PDF-em: ${pdf.body.decodeToString().take(80)}")
    }

    /** Wyprowadza urzędy ministrów z zapisanych PDF-ów; zwraca liczbę ról. Postanowienie, którego nie da się odczytać, to błąd przebiegu. */
    suspend fun derive(runId: Long?): Int {
        val files = raw.latestFiles(ELI, ACT_PREFIX)
        val decisions = files.mapNotNull { file ->
            val eli = file.resource.removePrefix(ACT_PREFIX)
            runs.recordOrNull(log, runId, eli, prefix = "wyprowadzenie składu rządu: ") { parseCabinetDecision(eli, pdfText.extract(file.body)) }
        }
        val roles = ministerRoles(decisions)
        government.saveMinisterRoles(roles, files.associate { it.resource.removePrefix(ACT_PREFIX) to it.id })
        return roles.size
    }

    /** Adresy ELI postanowień o składzie rządu ogłoszonych w roku [year]. */
    private suspend fun decisions(runId: Long, year: Int, currentYear: Int): List<String> {
        val stored = raw.latestJson(ELI, searchResource(year))
        // shortcut: rok zamknięty, przeszukany już po swoim końcu, nie dostanie nowych pozycji M.P., więc nie pytamy o niego ponownie
        val pages = if (year < currentYear && stored.isNotEmpty() && stored.all { it.fetchedAt.atZone(WARSAW).year > year }) {
            stored.map { Json.parseToJsonElement(it.body).jsonObject }
        } else {
            search(runId, year)
        }
        return pages.flatMap { (it["items"] as? JsonArray).orEmpty() }.map { it.jsonObject }
            .filter { CABINET_TITLE.containsMatchIn(it.str("title") ?: "") }
            .mapNotNull { it.str("ELI") }
    }

    /** Wszystkie strony wyszukiwania postanowień Prezydenta w M.P. z roku; API zwraca najwyżej [PAGE] pozycji na stronę. */
    private suspend fun search(runId: Long, year: Int): List<JsonObject> {
        val pages = mutableListOf<JsonObject>()
        var offset = 0
        do {
            val url = "$baseUrl/eli/acts/search?publisher=MP&year=$year&title=${URLEncoder.encode(TITLE, UTF_8).replace("+", "%20")}&limit=$PAGE&offset=$offset"
            val page = fetcher.fetch(runId, ELI, searchResource(year, offset), url).requireJson("wyszukiwanie ELI").jsonObject
            pages += page
            val count = (page["items"] as? JsonArray)?.size ?: 0
            offset += count
        } while (count > 0 && offset < (page["totalCount"]?.jsonPrimitive?.int ?: 0))
        return pages
    }

    companion object {
        /** Pierwszy rok postanowień: zakres z #55 (rząd poprzedni i obecny). */
        const val FIRST_YEAR = 2023
        const val PAGE = 500
        private const val TITLE = "Postanowienie Prezydenta"
        private const val ACT_PREFIX = "cabinet-act/"
        private const val SEARCH_PREFIX = "cabinet-search/"
        private val WARSAW = ZoneId.of("Europe/Warsaw")
        private val log = LoggerFactory.getLogger(GovernmentImport::class.java)

        fun actResource(eli: String) = "$ACT_PREFIX$eli"

        /** Strona wyszukiwania, np. `cabinet-search/2025/500`; bez [offset]: prefiks wszystkich stron roku. */
        private fun searchResource(year: Int, offset: Int? = null) = "$SEARCH_PREFIX$year/${offset ?: ""}"
    }
}
