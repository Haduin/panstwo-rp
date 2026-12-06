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
}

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
