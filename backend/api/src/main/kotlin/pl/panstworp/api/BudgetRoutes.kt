package pl.panstworp.api

import io.github.smiley4.ktoropenapi.get
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.ktor.ext.inject
import pl.panstworp.persistence.Budget

fun Route.budgetRoutes() {
    val budget by inject<Budget>()

    get("/api/budget/history", {
        operationId = "getBudgetHistory"
        tags = listOf("budget")
        summary = "Budżet państwa rok po roku: dochody, wydatki, deficyt, źródła dochodów i wydatki według działów (Trezor MF, Rb-27 i Rb-28)"
        description = "Kwoty w zł. Dla zamkniętego roku stan na koniec grudnia (wykonanie roczne), dla roku w toku najnowszy miesiąc " +
            "z oboma sprawozdaniami (`month` < 12). Plan to plan po zmianach. To dochody budżetu państwa: udziały samorządów w PIT i CIT są poza nim."
        response {
            code(HttpStatusCode.OK) {
                description = "Lata od najstarszego; pusta lista, gdy nic nie zaimportowano."
                body<BudgetHistory> { example("2025 i 2026") { value = EXAMPLE_HISTORY } }
            }
        }
    }) {
        val history = withContext(Dispatchers.IO) {
            budget.yearlyTotals().map { (year, total) ->
                BudgetYear(
                    year,
                    total.month,
                    total.toDto(),
                    budget.revenueBySource(year, total.month).map { it.toRevenueDto() },
                    budget.expenditureByDivision(year, total.month).map { it.toDivisionDto() },
                )
            }
        }
        call.respond(BudgetHistory(history))
    }

    get("/api/budget/{year}", {
        operationId = "getStateBudget"
        tags = listOf("budget")
        summary = "Budżet państwa w roku: plan po zmianach i wykonanie narastająco (Trezor MF, Rb-27 i Rb-28)"
        description = "Kwoty w zł. Plan to plan po zmianach, a nie plan z ustawy budżetowej. Wykonanie jest częściowe: " +
            "do końca miesiąca `latestMonth`, najnowszego z oboma sprawozdaniami. Deficyt = dochody − wydatki (ujemny przy deficycie)."
        request {
            pathParameter<Int>("year") { description = "Rok budżetowy, np. 2026" }
        }
        response {
            code(HttpStatusCode.OK) {
                description = "Podsumowanie, przebieg miesięczny, dochody według źródeł i wydatki według działów."
                body<StateBudget> { example("2026, styczeń") { value = EXAMPLE_BUDGET } }
            }
            code(HttpStatusCode.NotFound) { description = "Brak zaimportowanych danych za ten rok."; body<Problem>() }
        }
    }) {
        val year = call.parameters["year"]?.toIntOrNull()
        val result = year?.let {
            withContext(Dispatchers.IO) {
                val months = budget.monthlyTotals(it)
                val latest = months.lastOrNull() ?: return@withContext null
                StateBudget(
                    year = it,
                    latestMonth = latest.month,
                    summary = latest.toDto(),
                    months = months.map { m -> m.toDto() },
                    revenueBySource = budget.revenueBySource(it, latest.month).map { l -> l.toRevenueDto() },
                    expenditureByDivision = budget.expenditureByDivision(it, latest.month).map { l -> l.toDivisionDto() },
                )
            }
        } ?: return@get call.respond(HttpStatusCode.NotFound, Problem("Brak danych budżetu państwa za rok ${call.parameters["year"]}."))
        call.respond(result)
    }

    get("/api/budget/{year}/transfers", {
        operationId = "getBudgetTransfers"
        tags = listOf("budget")
        summary = "Komu budżet państwa przekazuje pieniądze: FUS, KRUS, NFZ, samorządy (Trezor MF, Rb-28)"
        description = "Kwoty w zł, ujęcie kasowe, narastająco do końca miesiąca `month` (najnowszego z oboma sprawozdaniami). " +
            "Plan to plan po zmianach. Bez sprawozdań zbiorczych, więc kwoty się nie dublują. " +
            "To wypływ z budżetu, nie całe przychody odbiorców (np. NFZ żyje głównie ze składki zdrowotnej)."
        request {
            pathParameter<Int>("year") { description = "Rok budżetowy, np. 2026" }
        }
        response {
            code(HttpStatusCode.OK) {
                description = "Transfery według odbiorcy, od największego wykonania."
                body<BudgetTransfers> { example("2026, styczeń–wrzesień") { value = EXAMPLE_TRANSFERS } }
            }
            code(HttpStatusCode.NotFound) { description = "Brak zaimportowanych danych za ten rok."; body<Problem>() }
        }
    }) {
        val year = call.parameters["year"]?.toIntOrNull()
        val result = year?.let {
            withContext(Dispatchers.IO) {
                val month = budget.monthlyTotals(it).lastOrNull()?.month ?: return@withContext null
                BudgetTransfers(it, month, budget.transfers(it, month).map { l -> l.toTransferDto() })
            }
        } ?: return@get call.respond(HttpStatusCode.NotFound, Problem("Brak danych budżetu państwa za rok ${call.parameters["year"]}."))
        call.respond(result)
    }
}

