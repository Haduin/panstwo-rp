package pl.panstworp.persistence

import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.batchInsert
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import pl.panstworp.domain.BudgetItem
import pl.panstworp.domain.BudgetReport
import java.math.BigDecimal

/** Plan po zmianach i wykonanie narastająco od początku roku (zł). */
data class PlanAndExecution(val plan: BigDecimal, val executed: BigDecimal)

data class MonthlyTotal(val month: Int, val revenue: PlanAndExecution, val expenditure: PlanAndExecution, val deficit: PlanAndExecution)

/** Wiersz zestawienia: kod (źródło dochodów, dział albo odbiorca transferu) z nazwą, jeśli jest w słowniku. */
data class StoredBudgetLine(val code: String, val name: String?, val amounts: PlanAndExecution)

/** Pozycje sprawozdań Rb-27 i Rb-28 oraz podsumowania z widoków SQL. */
class Budget(private val db: Database) {
    fun hasMonth(report: BudgetReport, year: Int, month: Int): Boolean = transaction(db) {
        val t = BudgetItemTable
        !t.selectAll().where { (t.report eq report.code) and (t.year eq year) and (t.month eq month) }.limit(1).empty()
    }

    /** Zastępuje pozycje sprawozdania za miesiąc w jednej transakcji, więc podsumowania nigdy nie widzą połowy miesiąca. */
    fun replaceMonth(report: BudgetReport, year: Int, month: Int, items: List<Pair<BudgetItem, Long>>) {
        transaction(db) {
            val t = BudgetItemTable
            t.deleteWhere { (t.report eq report.code) and (t.year eq year) and (t.month eq month) }
            t.batchInsert(items, shouldReturnGeneratedValues = false) { (item, rawId) ->
                this[t.report] = item.report.code
                this[t.year] = item.year
                this[t.month] = item.month
                this[t.disposerId] = item.disposerId
                this[t.aggregate] = item.aggregate
                this[t.part] = item.part
                this[t.division] = item.division
                this[t.chapter] = item.chapter
                this[t.paragraph] = item.paragraph
                this[t.plan] = item.plan
                this[t.executed] = item.executed
                this[t.rawResponseId] = rawId
            }
        }
    }

    /** Sumy miesięczne roku od stycznia; tylko miesiące, w których są oba sprawozdania. */
    fun monthlyTotals(year: Int): List<MonthlyTotal> = transaction(db) {
        val v = BudgetMonthlyTotalView
        v.selectAll().where { v.year eq year }.orderBy(v.month).map {
            MonthlyTotal(
                it[v.month],
                PlanAndExecution(it[v.revenuePlan], it[v.revenueExecuted]),
                PlanAndExecution(it[v.expenditurePlan], it[v.expenditureExecuted]),
                PlanAndExecution(it[v.deficitPlan], it[v.deficitExecuted]),
            )
        }
    }

    /** Najnowszy miesiąc każdego roku z oboma sprawozdaniami (dla zamkniętego roku grudzień, czyli wykonanie roczne), od najstarszego. */
    fun yearlyTotals(): List<Pair<Int, MonthlyTotal>> = transaction(db) {
        val v = BudgetMonthlyTotalView
        v.selectAll().orderBy(v.year to SortOrder.ASC, v.month to SortOrder.DESC).map {
            it[v.year] to MonthlyTotal(
                it[v.month],
                PlanAndExecution(it[v.revenuePlan], it[v.revenueExecuted]),
                PlanAndExecution(it[v.expenditurePlan], it[v.expenditureExecuted]),
                PlanAndExecution(it[v.deficitPlan], it[v.deficitExecuted]),
            )
        }.distinctBy { it.first }
    }

    fun revenueBySource(year: Int, month: Int): List<StoredBudgetLine> = transaction(db) {
        val v = BudgetRevenueBySourceView
        v.selectAll().where { (v.year eq year) and (v.month eq month) }.orderBy(v.executed, SortOrder.DESC).map {
            StoredBudgetLine(it[v.revenueSource], null, PlanAndExecution(it[v.plan], it[v.executed]))
        }
    }

    fun expenditureByDivision(year: Int, month: Int): List<StoredBudgetLine> = transaction(db) {
        val v = BudgetExpenditureByDivisionView
        v.selectAll().where { (v.year eq year) and (v.month eq month) }.orderBy(v.executed, SortOrder.DESC).map {
            StoredBudgetLine(it[v.division], it[v.name], PlanAndExecution(it[v.plan], it[v.executed]))
        }
    }

    /** Transfery do funduszy, NFZ i JST (kod odbiorcy z widoku `budget_transfer`), od największego wykonania. */
    fun transfers(year: Int, month: Int): List<StoredBudgetLine> = transaction(db) {
        val v = BudgetTransferView
        v.selectAll().where { (v.year eq year) and (v.month eq month) }.orderBy(v.executed, SortOrder.DESC).map {
            StoredBudgetLine(it[v.recipient], null, PlanAndExecution(it[v.plan], it[v.executed]))
        }
    }
}

private val BudgetReport.code get() = name.lowercase()
