@file:OptIn(ExperimentalSerializationApi::class)

package pl.panstworp.api

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.EncodeDefault.Mode.NEVER
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import pl.panstworp.persistence.ImportRunRecord
import pl.panstworp.domain.Stage
import pl.panstworp.domain.Voting
import pl.panstworp.domain.finalVoting
import pl.panstworp.persistence.StoredProcess
import pl.panstworp.persistence.StoredProcessDetail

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

/** Projekt ustawy (przed podpisem Prezydenta, także po wecie) albo ustawa (po podpisie). */
@Serializable
enum class ProcessKindDto { @SerialName("project") PROJECT, @SerialName("law") LAW }

@Serializable
enum class ProjectStatusDto {
    @SerialName("in_sejm") IN_SEJM,
    @SerialName("passed_by_sejm") PASSED_BY_SEJM,
    @SerialName("in_senate") IN_SENATE,
    @SerialName("with_president") WITH_PRESIDENT,
    @SerialName("vetoed") VETOED,
    @SerialName("referred_to_tribunal") REFERRED_TO_TRIBUNAL,
    @SerialName("rejected") REJECTED,
}

/** Rekord listy: proces legislacyjny z najważniejszymi datami (ISO 8601); `status` tylko dla projektu ustawy. */
@Serializable
data class ProcessSummary(
    val term: Int,
    val number: String,
    val title: String,
    val proposer: ProposerDto,
    val kind: ProcessKindDto,
    @EncodeDefault(NEVER) val status: ProjectStatusDto? = null,
    val receivedOn: String?,
    val passedOn: String?,
    val signedOn: String?,
    val fetchedAt: String,
)

/** Wynik głosowania: za, przeciw, wstrzymujący się. */
@Serializable
data class VotingDto(val yes: Int, val no: Int, val abstain: Int)

/** Etap procesu z datą (ISO 8601, brak dla etapu końcowego), typem z API Sejmu i etapami podrzędnymi. */
@Serializable
data class StageDto(
    val date: String?,
    val type: String?,
    val name: String,
    val decision: String?,
    val printNumber: String?,
    @EncodeDefault(NEVER) val voting: VotingDto? = null,
    val children: List<StageDto>,
)

/** Szczegóły procesu: dane z listy, drzewo etapów i wynik głosowania nad całością (III czytanie). */
@Serializable
data class ProcessDetail(val process: ProcessSummary, @EncodeDefault(NEVER) val finalVoting: VotingDto? = null, val stages: List<StageDto>)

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
    kind = if (process.status == null) ProcessKindDto.LAW else ProcessKindDto.PROJECT,
    status = process.status?.let { ProjectStatusDto.valueOf(it.name) },
    receivedOn = process.keyDates.received?.toString(),
    passedOn = process.keyDates.passed?.toString(),
    signedOn = process.keyDates.signed?.toString(),
    fetchedAt = fetchedAt.toString(),
)

fun Voting.toDto() = VotingDto(yes, no, abstain)

fun Stage.toDto(): StageDto =
    StageDto(date?.toString(), type, name, decision, printNumber, voting?.toDto(), children.map { it.toDto() })

fun StoredProcessDetail.toDto() = ProcessDetail(stored.toDto(), finalVoting(stages)?.toDto(), stages.map { it.toDto() })

fun ImportRunRecord.toDto() = ImportRun(
    id = id,
    source = source,
    mode = mode,
    startedAt = startedAt.toString(),
    finishedAt = finishedAt?.toString(),
    recordCount = recordCount,
    errors = errors.map { ImportError(it.key, it.message) },
)
