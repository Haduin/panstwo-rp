package pl.panstworp.domain

import java.time.Instant
import java.time.LocalDate

/**
 * Poseł w kadencji z `/MP` API Sejmu; [id] jest nadawane w obrębie kadencji (ta sama osoba ma inne ID w innej kadencji).
 * [club]: klub w chwili pobrania; [endReason]: przyczyna wygaśnięcia mandatu („Powołany na stanowisko…”).
 */
data class Mp(
    val term: Int,
    val id: Int,
    val firstName: String,
    val secondName: String?,
    val lastName: String,
    val firstLastName: String,
    val accusativeName: String?,
    val birthDate: LocalDate?,
    val active: Boolean,
    val club: String?,
    val districtNum: Int?,
    val districtName: String?,
    val voivodeship: String?,
    val oathDate: LocalDate?,
    val mandateExpiry: LocalDate?,
    val endReason: String?,
)

/** Klub albo koło poselskie z członkami; [function] członka np. „przewodniczący”, null dla szeregowego. */
data class Club(val term: Int, val id: String, val name: String, val members: List<ClubMember>)
data class ClubMember(val mpId: Int, val function: String?, val joinDate: LocalDate?)

/** Komisja sejmowa z pełnym składem; [type]: STANDING, EXTRAORDINARY albo INVESTIGATIVE. */
data class Committee(
    val term: Int,
    val code: String,
    val name: String,
    val nameGenitive: String?,
    val type: String,
    val scope: String?,
    val appointmentDate: LocalDate?,
    val compositionDate: LocalDate?,
    val members: List<CommitteeMember>,
)
data class CommitteeMember(val mpId: Int, val club: String?, val function: String?, val joinDate: LocalDate?)

/**
 * Głosowanie Sejmu z głosami imiennymi. [kind]: ELECTRONIC, TRADITIONAL albo ON_LIST (wybór z listy, np. Marszałka);
 * [options]: opcje głosowania na listę jako JSON z API, null dla zwykłego.
 */
data class VotingRecord(
    val term: Int,
    val sitting: Int,
    val number: Int,
    val sittingDay: Int,
    val votedAt: Instant,
    val kind: String,
    val title: String,
    val topic: String?,
    val description: String?,
    val majorityType: String?,
    val majorityVotes: Int?,
    val result: Voting,
    val notParticipating: Int,
    val totalVoted: Int,
    val options: String?,
    val votes: List<Vote>,
)

/** Głos posła: [vote] YES, NO, ABSTAIN, ABSENT albo VOTE_VALID (na listę, wtedy wybory w [listVotes] jako JSON); [club] w chwili głosowania. */
data class Vote(val mpId: Int, val club: String?, val vote: String, val listVotes: String?)

/** Podpisany pod projektem poselskim; [mpId] null, gdy nazwiska z druku nie ma wśród posłów kadencji. */
data class Sponsor(val name: String, val mpId: Int?, val representative: Boolean)

/** Głosy jednego klubu (klub w chwili głosowania; null: poseł niezrzeszony bez oznaczenia); [other]: głosy na listę (VOTE_VALID). */
data class ClubResult(val club: String?, val yes: Int, val no: Int, val abstain: Int, val absent: Int, val other: Int)

/** Wynik głosowania w podziale na kluby, od najliczniejszego. */
fun VotingRecord.byClub(): List<ClubResult> = votes.groupBy { it.club }.map { (club, votes) ->
    fun count(vote: String) = votes.count { it.vote == vote }
    ClubResult(club, count("YES"), count("NO"), count("ABSTAIN"), count("ABSENT"), votes.count { it.vote !in COUNTED })
}.sortedWith(compareByDescending<ClubResult> { it.yes + it.no + it.abstain + it.absent + it.other }.thenBy { it.club })

private val COUNTED = setOf("YES", "NO", "ABSTAIN", "ABSENT")

/** Głos posła różny od głosu większości obecnych członków jego klubu ([clubVote]) w tym samym głosowaniu. */
data class OffClubVote(val vote: Vote, val club: String, val clubVote: String)

/**
 * Głosy inne niż większość klubu: większość to najczęstszy głos (YES, NO, ABSTAIN) wśród obecnych członków klubu.
 * Klub jest pomijany przy remisie, przy mniej niż [MIN_PRESENT] obecnych i dla posłów niezrzeszonych (nie są klubem).
 */
fun VotingRecord.offClubVotes(): List<OffClubVote> = votes
    .filter { it.vote in CAST && it.club != UNAFFILIATED }
    .mapNotNull { vote -> vote.club?.let { it to vote } }
    .groupBy({ it.first }, { it.second })
    .flatMap { (club, present) ->
        if (present.size < MIN_PRESENT) return@flatMap emptyList()
        val counts = present.groupingBy { it.vote }.eachCount().entries.sortedByDescending { it.value }
        if (counts.size > 1 && counts[0].value == counts[1].value) return@flatMap emptyList()
        val majority = counts[0].key
        present.filter { it.vote != majority }.map { OffClubVote(it, club, majority) }
    }

private val CAST = setOf("YES", "NO", "ABSTAIN")
private const val MIN_PRESENT = 3
/** oznaczenie posłów niezrzeszonych w polu `club` głosów API Sejmu */
private const val UNAFFILIATED = "niez."
