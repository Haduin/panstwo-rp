@file:OptIn(ExperimentalSerializationApi::class)

package pl.panstworp.api.models

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.EncodeDefault.Mode.NEVER
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import pl.panstworp.domain.VotingRecord
import pl.panstworp.domain.byClub
import pl.panstworp.domain.offClubVotes
import pl.panstworp.persistence.repositories.StoredVoting
import pl.panstworp.persistence.repositories.VotingSummary

/** Rodzaj głosowania: elektroniczne, tradycyjne (kartkami) albo na listę (wybór spośród kandydatów, np. Marszałka). */
@Serializable
enum class VotingKindDto { @SerialName("electronic") ELECTRONIC, @SerialName("traditional") TRADITIONAL, @SerialName("on_list") ON_LIST, @SerialName("other") OTHER }

/** Głos posła; `on_list`: głos oddany w głosowaniu na listę (wybory kandydatów są poza tym kontraktem). */
@Serializable
enum class VoteDto {
    @SerialName("yes") YES, @SerialName("no") NO, @SerialName("abstain") ABSTAIN, @SerialName("absent") ABSENT,
    @SerialName("on_list") ON_LIST, @SerialName("other") OTHER,
}

/** Głosy klubu w chwili głosowania; `club` null: poseł bez oznaczenia klubu. `onList`: głosy oddane w głosowaniu na listę. */
@Serializable
data class ClubResultDto(
    @EncodeDefault(NEVER) val club: String? = null,
    val yes: Int,
    val no: Int,
    val abstain: Int,
    val absent: Int,
    val onList: Int,
)

/** Głos imienny: poseł (ID i imię z nazwiskiem z API Sejmu), klub w chwili głosowania i głos. */
@Serializable
data class MpVoteDto(val mpId: Int, val name: String, @EncodeDefault(NEVER) val club: String? = null, val vote: VoteDto)

/**
 * Wymagana większość z API Sejmu: zwykła, bezwzględna, większość ustawowej liczby posłów, bezwzględna większość
 * ustawowej liczby posłów, 3/5 głosów; `other`: rodzaj spoza tej listy.
 */
@Serializable
enum class VotingMajorityDto {
    @SerialName("simple") SIMPLE_MAJORITY, @SerialName("absolute") ABSOLUTE_MAJORITY, @SerialName("statutory") STATUTORY_MAJORITY,
    @SerialName("absolute_statutory") ABSOLUTE_STATUTORY_MAJORITY, @SerialName("three_fifths") MAJORITY_THREE_FIFTHS, @SerialName("other") OTHER,
}

/** Opcja głosowania na listę (np. kandydat na Marszałka) z liczbą głosów za nią. */
@Serializable
data class VotingOptionDto(val index: Int, val option: String, val votes: Int)

/** Głos posła inny niż głos większości obecnych członków jego klubu (`clubVote`) w tym głosowaniu. */
@Serializable
data class OffClubVoteDto(val mpId: Int, val name: String, val club: String, val vote: VoteDto, val clubVote: VoteDto)

/** Proces legislacyjny, do którego etapu prowadzi głosowanie. */
@Serializable
data class VotingProcessDto(val number: String, val title: String)

/**
 * Głosowanie Sejmu z głosami imiennymi. `legislative`: głosowanie należy do procesu legislacyjnego (jest w etapach
 * któregoś z `processes`); pozostałe to m.in. uchwały, wybory i wnioski formalne. `votedAt` w ISO 8601 (UTC).
 */
