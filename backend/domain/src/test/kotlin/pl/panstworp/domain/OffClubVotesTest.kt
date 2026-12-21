package pl.panstworp.domain

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class OffClubVotesTest {
    private fun voting(vararg votes: Pair<String?, String>) = VotingRecord(
        term = 10, sitting = 1, number = 1, sittingDay = 1, votedAt = Instant.EPOCH, kind = "ELECTRONIC", title = "t",
        topic = null, description = null, majorityType = null, majorityVotes = null, result = Voting(0, 0, 0),
        notParticipating = 0, totalVoted = 0, options = null,
        votes = votes.mapIndexed { i, (club, vote) -> Vote(i + 1, club, vote, null) },
    )

    private fun VotingRecord.off() = offClubVotes().map { Triple(it.vote.mpId, it.vote.vote, it.clubVote) }

    @Test
    fun `a member voting against the majority of present club members is listed, absent ones are not counted`() {
        val v = voting("A" to "YES", "A" to "YES", "A" to "NO", "A" to "ABSENT", "A" to "ABSENT", "A" to "ABSENT", "B" to "NO", "B" to "NO", "B" to "NO")
        assertEquals(listOf(Triple(3, "NO", "YES")), v.off())
    }

    @Test
    fun `a tie, fewer than three present and unaffiliated MPs give no majority`() {
        val tie = voting("A" to "YES", "A" to "YES", "A" to "NO", "A" to "NO")
        val small = voting("A" to "YES", "A" to "NO", "A" to "ABSENT", "A" to "ABSENT")
        val unaffiliated = voting("niez." to "YES", "niez." to "YES", "niez." to "NO", null to "YES", null to "YES", null to "NO")
        assertEquals(emptyList(), tie.off() + small.off() + unaffiliated.off())
    }

    @Test
    fun `abstaining against a club voting yes counts as a different vote`() {
        assertEquals(listOf(Triple(4, "ABSTAIN", "YES")), voting("A" to "YES", "A" to "YES", "A" to "YES", "A" to "ABSTAIN").off())
    }
}
