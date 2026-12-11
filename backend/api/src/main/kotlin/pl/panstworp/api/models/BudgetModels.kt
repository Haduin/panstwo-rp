package pl.panstworp.api.models

import kotlinx.serialization.Serializable
import pl.panstworp.persistence.repositories.MonthlyTotal
import pl.panstworp.persistence.repositories.PlanAndExecution
import pl.panstworp.persistence.repositories.StoredBudgetLine

/** Kwoty w zł narastająco od początku roku; `planAfterChanges` to plan po zmianach, nie plan z ustawy budżetowej. */
@Serializable
data class BudgetAmounts(val planAfterChanges: Double, val executed: Double)

/** Dochody, wydatki i deficyt (dochody − wydatki, ujemny przy deficycie) narastająco do końca miesiąca. */
@Serializable
data class BudgetMonth(val month: Int, val revenue: BudgetAmounts, val expenditure: BudgetAmounts, val deficit: BudgetAmounts)

/** Wiersz zestawienia: źródło dochodów (vat, excise, cit, pit, other), dział klasyfikacji budżetowej albo odbiorca transferu. */
@Serializable
data class BudgetLine(val code: String, val name: String, val amounts: BudgetAmounts)

/**
 * Transfery z budżetu państwa do funduszy, NFZ i JST za miesiące 1–`month` (Rb-28, kasowo, narastająco).
 * `code`: fus, fer, fep, commissioned_benefits, nfz, jst_subsidy, jst_grants.
 */
@Serializable
data class BudgetTransfers(val year: Int, val month: Int, val transfers: List<BudgetLine>)

/** Budżet państwa z Trezora: podsumowanie za najnowszy miesiąc, przebieg miesięczny i zestawienia za najnowszy miesiąc. */
@Serializable
data class StateBudget(
    val year: Int,
    val latestMonth: Int,
    val summary: BudgetMonth,
    val months: List<BudgetMonth>,
    val revenueBySource: List<BudgetLine>,
    val expenditureByDivision: List<BudgetLine>,
)

/**
 * Rok w zestawieniu wieloletnim: stan na koniec miesiąca `month` (12 = wykonanie roczne, mniej = rok w toku).
 * `revenueBySource` i `expenditureByDivision` jak w [StateBudget], za ten sam miesiąc.
 */
@Serializable
data class BudgetYear(
    val year: Int,
    val month: Int,
    val totals: BudgetMonth,
    val revenueBySource: List<BudgetLine>,
    val expenditureByDivision: List<BudgetLine>,
)

/** Budżet państwa rok po roku, od najstarszego zaimportowanego roku. */
@Serializable
data class BudgetHistory(val years: List<BudgetYear>)

private val REVENUE_SOURCE_NAMES = mapOf(
    "vat" to "Podatek od towarów i usług (VAT)",
    "excise" to "Podatek akcyzowy",
    "cit" to "Podatek dochodowy od osób prawnych (CIT)",
    "pit" to "Podatek dochodowy od osób fizycznych (PIT)",
    "other" to "Pozostałe dochody",
)

fun PlanAndExecution.toDto() = BudgetAmounts(plan.toDouble(), executed.toDouble())

fun MonthlyTotal.toDto() = BudgetMonth(month, revenue.toDto(), expenditure.toDto(), deficit.toDto())

fun StoredBudgetLine.toRevenueDto() = BudgetLine(code, REVENUE_SOURCE_NAMES[code] ?: code, amounts.toDto())

fun StoredBudgetLine.toDivisionDto() = BudgetLine(code, name ?: "Dział $code", amounts.toDto())

private val TRANSFER_RECIPIENT_NAMES = mapOf(
    "fus" to "Fundusz Ubezpieczeń Społecznych (ZUS)",
    "fer" to "Fundusz Emerytalno-Rentowy (KRUS)",
    "fep" to "Fundusz Emerytur Pomostowych",
    "commissioned_benefits" to "Świadczenia zlecone ZUS i KRUS",
    "nfz" to "Narodowy Fundusz Zdrowia",
    "jst_subsidy" to "Subwencja ogólna dla samorządów",
    "jst_grants" to "Dotacje celowe dla samorządów",
)

fun StoredBudgetLine.toTransferDto() = BudgetLine(code, TRANSFER_RECIPIENT_NAMES[code] ?: code, amounts.toDto())