// Trezor, Rb-28 za I–IX 2026 (pobrane 2026-12-09).
private val EXAMPLE_TRANSFERS = BudgetTransfers(
    year = 2026,
    month = 9,
    transfers = listOf(
        BudgetLine("fus", "Fundusz Ubezpieczeń Społecznych (ZUS)", BudgetAmounts(85_752_553_000.0, 47_690_746_344.42)),
        BudgetLine("nfz", "Narodowy Fundusz Zdrowia", BudgetAmounts(33_600_000_000.0, 27_600_000_000.0)),
    ),
)

// Trezor, styczeń–wrzesień 2026 (pobrane 2026-12-05); sumy zgodne ze sprawozdaniem operatywnym MF za I–IX 2026.
private val EXAMPLE_SEPTEMBER = BudgetMonth(
    month = 9,
    revenue = BudgetAmounts(647_200_000_000.0, 438_818_836_230.0),
    expenditure = BudgetAmounts(918_940_000_000.0, 611_027_555_790.0),
    deficit = BudgetAmounts(-271_740_000_000.0, -172_208_719_560.0),
)

private val EXAMPLE_BUDGET = StateBudget(
    year = 2026,
    latestMonth = 9,
    summary = EXAMPLE_SEPTEMBER,
    months = listOf(EXAMPLE_SEPTEMBER),
    revenueBySource = listOf(BudgetLine("vat", "Podatek od towarów i usług (VAT)", BudgetAmounts(341_500_000_000.0, 244_086_456_720.0))),
    expenditureByDivision = listOf(
        BudgetLine("753", "Obowiązkowe ubezpieczenia społeczne", BudgetAmounts(190_971_660_176.0, 131_873_452_937.41)),
    ),
)

// Trezor: grudzień 2015 (pobrane 2026-12-09, dział 753 2026-12-10; sumy zgodne ze sprawozdaniem z wykonania budżetu za 2015) i I–IX 2026.
private val EXAMPLE_HISTORY = BudgetHistory(
    years = listOf(
        BudgetYear(
            year = 2015,
            month = 12,
            totals = BudgetMonth(
                month = 12,
                revenue = BudgetAmounts(286_700_000_000.0, 289_136_706_217.55),
                expenditure = BudgetAmounts(336_680_000_000.0, 331_743_437_240.16),
                deficit = BudgetAmounts(-49_980_000_000.0, -42_606_731_022.61),
            ),
            revenueBySource = listOf(BudgetLine("vat", "Podatek od towarów i usług (VAT)", BudgetAmounts(121_301_000_000.0, 123_120_798_097.84))),
            expenditureByDivision = listOf(
                BudgetLine("753", "Obowiązkowe ubezpieczenia społeczne", BudgetAmounts(82_145_916_191.0, 82_050_409_261.72)),
            ),
        ),
        BudgetYear(
            year = 2026,
            month = 9,
            totals = EXAMPLE_SEPTEMBER,
            revenueBySource = EXAMPLE_BUDGET.revenueBySource,
            expenditureByDivision = EXAMPLE_BUDGET.expenditureByDivision,
        ),
    ),
)
