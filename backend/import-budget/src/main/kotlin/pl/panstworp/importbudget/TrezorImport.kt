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
import pl.panstworp.importcore.SourceException
import pl.panstworp.persistence.Budget
import pl.panstworp.persistence.ImportRuns
import pl.panstworp.persistence.RawResponses
import java.math.BigDecimal

const val TREZOR = "trezor"

/** Okres sprawozdania: rodzaj i miesiąc. */
typealias BudgetPeriod = Pair<BudgetReport, Int>

/**
 * Import budżetu państwa z Trezor API MF w dwóch krokach (ADR-0001):
 * [fetch] zapisuje surowe strony sprawozdań i słowników, [derive] wyprowadza z nich pozycje budżetu bez pobierania.
 */
class TrezorImport(
    private val fetcher: RawFetcher,
    private val raw: RawResponses,
    private val budget: Budget,
    private val runs: ImportRuns,
    private val baseUrl: String = "https://trezor-api.mf.gov.pl/api/v1",
) {
    /**
     * Pobiera słowniki oraz miesiące roku, których jeszcze nie ma w bazie, do pierwszej odpowiedzi 204
     * („miesiąc jeszcze nieopublikowany”); zwraca pobrane okresy.
     */
    suspend fun fetch(runId: Long, year: Int): List<BudgetPeriod> {
        fetchPages(runId, "dictionary/divisions", "$baseUrl/slownik/dzialy?")
        fetchPages(runId, "dictionary/disposers", "$baseUrl/slownik/dysponenci?")
        val fetched = mutableListOf<BudgetPeriod>()
        for (report in BudgetReport.entries) {
            for (month in 1..12) {
                // shortcut: zapisany miesiąc nie jest pobierany ponownie (korekty MF przepadają); gdy MF zacznie je publikować, odświeżać ostatni miesiąc.
                if (budget.hasMonth(report, year, month)) continue
                try {
                    if (!fetchPages(runId, reportResource(report, year, month), "$baseUrl/sprawozdania-${report.name}?rok=$year&miesiac=$month&")) break
                    fetched += report to month
                } catch (e: Exception) {
                    // Dalsze miesiące też by nie przeszły (np. limit zapytań); następny przebieg zacznie od tego.
                    runs.addError(runId, periodKey(report, year, month), e.message ?: e.toString())
                    break
                }
            }
        }
        return fetched
    }

    /** Wyprowadza pozycje budżetu z najnowszych zapisanych stron; zwraca liczbę pozycji. */
    fun derive(runId: Long?, year: Int, periods: List<BudgetPeriod> = ALL_PERIODS): Int {
        val parents = disposerParents(year)
        var count = 0
        for ((report, month) in periods) {
            val pages = raw.latestJson(TREZOR, reportResource(report, year, month) + "/")
                .sortedBy { it.resource.substringAfterLast('/').toInt() }
            if (pages.isEmpty()) continue
            try {
                check(parents.isNotEmpty()) { "brak słownika dysponentów" }
                val parsed = pages.map { Json.parseToJsonElement(it.body).jsonObject }
                // Komplet stron: 1..n, każda poza ostatnią wskazuje następną (stara nadmiarowa strona też to psuje).
                check(pages.map { it.resource.substringAfterLast('/').toInt() } == (1..pages.size).toList()) { "brak strony sprawozdania" }
                check(parsed.map { it.hasNext() } == List(pages.size - 1) { true } + false) { "niepełne stronicowanie" }
                val items = pages.zip(parsed).flatMap { (page, json) ->
                    json.data().map { row -> parseItem(row, report, year, month, parents) to page.id }
                }
                budget.replaceMonth(report, year, month, items)
                count += items.size
            } catch (e: Exception) {
                if (runId != null) runs.addError(runId, periodKey(report, year, month), "wyprowadzenie: ${e.message ?: e}")
            }
        }
        return count
    }

    /** Pobiera kolejne strony zasobu; false, gdy źródło odpowiada 204 (brak danych). */
    private suspend fun fetchPages(runId: Long, resource: String, url: String): Boolean {
        var page = 1
        while (true) {
            val fetched = fetcher.fetch(runId, TREZOR, "$resource/$page", "${url}limit=$PAGE_SIZE&page=$page")
            if (fetched.status == 204) return false
            if (!fetched.json) throw SourceException("odpowiedź nie jest JSON-em: ${fetched.body.decodeToString().take(80)}")
            if (!Json.parseToJsonElement(fetched.body.decodeToString()).jsonObject.hasNext()) return true
            page++
        }
    }

    /** Dysponenci nadrzędni (mający podległych w danym roku); ich sprawozdania są zbiorcze. */
    private fun disposerParents(year: Int): Set<Int> =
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
            executed = o.num(if (report == BudgetReport.RB27) "dochody_wykonane" else "wykonanie"),
        )
    }

    private fun JsonObject.data() = getValue("data").jsonArray.map { it.jsonObject }
    private fun JsonObject.hasNext() = (this["links"]?.jsonArray?.firstOrNull()?.jsonObject?.get("next") ?: JsonNull) != JsonNull
    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
    private fun JsonObject.num(key: String): BigDecimal =
        (this[key] as? JsonPrimitive)?.takeIf { !it.isString && it != JsonNull }?.content?.let(::BigDecimal) ?: error("brak liczby w polu $key")

    companion object {
        private const val PAGE_SIZE = 500 // maksimum Trezora
        private val ALL_PERIODS = BudgetReport.entries.flatMap { r -> (1..12).map { r to it } }
        fun reportResource(report: BudgetReport, year: Int, month: Int) = "${report.name.lowercase()}/$year/${"%02d".format(month)}"
        private fun periodKey(report: BudgetReport, year: Int, month: Int) = "${report.label} ${"%02d".format(month)}/$year"
        private val BudgetReport.label get() = if (this == BudgetReport.RB27) "Rb-27" else "Rb-28"
    }
}
