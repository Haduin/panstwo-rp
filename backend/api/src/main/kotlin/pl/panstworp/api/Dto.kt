package pl.panstworp.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import pl.panstworp.persistence.ImportRunRecord
import pl.panstworp.persistence.MonthlyTotal
import pl.panstworp.persistence.PlanAndExecution
import pl.panstworp.persistence.StoredBudgetLine
import pl.panstworp.persistence.StoredProcess

@Serializable
enum class ProposerDto {
    @SerialName("government") GOVERNMENT,
    @SerialName("deputies") DEPUTIES,
    @SerialName("senate") SENATE,
    @SerialName("president") PRESIDENT,
    @SerialName("citizens") CITIZENS,
    @SerialName("committee") COMMITTEE,
    @SerialName("other") OTHER,
}

/** Rekord listy: proces legislacyjny z najważniejszymi datami (ISO 8601). */
@Serializable
data class ProcessSummary(
    val term: Int,
    val number: String,
    val title: String,
    val proposer: ProposerDto,
    val receivedOn: String?,
    val passedOn: String?,
    val signedOn: String?,
    val fetchedAt: String,
)

@Serializable
data class ProcessPage(val items: List<ProcessSummary>, val total: Long, val page: Int, val pageSize: Int)

@Serializable
data class ImportError(val key: String, val message: String)

@Serializable
data class ImportRun(
    val id: Long,
    val source: String,
    val mode: String,
    val startedAt: String,
    val finishedAt: String?,
    val recordCount: Int?,
    val errors: List<ImportError>,
)

@Serializable
data class Problem(val message: String)

fun StoredProcess.toDto() = ProcessSummary(
    term = process.term,
    number = process.number,
    title = process.title,
    proposer = ProposerDto.valueOf(process.proposer.name),
    receivedOn = process.keyDates.received?.toString(),
    passedOn = process.keyDates.passed?.toString(),
    signedOn = process.keyDates.signed?.toString(),
    fetchedAt = fetchedAt.toString(),
)

/** Kwoty w zł narastająco od początku roku; `planAfterChanges` to plan po zmianach, nie plan z ustawy budżetowej. */
@Serializable
data class BudgetAmounts(val planAfterChanges: Double, val executed: Double)

/** Dochody, wydatki i deficyt (dochody − wydatki, ujemny przy deficycie) narastająco do końca miesiąca. */
@Serializable
data class BudgetMonth(val month: Int, val revenue: BudgetAmounts, val expenditure: BudgetAmounts, val deficit: BudgetAmounts)

/** Wiersz zestawienia: źródło dochodów (vat, excise, cit, pit, other) albo dział klasyfikacji budżetowej. */
@Serializable
data class BudgetLine(val code: String, val name: String, val amounts: BudgetAmounts)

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

private val REVENUE_SOURCE_NAMES = mapOf(
    "vat" to "Podatek od towarów i usług (VAT)",
    "excise" to "Podatek akcyzowy",
    "cit" to "Podatek dochodowy od osób prawnych (CIT)",
    "pit" to "Podatek dochodowy od osób fizycznych (PIT)",
    "other" to "Pozostałe dochody",
)

fun PlanAndExecution.toDto() = BudgetAmounts(plan.toDouble(), executed.toDouble())

fun MonthlyTotal.toDto() = BudgetMonth(month, revenue.toDto(), expenditure.toDto(), deficit.toDto())

fun StoredBudgetLine.toRevenueDto() = BudgetLine(code, REVENUE_SOURCE_NAMES.getValue(code), amounts.toDto())

fun StoredBudgetLine.toDivisionDto() = BudgetLine(code, name ?: "Dział $code", amounts.toDto())

fun ImportRunRecord.toDto() = ImportRun(
    id = id,
    source = source,
    mode = mode,
    startedAt = startedAt.toString(),
    finishedAt = finishedAt?.toString(),
    recordCount = recordCount,
    errors = errors.map { ImportError(it.key, it.message) },
)
