package pl.panstworp.persistence

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import pl.panstworp.domain.Club
import pl.panstworp.domain.Committee
import pl.panstworp.domain.Mp
import pl.panstworp.domain.Vote
import pl.panstworp.domain.Voting
import pl.panstworp.domain.VotingRecord

private const val MP = "mp"

/** Poseł kadencji do dopasowania nazwisk z druków: [firstLastName] w mianowniku, [accusativeName] w bierniku. */
data class MpName(val id: Int, val firstLastName: String, val accusativeName: String?)

/** Proces, do którego etapu prowadzi głosowanie (głosowanie ustawowe). */
data class VotingProcess(val number: String, val title: String)

/** Głosowanie z nazwiskami głosujących (ID posła → imię i nazwisko) i procesami, których dotyczy (puste: głosowanie nieustawowe). */
data class StoredVoting(val record: VotingRecord, val names: Map<Int, String>, val processes: List<VotingProcess>)

/** Posłowie, kluby, komisje i głosowania Sejmu; dane kadencji zastępowane przy każdym wyprowadzeniu. */
class Parliament(private val db: Database) {
    /**
     * Zapisuje posłów kadencji jako osoby z rolą `mp`; mandat (kadencja, ID z `/MP`) zachowuje swoją osobę między przebiegami.
     * shortcut: osoba tworzona dla każdego mandatu osobno, łączenie tej samej osoby między kadencjami i źródłami w #66.
     */
    fun saveMps(term: Int, mps: List<Mp>, rawResponseId: Long) {
        transaction(db) {
            val r = PersonRoleTable
            val people = r.select(r.sourceId, r.personId).where { (r.kind eq MP) and (r.term eq term) }
                .associate { it[r.sourceId] to it[r.personId] }
            for (mp in mps) {
                val existing = people[mp.id.toString()]
                val personId = existing ?: PersonTable.insert { it.person(mp) } get PersonTable.id
                if (existing != null) PersonTable.update({ PersonTable.id eq existing }) { it.person(mp) }
                r.upsert(r.kind, r.term, r.sourceId) {
                    it[r.personId] = personId
                    it[kind] = MP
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

    fun mpNames(term: Int): List<MpName> = transaction(db) {
        val r = PersonRoleTable
        val p = PersonTable
        r.join(p, JoinType.INNER, r.personId, p.id).select(r.sourceId, p.firstLastName, p.accusativeName)
            .where { (r.kind eq MP) and (r.term eq term) }
            .map { MpName(it[r.sourceId].toInt(), it[p.firstLastName], it[p.accusativeName]) }
    }

    fun saveClubs(term: Int, clubs: List<Club>) {
        transaction(db) {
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

    fun saveCommittees(term: Int, committees: List<Committee>) {
        transaction(db) {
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

    /** Liczba klubów i komisji kadencji oraz członków komisji (do testów i kontroli przebiegu). */
    fun counts(term: Int): Map<String, Long> = transaction(db) {
        mapOf(
            "mps" to PersonRoleTable.selectAll().where { (PersonRoleTable.kind eq MP) and (PersonRoleTable.term eq term) }.count(),
            "clubs" to ClubTable.selectAll().where { ClubTable.term eq term }.count(),
            "clubMembers" to ClubMemberTable.selectAll().where { ClubMemberTable.term eq term }.count(),
            "committees" to CommitteeTable.selectAll().where { CommitteeTable.term eq term }.count(),
            "committeeMembers" to CommitteeMemberTable.selectAll().where { CommitteeMemberTable.term eq term }.count(),
            "votings" to VotingTable.selectAll().where { VotingTable.term eq term }.count(),
        )
    }

    /** Zastępuje głosowanie razem z głosami imiennymi. */
    fun saveVoting(v: VotingRecord, rawResponseId: Long) {
        transaction(db) {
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

    /** Id surowych odpowiedzi, z których wyprowadzono zapisane głosowania kadencji: nowsza odpowiedź oznacza głosowanie do przeliczenia. */
    fun votingRawIds(term: Int): Set<Long> = transaction(db) {
        VotingTable.select(VotingTable.rawResponseId).where { VotingTable.term eq term }.map { it[VotingTable.rawResponseId] }.toSet()
    }

    fun voting(term: Int, sitting: Int, number: Int): StoredVoting? = transaction(db) {
        val t = VotingTable
        val row = t.selectAll().where { (t.term eq term) and (t.sitting eq sitting) and (t.number eq number) }.singleOrNull()
            ?: return@transaction null
        val votes = VoteTable.selectAll()
            .where { (VoteTable.term eq term) and (VoteTable.sitting eq sitting) and (VoteTable.number eq number) }
            .map { Vote(it[VoteTable.mpId], it[VoteTable.club], it[VoteTable.vote], it[VoteTable.listVotes]) }
        val r = PersonRoleTable
        val p = PersonTable
        val names = r.join(p, JoinType.INNER, r.personId, p.id).select(r.sourceId, p.firstLastName)
            .where { (r.kind eq MP) and (r.term eq term) }
            .associate { it[r.sourceId].toInt() to it[p.firstLastName] }
        val s = StageTable
        val lp = LegislativeProcessTable
        val processes = s.join(lp, JoinType.INNER, additionalConstraint = { (s.term eq lp.term) and (s.number eq lp.number) })
            .select(lp.number, lp.title)
            .where { (s.term eq term) and (s.votingSitting eq sitting) and (s.votingNumber eq number) }
            .withDistinct()
            .map { VotingProcess(it[lp.number], it[lp.title]) }
        val record = VotingRecord(
            term = term, sitting = sitting, number = number,
            sittingDay = row[t.sittingDay], votedAt = row[t.votedAt].toInstant(), kind = row[t.kind], title = row[t.title],
            topic = row[t.topic], description = row[t.description], majorityType = row[t.majorityType], majorityVotes = row[t.majorityVotes],
            result = Voting(row[t.yes], row[t.no], row[t.abstain]), notParticipating = row[t.notParticipating], totalVoted = row[t.totalVoted],
            options = row[t.votingOptions], votes = votes,
        )
        StoredVoting(record, names, processes)
    }
}
