package pl.panstworp.persistence.repositories

import pl.panstworp.domain.BudgetItem
import pl.panstworp.domain.BudgetReport
import java.math.BigDecimal

/** Plan po zmianach i wykonanie narastająco od początku roku (zł). */
data class PlanAndExecution(val plan: BigDecimal, val executed: BigDecimal)

data class MonthlyTotal(val month: Int, val revenue: PlanAndExecution, val expenditure: PlanAndExecution, val deficit: PlanAndExecution)

/** Wiersz zestawienia: kod (źródło dochodów, dział albo odbiorca transferu) z nazwą, jeśli jest w słowniku. */
data class StoredBudgetLine(val code: String, val name: String?, val amounts: PlanAndExecution)

/** Udział samorządów szczebla `level` w podatku `tax` (pit, cit); kwoty ujemne, jak w Rb-27. */
data class StoredJstTaxShare(val tax: String, val level: String, val amounts: PlanAndExecution)

/** Pozycje sprawozdań Rb-27 i Rb-28 oraz podsumowania z widoków SQL. */
interface BudgetRepository {
    suspend fun hasMonth(report: BudgetReport, year: Int, month: Int): Boolean

    /** Zastępuje pozycje sprawozdania za miesiąc w jednej transakcji, więc podsumowania nigdy nie widzą połowy miesiąca. */
    suspend fun replaceMonth(report: BudgetReport, year: Int, month: Int, items: List<Pair<BudgetItem, Long>>)

    /** Sumy miesięczne roku od stycznia; tylko miesiące, w których są oba sprawozdania. */
    suspend fun monthlyTotals(year: Int): List<MonthlyTotal>

    /** Najnowszy miesiąc każdego roku z oboma sprawozdaniami (dla zamkniętego roku grudzień, czyli wykonanie roczne), od najstarszego. */
    suspend fun yearlyTotals(): List<Pair<Int, MonthlyTotal>>

    suspend fun revenueBySource(year: Int, month: Int): List<StoredBudgetLine>
    suspend fun expenditureByDivision(year: Int, month: Int): List<StoredBudgetLine>

    /** Transfery do funduszy, NFZ i JST (kod odbiorcy z widoku `budget_transfer`), od największego wykonania. */
    suspend fun transfers(year: Int, month: Int): List<StoredBudgetLine>

    /** Udziały JST w PIT i CIT według szczebla (widok `budget_jst_tax_share`), od największego udziału. */
    suspend fun jstTaxShares(year: Int, month: Int): List<StoredJstTaxShare>
}
