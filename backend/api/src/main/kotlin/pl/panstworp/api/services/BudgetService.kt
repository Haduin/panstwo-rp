package pl.panstworp.api.services

import pl.panstworp.api.models.BudgetHistory
import pl.panstworp.api.models.BudgetTransfers
import pl.panstworp.api.models.BudgetYear
import pl.panstworp.api.models.StateBudget
import pl.panstworp.api.models.toDivisionDto
import pl.panstworp.api.models.toDto
import pl.panstworp.api.models.toRevenueDto
import pl.panstworp.api.models.toTransferDto
import pl.panstworp.persistence.repositories.BudgetRepository
import pl.panstworp.api.models.Inflation
import pl.panstworp.api.models.InflationYear
import pl.panstworp.domain.ConsumerPriceIndex
import pl.panstworp.persistence.repositories.PriceIndexRepository
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Budżet państwa z Trezora: rok, lata (z inflacją z GUS) i transfery; null, gdy za rok nie ma żadnego miesiąca z oboma sprawozdaniami.
 */
class BudgetService(private val budget: BudgetRepository, private val prices: PriceIndexRepository) {
    suspend fun history(): BudgetHistory = BudgetHistory(
        budget.yearlyTotals().map { (year, total) ->
            BudgetYear(
                year = year,
                month = total.month,
                totals = total.toDto(),
                revenueBySource = budget.revenueBySource(year, total.month).map { it.toRevenueDto() },
                expenditureByDivision = budget.expenditureByDivision(year, total.month).map { it.toDivisionDto() },
            )
        },
        inflation = prices.consumerPrices()?.let { Inflation(it.url, it.fetchedAt.toString(), inflationYears(it.values)) },
    )

    suspend fun year(year: Int): StateBudget? {
        val months = budget.monthlyTotals(year)
        val latest = months.lastOrNull() ?: return null
        return StateBudget(
            year = year,
            latestMonth = latest.month,
            summary = latest.toDto(),
            months = months.map { it.toDto() },
            revenueBySource = budget.revenueBySource(year, latest.month).map { it.toRevenueDto() },
            expenditureByDivision = budget.expenditureByDivision(year, latest.month).map { it.toDivisionDto() },
            jstTaxShares = budget.jstTaxShares(year, latest.month).map { it.toDto() },
        )
    }

    suspend fun transfers(year: Int): BudgetTransfers? {
        val month = budget.monthlyTotals(year).lastOrNull()?.month ?: return null
        return BudgetTransfers(year, month, budget.transfers(year, month).map { it.toTransferDto() })
    }
}

/**
 * Inflacja rok po roku: średnia roczna GUS, a bez niej średnia kwartalnych wskaźników rok do roku.
 * Rok, w którym brakuje któregoś kwartału od I do ostatniego, pomija: podpis „I–II kw.” ma mówić prawdę.
 */
fun inflationYears(values: List<ConsumerPriceIndex>): List<InflationYear> = values.groupBy { it.year }.mapNotNull { (year, v) ->
    v.singleOrNull { it.quarter == 0 }?.let { return@mapNotNull InflationYear(year, it.value.toDouble()) }
    if (v.map { it.quarter }.sorted() != (1..v.size).toList()) return@mapNotNull null
    InflationYear(year, v.sumOf { it.value }.divide(BigDecimal(v.size), 3, RoundingMode.HALF_UP).toDouble(), v.size)
}
