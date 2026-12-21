package pl.panstworp.importbudget

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import pl.panstworp.domain.BudgetItem
import pl.panstworp.domain.BudgetReport
import pl.panstworp.importcore.RawFetcher
import pl.panstworp.importcore.addError
import pl.panstworp.importcore.recordOrNull
import pl.panstworp.importcore.str
import pl.panstworp.persistence.repositories.BudgetRepository
import pl.panstworp.persistence.repositories.ImportRunRepository
import pl.panstworp.persistence.repositories.RawResponseRepository
import java.math.BigDecimal
import org.slf4j.LoggerFactory

const val TREZOR = "trezor"

/** Okres sprawozdania: rodzaj i miesiąc. */
typealias BudgetPeriod = Pair<BudgetReport, Int>

/**
 * Import budżetu państwa z Trezor API MF w dwóch krokach (ADR-0001):
 * [fetch] zapisuje surowe strony sprawozdań i słowników, [derive] wyprowadza z nich pozycje budżetu bez pobierania.
 */
class TrezorImport(
    private val fetcher: RawFetcher,
    private val raw: RawResponseRepository,
    private val budget: BudgetRepository,
    private val runs: ImportRunRepository,
    private val baseUrl: String = "https://trezor-api.mf.gov.pl/api/v1",
) {
    /**
     * Pobiera słowniki oraz miesiące [months] roku, których jeszcze nie ma w bazie, do pierwszej odpowiedzi 204
     * („miesiąc jeszcze nieopublikowany”); zwraca pobrane okresy. Dla zamkniętego roku wystarczy grudzień (wykonanie roczne).
     */
    suspend fun fetch(runId: Long, year: Int, months: IntRange = 1..12): List<BudgetPeriod> {
        fetchPages(runId, "dictionary/divisions", "$baseUrl/slownik/dzialy?")
        fetchPages(runId, "dictionary/disposers", "$baseUrl/slownik/dysponenci?")
        // Okres obowiązywania kodów (`aktywny_od`/`aktywny_do`) dla mapowania źródeł dochodów i nazw (od 2027 nowa klasyfikacja).
        fetchPages(runId, "dictionary/paragraphs", "$baseUrl/slownik/paragrafy?")
        fetchPages(runId, "dictionary/chapters", "$baseUrl/slownik/rozdzialy?")
        val fetched = mutableListOf<BudgetPeriod>()
        for (report in BudgetReport.entries) {
            for (month in months) {
                // shortcut: zapisany miesiąc nie jest pobierany ponownie (korekty MF przepadają); gdy MF zacznie je publikować, odświeżać ostatni miesiąc.
                if (budget.hasMonth(report, year, month)) continue
                try {
                    if (!fetchPages(
                            runId,
                            reportResource(report, year, month),
                            "$baseUrl/sprawozdania-${report.name}?rok=$year&miesiac=$month&"
                        )
                    ) {
                        log.info("{}: jeszcze nieopublikowane", periodKey(report, year, month))
                        break
                    }
                    fetched += report to month
                } catch (e: Exception) {
                    // Dalsze miesiące też by nie przeszły (np. limit zapytań); następny przebieg zacznie od tego.
                    runs.addError(log, runId, periodKey(report, year, month), e)
                    break
                }
            }
        }
        return fetched
    }

    /** Wyprowadza pozycje budżetu z najnowszych zapisanych stron; zwraca liczbę pozycji. */
    suspend fun derive(runId: Long?, year: Int, periods: List<BudgetPeriod> = ALL_PERIODS): Int {
        val parents = disposerParents(year)
        return periods.sumOf { (report, month) ->
            val pages = raw.latestJson(TREZOR, reportResource(report, year, month) + "/")
                .sortedBy { it.resource.substringAfterLast('/').toInt() }
            if (pages.isEmpty()) return@sumOf 0
            runs.recordOrNull(log, runId, periodKey(report, year, month), prefix = "wyprowadzenie: ") {
                check(parents.isNotEmpty()) { "brak słownika dysponentów" }
                val parsed = pages.map { Json.parseToJsonElement(it.body).jsonObject }
                // Komplet stron: 1..n, każda poza ostatnią wskazuje następną (stara nadmiarowa strona też to psuje).
                check(pages.map {
                    it.resource.substringAfterLast('/').toInt()
                } == (1..pages.size).toList()) { "brak strony sprawozdania" }
                check(parsed.map { it.hasNext() } == List(pages.size - 1) { true } + false) { "niepełne stronicowanie" }
                val items = pages.zip(parsed).flatMap { (page, json) ->
                    json.data().map { row -> parseItem(row, report, year, month, parents) to page.id }
                }
                budget.replaceMonth(report, year, month, items)
                log.info("{}: {} pozycji z {} stron", periodKey(report, year, month), items.size, pages.size)
                items.size
            } ?: 0
        }
    }

    /** Pobiera kolejne strony zasobu; false, gdy źródło odpowiada 204 (brak danych). */
    private suspend fun fetchPages(runId: Long, resource: String, url: String): Boolean {
        var page = 1
        while (true) {
            val fetched = fetcher.fetch(runId, TREZOR, "$resource/$page", "${url}limit=$PAGE_SIZE&page=$page")
            if (fetched.status == 204) return false
            if (!fetched.requireJson().jsonObject.hasNext()) return true.also {
                log.info(
                    "{}: pobrano {} stron",
                    resource,
                    page
                )
            }
            if (page % 20 == 0) log.info("{}: strona {}", resource, page)
            page++
        }
    }

    /** Dysponenci nadrzędni (mający podległych w danym roku); ich sprawozdania są zbiorcze. */
    private suspend fun disposerParents(year: Int): Set<Int> =
        raw.latestJson(TREZOR, "dictionary/disposers/")
            .flatMap { Json.parseToJsonElement(it.body).jsonObject.data() }
            .filter { (it.str("aktywny_do") ?: "").let { to -> to.isEmpty() || to >= "$year-01-01" } }
            .map { it.num("id_dysp_nadrz").toInt() }
            .toSet()

    private fun parseItem(o: JsonObject, report: BudgetReport, year: Int, month: Int, parents: Set<Int>): BudgetItem {
        val disposer = o.num("id_dysp").toInt()
        return BudgetItem(
            report = report,
            year = year,
            month = month,
            disposerId = disposer,
            aggregate = disposer in parents,
            part = o.str("czesc") ?: "",
            division = o.str("dzial") ?: "",
            chapter = o.str("rozdzial") ?: "",
            paragraph = o.str("paragraf") ?: "",
            plan = o.num("plan"),
            // Wydatki niewygasające (w Trezorze `wydatki_wygasle`, tylko w sprawozdaniu rocznym) MF wlicza do wykonania roku:
            // bez nich wydatki 2018 r. wychodzą o 5,1 mld zł niższe niż w sprawozdaniu z wykonania budżetu.
            executed = if (report == BudgetReport.RB27) o.num("dochody_wykonane")
            else o.num("wykonanie") + (o["wydatki_wygasle"]?.let { o.num("wydatki_wygasle") } ?: BigDecimal.ZERO),
        )
    }

    private fun JsonObject.data() = getValue("data").jsonArray.map { it.jsonObject }
    private fun JsonObject.hasNext() =
        (this["links"]?.jsonArray?.firstOrNull()?.jsonObject?.get("next") ?: JsonNull) != JsonNull

    private fun JsonObject.num(key: String): BigDecimal =
        (this[key] as? JsonPrimitive)?.takeIf { !it.isString && it != JsonNull }?.content?.let(::BigDecimal)
            ?: error("brak liczby w polu $key")

    companion object {
        private val log = LoggerFactory.getLogger(TrezorImport::class.java)
        private const val PAGE_SIZE = 500 // maksimum Trezora
        private val ALL_PERIODS = BudgetReport.entries.flatMap { r -> (1..12).map { r to it } }
        fun reportResource(report: BudgetReport, year: Int, month: Int) =
            "${report.name.lowercase()}/$year/${"%02d".format(month)}"

        private fun periodKey(report: BudgetReport, year: Int, month: Int) =
            "${report.label} ${"%02d".format(month)}/$year"

        private val BudgetReport.label get() = if (this == BudgetReport.RB27) "Rb-27" else "Rb-28"
    }
}