@Serializable
data class VotingDetail(
    val term: Int,
    val sitting: Int,
    val number: Int,
    val sittingDay: Int,
    val votedAt: String,
    val kind: VotingKindDto,
    val title: String,
    @EncodeDefault(NEVER) val topic: String? = null,
    @EncodeDefault(NEVER) val description: String? = null,
    val result: VotingDto,
    val notParticipating: Int,
    val totalVoted: Int,
    @EncodeDefault(NEVER) val majority: VotingMajorityDto? = null,
    /** próg z API Sejmu (`majorityVotes`): liczba głosów wymagana przy tej większości */
    @EncodeDefault(NEVER) val majorityVotes: Int? = null,
    /** wyniki opcji głosowania na listę; puste dla zwykłego głosowania */
    val options: List<VotingOptionDto>,
    val legislative: Boolean,
    val processes: List<VotingProcessDto>,
    val clubs: List<ClubResultDto>,
    /** głosy inne niż większość klubu, alfabetycznie; reguła w `VotingRecord.offClubVotes` */
    val offClub: List<OffClubVoteDto>,
    val votes: List<MpVoteDto>,
)

/** Głosowanie na liście głosowań kadencji, bez głosów imiennych. */
@Serializable
data class VotingSummaryDto(
    val term: Int,
    val sitting: Int,
    val number: Int,
    val sittingDay: Int,
    val votedAt: String,
    val kind: VotingKindDto,
    val title: String,
    @EncodeDefault(NEVER) val topic: String? = null,
    @EncodeDefault(NEVER) val description: String? = null,
    val result: VotingDto,
    val notParticipating: Int,
    val legislative: Boolean,
)

/** Strona listy głosowań; `sittings`: numery wszystkich posiedzeń kadencji z głosowaniami, od najnowszego (do filtra). */
@Serializable
data class VotingPage(val items: List<VotingSummaryDto>, val total: Long, val page: Int, val pageSize: Int, val sittings: List<Int>)

fun StoredVoting.toDto(): VotingDetail = VotingDetail(
    term = record.term,
    sitting = record.sitting,
    number = record.number,
    sittingDay = record.sittingDay,
    votedAt = record.votedAt.toString(),
    kind = record.kindDto(),
    title = record.title,
    topic = record.topic,
    description = record.description,
    result = record.result.toDto(),
    notParticipating = record.notParticipating,
    totalVoted = record.totalVoted,
    majority = record.majorityType?.let { m -> VotingMajorityDto.entries.find { it.name == m } ?: VotingMajorityDto.OTHER },
    majorityVotes = record.majorityVotes,
    options = record.options?.let { options ->
        (Json.parseToJsonElement(options) as? JsonArray).orEmpty().map {
            val o = it.jsonObject
            VotingOptionDto(o.getValue("optionIndex").jsonPrimitive.int, o.getValue("option").jsonPrimitive.content, o.getValue("votes").jsonPrimitive.int)
        }
    }.orEmpty(),
    legislative = processes.isNotEmpty(),
    processes = processes.map { VotingProcessDto(it.number, it.title) },
    clubs = record.byClub().map { ClubResultDto(it.club, it.yes, it.no, it.abstain, it.absent, it.other) },
    offClub = record.offClubVotes().map {
        OffClubVoteDto(it.vote.mpId, name(it.vote.mpId), it.club, voteDto(it.vote.vote), voteDto(it.clubVote))
    }.sortedBy { it.name },
    votes = record.votes.map { v -> MpVoteDto(v.mpId, name(v.mpId), v.club, voteDto(v.vote)) }.sortedBy { it.name },
)

private fun StoredVoting.name(mpId: Int) = names[mpId] ?: "poseł nr $mpId"

private fun voteDto(vote: String) = if (vote == "VOTE_VALID") VoteDto.ON_LIST else VoteDto.entries.find { it.name == vote } ?: VoteDto.OTHER

private fun VotingRecord.kindDto() = VotingKindDto.entries.find { it.name == kind } ?: VotingKindDto.OTHER

fun VotingSummary.toDto() = VotingSummaryDto(
    term = record.term,
    sitting = record.sitting,
    number = record.number,
    sittingDay = record.sittingDay,
    votedAt = record.votedAt.toString(),
    kind = record.kindDto(),
    title = record.title,
    topic = record.topic,
    description = record.description,
    result = record.result.toDto(),
    notParticipating = record.notParticipating,
    legislative = legislative,
)
