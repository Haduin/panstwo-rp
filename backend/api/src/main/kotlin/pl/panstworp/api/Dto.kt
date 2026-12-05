package pl.panstworp.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import pl.panstworp.persistence.ImportRunRecord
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

fun ImportRunRecord.toDto() = ImportRun(
    id = id,
    source = source,
    mode = mode,
    startedAt = startedAt.toString(),
    finishedAt = finishedAt?.toString(),
    recordCount = recordCount,
    errors = errors.map { ImportError(it.key, it.message) },
)
