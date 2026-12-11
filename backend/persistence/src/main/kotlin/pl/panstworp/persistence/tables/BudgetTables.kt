package pl.panstworp.persistence.tables

import org.jetbrains.exposed.v1.core.Table

// Pozycje sprawozdań Rb-27 i Rb-28 oraz widoki SQL z podsumowaniami.

internal object BudgetItemTable : Table("budget_item") {
    val id = long("id").autoIncrement()
    val report = text("report")
    val year = integer("year")
    val month = integer("month")
    val disposerId = integer("disposer_id")
    val aggregate = bool("aggregate")
    val part = text("part")
    val division = text("division")
    val chapter = text("chapter")
    val paragraph = text("paragraph")
    val plan = decimal("plan", 18, 2)
    val executed = decimal("executed", 18, 2)
    val rawResponseId = long("raw_response_id")
    override val primaryKey = PrimaryKey(id)
}

internal object BudgetMonthlyTotalView : Table("budget_monthly_total") {
    val year = integer("year")
    val month = integer("month")
    val revenuePlan = decimal("revenue_plan", 18, 2)
    val revenueExecuted = decimal("revenue_executed", 18, 2)
    val expenditurePlan = decimal("expenditure_plan", 18, 2)
    val expenditureExecuted = decimal("expenditure_executed", 18, 2)
    val deficitPlan = decimal("deficit_plan", 18, 2)
    val deficitExecuted = decimal("deficit_executed", 18, 2)
}

internal object BudgetRevenueBySourceView : Table("budget_revenue_by_source") {
    val year = integer("year")
    val month = integer("month")
    val revenueSource = text("source")
    val plan = decimal("plan", 18, 2)
    val executed = decimal("executed", 18, 2)
}

internal object BudgetExpenditureByDivisionView : Table("budget_expenditure_by_division") {
    val year = integer("year")
    val month = integer("month")
    val division = text("division")
    val name = text("name").nullable()
    val plan = decimal("plan", 18, 2)
    val executed = decimal("executed", 18, 2)
}

internal object BudgetTransferView : Table("budget_transfer") {
    val year = integer("year")
    val month = integer("month")
    val recipient = text("recipient")
    val plan = decimal("plan", 18, 2)
    val executed = decimal("executed", 18, 2)
}

internal object BudgetJstTaxShareView : Table("budget_jst_tax_share") {
    val year = integer("year")
    val month = integer("month")
    val tax = text("tax")
    val level = text("level")
    val plan = decimal("plan", 18, 2)
    val executed = decimal("executed", 18, 2)
}
