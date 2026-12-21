package pl.panstworp.persistence.repositories

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import pl.panstworp.persistence.database.dbQuery
import pl.panstworp.persistence.tables.*
import pl.panstworp.domain.BudgetItem
import pl.panstworp.domain.BudgetReport
import java.math.BigDecimal

class ExposedBudgetRepository(private val db: Database) : BudgetRepository {
    override suspend fun hasMonth(report: BudgetReport, year: Int, month: Int): Boolean = db.dbQuery {
        val t = BudgetItemTable
        !t.selectAll().where { (t.report eq report.code) and (t.year eq year) and (t.month eq month) }.limit(1).empty()
    }

    override suspend fun replaceMonth(report: BudgetReport, year: Int, month: Int, items: List<Pair<BudgetItem, Long>>) {
        db.dbQuery {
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

    override suspend fun monthlyTotals(year: Int): List<MonthlyTotal> = db.dbQuery {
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

    override suspend fun yearlyTotals(): List<Pair<Int, MonthlyTotal>> = db.dbQuery {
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

    override suspend fun revenueBySource(year: Int, month: Int): List<StoredBudgetLine> = db.dbQuery {
        val v = BudgetRevenueBySourceView
        v.selectAll().where { (v.year eq year) and (v.month eq month) }.orderBy(v.executed, SortOrder.DESC).map {
            StoredBudgetLine(it[v.revenueSource], null, PlanAndExecution(it[v.plan], it[v.executed]))
        }
    }

    override suspend fun expenditureByDivision(year: Int, month: Int): List<StoredBudgetLine> = db.dbQuery {
        val v = BudgetExpenditureByDivisionView
        v.selectAll().where { (v.year eq year) and (v.month eq month) }.orderBy(v.executed, SortOrder.DESC).map {
            StoredBudgetLine(it[v.division], it[v.name], PlanAndExecution(it[v.plan], it[v.executed]))
        }
    }

    override suspend fun transfers(year: Int, month: Int): List<StoredBudgetLine> = db.dbQuery {
        val v = BudgetTransferView
        v.selectAll().where { (v.year eq year) and (v.month eq month) }.orderBy(v.executed, SortOrder.DESC).map {
            StoredBudgetLine(it[v.recipient], null, PlanAndExecution(it[v.plan], it[v.executed]))
        }
    }

    override suspend fun jstTaxShares(year: Int, month: Int): List<StoredJstTaxShare> = db.dbQuery {
        val v = BudgetJstTaxShareView
        v.selectAll().where { (v.year eq year) and (v.month eq month) }.orderBy(v.tax to SortOrder.DESC, v.executed to SortOrder.ASC).map {
            StoredJstTaxShare(it[v.tax], it[v.level], PlanAndExecution(it[v.plan], it[v.executed]))
        }
    }
}

private val BudgetReport.code get() = name.lowercase()
