package pl.panstworp.persistence.repositories

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import pl.panstworp.persistence.database.dbQuery
import pl.panstworp.persistence.tables.*
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder
import pl.panstworp.domain.Club
import pl.panstworp.domain.Committee
import pl.panstworp.domain.Mp
import pl.panstworp.domain.Vote
import pl.panstworp.domain.Voting
import pl.panstworp.domain.VotingRecord

class ExposedParliamentRepository(private val db: Database) : ParliamentRepository {
    override suspend fun saveMps(term: Int, mps: List<Mp>, rawResponseId: Long) {
        db.dbQuery {
            val r = PersonRoleTable
            val people = r.select(r.sourceId, r.personId).where { (r.kind eq MP_ROLE) and (r.term eq term) }
                .associate { it[r.sourceId] to it[r.personId] }
            for (mp in mps) {
                val existing = people[mp.id.toString()]
                val personId = existing ?: PersonTable.insert { it.person(mp) } get PersonTable.id
                if (existing != null) PersonTable.update({ PersonTable.id eq existing }) { it.person(mp) }
                r.upsert(r.kind, r.term, r.sourceId) {
                    it[r.personId] = personId
                    it[kind] = MP_ROLE
                    it[r.term] = term
                    it[sourceId] = mp.id.toString()
                    it[active] = mp.active
                    it[startedOn] = mp.oathDate
                    it[endedOn] = mp.mandateExpiry
                    it[endReason] = mp.endReason
                    it[club] = mp.club
                    it[districtNum] = mp.districtNum
                    it[districtName] = mp.districtName
                    it[voivodeship] = mp.voivodeship
                    it[r.rawResponseId] = rawResponseId
                }
            }
        }
    }

    private fun UpdateBuilder<*>.person(mp: Mp) {
        val p = PersonTable
        this[p.firstName] = mp.firstName
        this[p.secondName] = mp.secondName
        this[p.lastName] = mp.lastName
        this[p.firstLastName] = mp.firstLastName
        this[p.accusativeName] = mp.accusativeName
        this[p.birthDate] = mp.birthDate
    }

    override suspend fun mpNames(term: Int): List<MpName> = db.dbQuery {
        val r = PersonRoleTable
        val p = PersonTable
        r.join(p, JoinType.INNER, r.personId, p.id).select(r.sourceId, p.firstLastName, p.accusativeName)
            .where { (r.kind eq MP_ROLE) and (r.term eq term) }
            .map { MpName(it[r.sourceId].toInt(), it[p.firstLastName], it[p.accusativeName]) }
    }

    override suspend fun saveClubs(term: Int, clubs: List<Club>) {
        db.dbQuery {
            ClubTable.deleteWhere { ClubTable.term eq term }
            ClubTable.batchInsert(clubs) {
                this[ClubTable.term] = term
                this[ClubTable.id] = it.id
                this[ClubTable.name] = it.name
            }
            ClubMemberTable.batchInsert(clubs.flatMap { c -> c.members.map { c.id to it } }) { (clubId, m) ->
                this[ClubMemberTable.term] = term
                this[ClubMemberTable.clubId] = clubId
                this[ClubMemberTable.mpId] = m.mpId
                this[ClubMemberTable.function] = m.function
                this[ClubMemberTable.joinDate] = m.joinDate
            }
        }
    }

    override suspend fun saveCommittees(term: Int, committees: List<Committee>) {
        db.dbQuery {
            CommitteeTable.deleteWhere { CommitteeTable.term eq term }
            CommitteeTable.batchInsert(committees) {
                this[CommitteeTable.term] = term
                this[CommitteeTable.code] = it.code
                this[CommitteeTable.name] = it.name
                this[CommitteeTable.nameGenitive] = it.nameGenitive
                this[CommitteeTable.type] = it.type
                this[CommitteeTable.scope] = it.scope
                this[CommitteeTable.appointmentDate] = it.appointmentDate
                this[CommitteeTable.compositionDate] = it.compositionDate
            }
            CommitteeMemberTable.batchInsert(committees.flatMap { c -> c.members.map { c.code to it } }) { (code, m) ->
                this[CommitteeMemberTable.term] = term
                this[CommitteeMemberTable.code] = code
                this[CommitteeMemberTable.mpId] = m.mpId
                this[CommitteeMemberTable.club] = m.club
                this[CommitteeMemberTable.function] = m.function
                this[CommitteeMemberTable.joinDate] = m.joinDate
            }
        }
    }

    override suspend fun counts(term: Int): Map<String, Long> = db.dbQuery {
        mapOf(
            "mps" to PersonRoleTable.selectAll().where { (PersonRoleTable.kind eq MP_ROLE) and (PersonRoleTable.term eq term) }.count(),
            "clubs" to ClubTable.selectAll().where { ClubTable.term eq term }.count(),
            "clubMembers" to ClubMemberTable.selectAll().where { ClubMemberTable.term eq term }.count(),
            "committees" to CommitteeTable.selectAll().where { CommitteeTable.term eq term }.count(),
            "committeeMembers" to CommitteeMemberTable.selectAll().where { CommitteeMemberTable.term eq term }.count(),
            "votings" to VotingTable.selectAll().where { VotingTable.term eq term }.count(),
        )
    }

