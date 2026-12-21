package pl.panstworp.persistence.tables

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.date
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone
import org.jetbrains.exposed.v1.json.jsonb

// Kluby, komisje i głosowania Sejmu.

internal object ClubTable : Table("club") {
    val term = integer("term")
    val id = text("id")
    val name = text("name")
    override val primaryKey = PrimaryKey(term, id)
}

internal object ClubMemberTable : Table("club_member") {
    val term = integer("term")
    val clubId = text("club_id")
    val mpId = integer("mp_id")
    val function = text("function").nullable()
    val joinDate = date("join_date").nullable()
    override val primaryKey = PrimaryKey(term, clubId, mpId)
}

internal object CommitteeTable : Table("committee") {
    val term = integer("term")
    val code = text("code")
    val name = text("name")
    val nameGenitive = text("name_genitive").nullable()
    val type = text("type")
    val scope = text("scope").nullable()
    val appointmentDate = date("appointment_date").nullable()
    val compositionDate = date("composition_date").nullable()
    override val primaryKey = PrimaryKey(term, code)
}

internal object CommitteeMemberTable : Table("committee_member") {
    val term = integer("term")
    val code = text("code")
    val mpId = integer("mp_id")
    val club = text("club").nullable()
    val function = text("function").nullable()
    val joinDate = date("join_date").nullable()
    override val primaryKey = PrimaryKey(term, code, mpId)
}

internal object VotingTable : Table("voting") {
    val term = integer("term")
    val sitting = integer("sitting")
    val number = integer("number")
    val sittingDay = integer("sitting_day")
    val votedAt = timestampWithTimeZone("voted_at")
    val kind = text("kind")
    val title = text("title")
    val topic = text("topic").nullable()
    val description = text("description").nullable()
    val majorityType = text("majority_type").nullable()
    val majorityVotes = integer("majority_votes").nullable()
    val yes = integer("yes")
    val no = integer("no")
    val abstain = integer("abstain")
    val notParticipating = integer("not_participating")
    val totalVoted = integer("total_voted")
    val votingOptions = jsonb<String>("options", { it }, { it }).nullable()
    val rawResponseId = long("raw_response_id")
    override val primaryKey = PrimaryKey(term, sitting, number)
}

internal object VoteTable : Table("vote") {
    val term = integer("term")
    val sitting = integer("sitting")
    val number = integer("number")
    val mpId = integer("mp_id")
    val club = text("club").nullable()
    val vote = text("vote")
    val listVotes = jsonb<String>("list_votes", { it }, { it }).nullable()
    override val primaryKey = PrimaryKey(term, sitting, number, mpId)
}
