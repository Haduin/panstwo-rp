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

/** Budżet państwa z Trezora: rok, lata i transfery; null, gdy za rok nie ma żadnego miesiąca z oboma sprawozdaniami. */
class BudgetService(private val budget: BudgetRepository) {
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
