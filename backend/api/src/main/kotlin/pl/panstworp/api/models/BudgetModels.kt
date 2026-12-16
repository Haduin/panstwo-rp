@file:OptIn(ExperimentalSerializationApi::class)

package pl.panstworp.api.models

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.EncodeDefault.Mode.NEVER
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import pl.panstworp.persistence.repositories.MonthlyTotal
import pl.panstworp.persistence.repositories.PlanAndExecution
import pl.panstworp.persistence.repositories.StoredBudgetLine
import pl.panstworp.persistence.repositories.StoredJstTaxShare

/** Kwoty w zł narastająco od początku roku; `planAfterChanges` to plan po zmianach, nie plan z ustawy budżetowej. */
@Serializable
data class BudgetAmounts(val planAfterChanges: Double, val executed: Double)

/** Dochody, wydatki i deficyt (dochody − wydatki, ujemny przy deficycie) narastająco do końca miesiąca. */
@Serializable
data class BudgetMonth(val month: Int, val revenue: BudgetAmounts, val expenditure: BudgetAmounts, val deficit: BudgetAmounts)

/**
 * Wiersz zestawienia: źródło dochodów, dział klasyfikacji budżetowej albo odbiorca transferu.
 * Źródła dochodów: vat, excise, cit, pit, pit_jst_share, cit_jst_share, other. `pit` i `cit` to wpływy brutto;
 * `pit_jst_share` i `cit_jst_share` to udziały samorządów, ujemne jak w Rb-27. Plan `pit` i `cit` MF podaje po odjęciu
 * udziałów, więc porównuje się go z wpływami pomniejszonymi o udziały.
 */
@Serializable
data class BudgetLine(val code: String, val name: String, val amounts: BudgetAmounts)

/**
 * Transfery z budżetu państwa do funduszy, NFZ i JST za miesiące 1–`month` (Rb-28, kasowo, narastająco).
 * `code`: fus, fer, fep, commissioned_benefits, nfz, jst_subsidy, jst_grants.
 */
@Serializable
data class BudgetTransfers(val year: Int, val month: Int, val transfers: List<BudgetLine>)

/**
 * Udział samorządów jednego szczebla w podatku (`tax`: pit, cit) za miesiące 1–n, ujemny jak w Rb-27.
 * `level`: municipalities, counties, voivodeships, cities_with_county_rights, metropolitan_union.
 */
@Serializable
data class JstTaxShare(val tax: String, val level: String, val name: String, val amounts: BudgetAmounts)

/**
 * Budżet państwa z Trezora: podsumowanie za najnowszy miesiąc, przebieg miesięczny i zestawienia za najnowszy miesiąc.
 * `jstTaxShares` rozbija źródła `pit_jst_share` i `cit_jst_share` na szczeble samorządu.
 */
@Serializable
data class StateBudget(
    val year: Int,
    val latestMonth: Int,
    val summary: BudgetMonth,
    val months: List<BudgetMonth>,
    val revenueBySource: List<BudgetLine>,
    val expenditureByDivision: List<BudgetLine>,
    val jstTaxShares: List<JstTaxShare>,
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

/**
 * Inflacja w roku: wskaźnik cen towarów i usług konsumpcyjnych (CPI, GUS), poprzedni rok = 100.
 * `quarters`: brak, gdy to średnia roczna GUS; liczba kwartałów, gdy GUS średniej jeszcze nie podał i `index` to średnia
 * kwartalnych wskaźników rok do roku za kwartały od I do `quarters` (np. 2 = I–II kw.).
 */
@Serializable
data class InflationYear(val year: Int, val index: Double, @EncodeDefault(NEVER) val quarters: Int? = null)

/** Szereg inflacji z GUS BDL z adresem odpowiedzi źródłowej i czasem jej pobrania (ISO 8601). */
@Serializable
data class Inflation(val sourceUrl: String, val fetchedAt: String, val years: List<InflationYear>)

/** Budżet państwa rok po roku, od najstarszego zaimportowanego roku; `inflation` brak, gdy CPI jeszcze nie zaimportowano. */
@Serializable
data class BudgetHistory(val years: List<BudgetYear>, @EncodeDefault(NEVER) val inflation: Inflation? = null)

private val REVENUE_SOURCE_NAMES = mapOf(
    "vat" to "Podatek od towarów i usług (VAT)",
    "excise" to "Podatek akcyzowy",
    "cit" to "Podatek dochodowy od osób prawnych (CIT)",
    "pit" to "Podatek dochodowy od osób fizycznych (PIT)",
    "pit_jst_share" to "Udziały samorządów w PIT",
    "cit_jst_share" to "Udziały samorządów w CIT",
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

private val JST_LEVEL_NAMES = mapOf(
    "municipalities" to "Gminy",
    "counties" to "Powiaty",
    "voivodeships" to "Województwa",
    "cities_with_county_rights" to "Miasta na prawach powiatu",
    "metropolitan_union" to "Związek metropolitalny",
)

fun StoredJstTaxShare.toDto() = JstTaxShare(tax, level, JST_LEVEL_NAMES[level] ?: level, amounts.toDto())