    override suspend fun saveVoting(v: VotingRecord, rawResponseId: Long) {
        db.dbQuery {
            val t = VotingTable
            t.deleteWhere { (t.term eq v.term) and (t.sitting eq v.sitting) and (t.number eq v.number) }
            t.insert {
                it[term] = v.term
                it[sitting] = v.sitting
                it[number] = v.number
                it[sittingDay] = v.sittingDay
                it[votedAt] = v.votedAt.odt()
                it[kind] = v.kind
                it[title] = v.title
                it[topic] = v.topic
                it[description] = v.description
                it[majorityType] = v.majorityType
                it[majorityVotes] = v.majorityVotes
                it[yes] = v.result.yes
                it[no] = v.result.no
                it[abstain] = v.result.abstain
                it[notParticipating] = v.notParticipating
                it[totalVoted] = v.totalVoted
                it[votingOptions] = v.options
                it[t.rawResponseId] = rawResponseId
            }
            VoteTable.batchInsert(v.votes) {
                this[VoteTable.term] = v.term
                this[VoteTable.sitting] = v.sitting
                this[VoteTable.number] = v.number
                this[VoteTable.mpId] = it.mpId
                this[VoteTable.club] = it.club
                this[VoteTable.vote] = it.vote
                this[VoteTable.listVotes] = it.listVotes
            }
        }
    }

    override suspend fun votingRawIds(term: Int): Set<Long> = db.dbQuery {
        VotingTable.select(VotingTable.rawResponseId).where { VotingTable.term eq term }.map { it[VotingTable.rawResponseId] }.toSet()
    }

    override suspend fun voting(term: Int, sitting: Int, number: Int): StoredVoting? = db.dbQuery {
        val t = VotingTable
        val row = t.selectAll().where { (t.term eq term) and (t.sitting eq sitting) and (t.number eq number) }.singleOrNull()
            ?: return@dbQuery null
        val votes = VoteTable.selectAll()
            .where { (VoteTable.term eq term) and (VoteTable.sitting eq sitting) and (VoteTable.number eq number) }
            .map { Vote(it[VoteTable.mpId], it[VoteTable.club], it[VoteTable.vote], it[VoteTable.listVotes]) }
        val r = PersonRoleTable
        val p = PersonTable
        val names = r.join(p, JoinType.INNER, r.personId, p.id).select(r.sourceId, p.firstLastName)
            .where { (r.kind eq MP_ROLE) and (r.term eq term) }
            .associate { it[r.sourceId].toInt() to it[p.firstLastName] }
        val s = StageTable
        val lp = LegislativeProcessTable
        val processes = s.join(lp, JoinType.INNER, additionalConstraint = { (s.term eq lp.term) and (s.number eq lp.number) })
            .select(lp.number, lp.title)
            .where { (s.term eq term) and (s.votingSitting eq sitting) and (s.votingNumber eq number) }
            .withDistinct()
            .map { VotingProcess(it[lp.number], it[lp.title]) }
        StoredVoting(row.toVotingRecord(votes), names, processes)
    }

    override suspend fun votings(term: Int, sitting: Int?, legislative: Boolean?, query: String?, offset: Long, limit: Int): Page<VotingSummary> = db.dbQuery {
        val t = VotingTable
        val s = StageTable
        val isLegislative = exists(
            s.select(s.term).where { (s.term eq t.term) and (s.votingSitting eq t.sitting) and (s.votingNumber eq t.number) },
        )
        val pattern = query?.takeIf { it.isNotBlank() }?.let(::containsPattern)
        val conditions = listOfNotNull(
            t.term eq term,
            sitting?.let { t.sitting eq it },
            legislative?.let { if (it) isLegislative else not(isLegislative) },
            pattern?.let { (t.title.lowerCase() like it) or (t.topic.lowerCase() like it) },
        )
        val q = t.selectAll().where { conditions.reduce { a, b -> a and b } }
        val total = q.count()
        val legislativeKeys = s.select(s.votingSitting, s.votingNumber)
            .where { (s.term eq term) and s.votingSitting.isNotNull() }
            .map { it[s.votingSitting] to it[s.votingNumber] }.toSet()
        val items = q.orderBy(t.votedAt to SortOrder.DESC, t.number to SortOrder.DESC).limit(limit).offset(offset).map {
            VotingSummary(it.toVotingRecord(emptyList()), (it[t.sitting] to it[t.number]) in legislativeKeys)
        }
        Page(items, total)
    }

    override suspend fun sittings(term: Int): List<Int> = db.dbQuery {
        VotingTable.select(VotingTable.sitting).where { VotingTable.term eq term }.withDistinct()
            .map { it[VotingTable.sitting] }.sortedDescending()
    }
}


private fun ResultRow.toVotingRecord(votes: List<Vote>): VotingRecord {
    val t = VotingTable
    return VotingRecord(
        term = this[t.term], sitting = this[t.sitting], number = this[t.number],
        sittingDay = this[t.sittingDay], votedAt = this[t.votedAt].toInstant(), kind = this[t.kind], title = this[t.title],
        topic = this[t.topic], description = this[t.description], majorityType = this[t.majorityType], majorityVotes = this[t.majorityVotes],
        result = Voting(this[t.yes], this[t.no], this[t.abstain]), notParticipating = this[t.notParticipating], totalVoted = this[t.totalVoted],
        options = this[t.votingOptions], votes = votes,
    )
}
