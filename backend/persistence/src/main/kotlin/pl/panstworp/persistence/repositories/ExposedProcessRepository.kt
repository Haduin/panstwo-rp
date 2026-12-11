package pl.panstworp.persistence.repositories

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import pl.panstworp.persistence.database.dbQuery
import pl.panstworp.persistence.tables.*
import pl.panstworp.domain.Amendment
import pl.panstworp.domain.AuthorizedOffice
import pl.panstworp.domain.GovernmentRepresentative
import pl.panstworp.domain.KeyDates
import pl.panstworp.domain.LegalAct
import pl.panstworp.domain.LegislativeProcess
import pl.panstworp.domain.Osr
import pl.panstworp.domain.OsrRow
import pl.panstworp.domain.OsrSection
import pl.panstworp.domain.ProjectStatus
import pl.panstworp.domain.Proposer
import pl.panstworp.domain.Stage
import pl.panstworp.domain.Rapporteur
import pl.panstworp.domain.Sponsor
import pl.panstworp.domain.Voting
import pl.panstworp.domain.VotingKey
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset

class ExposedProcessRepository(private val db: Database) : ProcessRepository {
    override suspend fun upsert(p: LegislativeProcess, stages: List<Stage>, rawResponseId: Long, fetchedAt: Instant) {
        db.dbQuery {
            LegislativeProcessTable.upsert {
                it[term] = p.term
                it[number] = p.number
                it[title] = p.title
                it[proposer] = p.proposer.name
                it[receivedOn] = p.keyDates.received
                it[passedOn] = p.keyDates.passed
                it[signedOn] = p.keyDates.signed
                it[changedAt] = p.changedAt?.odt()
                it[status] = p.status?.name
                it[eli] = p.eli
                it[LegislativeProcessTable.fetchedAt] = fetchedAt.odt()
                it[LegislativeProcessTable.rawResponseId] = rawResponseId
            }
            StageTable.deleteWhere { (StageTable.term eq p.term) and (StageTable.number eq p.number) }
            insertStages(p.term, p.number, null, stages)
        }
    }

    private fun insertStages(term: Int, number: String, parentId: Long?, stages: List<Stage>) {
        stages.forEachIndexed { index, s ->
            val id = StageTable.insert {
                it[StageTable.term] = term
                it[StageTable.number] = number
                it[StageTable.parentId] = parentId
                it[position] = index
                it[date] = s.date
                it[type] = s.type
                it[name] = s.name
                it[decision] = s.decision
                it[printNumber] = s.printNumber
                it[votingYes] = s.voting?.yes
                it[votingNo] = s.voting?.no
                it[votingAbstain] = s.voting?.abstain
                it[votingSitting] = s.votingKey?.sitting
                it[votingNumber] = s.votingKey?.number
                it[rapporteurMpId] = s.rapporteur?.mpId
                it[rapporteurName] = s.rapporteur?.name
            } get StageTable.id
            insertStages(term, number, id, s.children)
        }
    }

    override suspend fun search(query: String?, law: Boolean?, status: ProjectStatus?, offset: Long, limit: Int): Page<StoredProcess> = db.dbQuery {
        val t = LegislativeProcessTable
        val conditions = listOfNotNull(
            query?.takeIf { it.isNotBlank() }?.let { t.title.lowerCase() like containsPattern(it) },
            law?.let { if (it) t.status.isNull() else t.status.isNotNull() },
            status?.let { t.status eq it.name },
        )
        val q = t.selectAll()
        if (conditions.isNotEmpty()) q.where { conditions.reduce { a, b -> a and b } }
        val total = q.count()
        val items = q.orderBy(t.changedAt to SortOrder.DESC_NULLS_LAST, t.number to SortOrder.DESC)
            .limit(limit).offset(offset)
            .map { it.toStoredProcess() }
        Page(items.withEntryDates(), total)
    }

    override suspend fun get(term: Int, number: String): StoredProcessDetail? = db.dbQuery {
        val t = LegislativeProcessTable
        val stored = t.selectAll().where { (t.term eq term) and (t.number eq number) }.singleOrNull()?.toStoredProcess()
            ?.let { listOf(it).withEntryDates().single() }
            ?: return@dbQuery null
        val rows = StageTable.selectAll()
            .where { (StageTable.term eq term) and (StageTable.number eq number) }
            .orderBy(StageTable.position)
            .groupBy { it[StageTable.parentId] }
        fun tree(parentId: Long?): List<Stage> = rows[parentId].orEmpty().map {
            Stage(
                date = it[StageTable.date],
                type = it[StageTable.type],
                name = it[StageTable.name],
                decision = it[StageTable.decision],
                printNumber = it[StageTable.printNumber],
                voting = it[StageTable.votingYes]?.let { yes -> Voting(yes, it.required(StageTable.votingNo), it.required(StageTable.votingAbstain)) },
                children = tree(it[StageTable.id]),
                votingKey = it[StageTable.votingSitting]?.let { sitting -> VotingKey(sitting, it.required(StageTable.votingNumber)) },
                rapporteur = it[StageTable.rapporteurMpId]?.let { mpId -> Rapporteur(mpId, it.required(StageTable.rapporteurName)) },
            )
        }
        val acts = LegalActTable
        val publication = stored.process.eli?.let { eli -> acts.selectAll().where { acts.eli eq eli }.singleOrNull()?.toLegalAct() }
        val amendments = AmendmentTable.join(acts, JoinType.INNER, AmendmentTable.eli, acts.eli).selectAll()
            .where { (AmendmentTable.term eq term) and (AmendmentTable.number eq number) }
            .orderBy(acts.eli)
            .map { Amendment(it.toLegalAct(), it[AmendmentTable.entryIntoForce]) }
        val cited = CitationTable.join(acts, JoinType.INNER, CitationTable.eli, acts.eli).selectAll()
            .where { (CitationTable.term eq term) and (CitationTable.number eq number) }
            .orderBy(acts.eli)
            .map { it.toLegalAct() }
        val sponsors = SponsorTable.selectAll()
            .where { (SponsorTable.term eq term) and (SponsorTable.number eq number) }
            .orderBy(SponsorTable.position)
            .map { Sponsor(it[SponsorTable.name], it[SponsorTable.mpId], it[SponsorTable.representative]) }
        val g = GovernmentRepresentativeTable
        val representatives = g.selectAll().where { (g.term eq term) and (g.number eq number) }.orderBy(g.position).map { row ->
            val holders = stored.process.keyDates.received?.let { ministers(row[g.office], it) }.orEmpty()
            // kilka osób na jednym urzędzie (ministrowie – członkowie Rady Ministrów): rozstrzyga nazwisko w piśmie
            val holder = holders.singleOrNull() ?: holders.singleOrNull { (name, _) -> name in row[g.mention] }
            GovernmentRepresentative(row[g.office], holder?.first, holder?.second)
        }
        StoredProcessDetail(stored, tree(null), publication, amendments, cited, osr(term, number), sponsors, representatives)
    }

    /** Osoby sprawujące urząd [office] w dniu [day]: imię i nazwisko z ELI postanowienia, które otwiera rolę. */
    private fun ministers(office: String, day: LocalDate): List<Pair<String, String>> {
        val r = PersonRoleTable
        val p = PersonTable
        return r.join(p, JoinType.INNER, r.personId, p.id).select(p.firstLastName, r.sourceId)
            .where {
                (r.kind eq MINISTER_ROLE) and (r.office eq office) and (r.startedOn.isNull() or (r.startedOn lessEq day)) and
                    (r.endedOn.isNull() or (r.endedOn greater day))
            }
            .map { it[p.firstLastName] to it[r.sourceId] }
    }

    override suspend fun eliAddresses(term: Int): Map<String, String> = db.dbQuery {
        val t = LegislativeProcessTable
        t.select(t.number, t.eli).where { (t.term eq term) and t.eli.isNotNull() }.associate { it[t.number] to it.required(t.eli) }
    }

    override suspend fun numbersWithoutEli(term: Int): Set<String> = db.dbQuery {
        val t = LegislativeProcessTable
        t.select(t.number).where { (t.term eq term) and t.eli.isNull() }.map { it[t.number] }.toSet()
    }

    override suspend fun saveCitations(term: Int, number: String, cited: List<LegalActSource>) {
        db.dbQuery {
            cited.forEach { upsertAct(it) }
            CitationTable.deleteWhere { (CitationTable.term eq term) and (CitationTable.number eq number) }
            cited.distinctBy { it.act.eli }.forEach { source ->
                CitationTable.insert {
                    it[CitationTable.term] = term
                    it[CitationTable.number] = number
                    it[eli] = source.act.eli
                }
            }
        }
    }

    override suspend fun saveSponsors(term: Int, number: String, sponsors: List<Sponsor>) {
        db.dbQuery {
            SponsorTable.deleteWhere { (SponsorTable.term eq term) and (SponsorTable.number eq number) }
            SponsorTable.batchInsert(sponsors.withIndex()) { (index, s) ->
                this[SponsorTable.term] = term
                this[SponsorTable.number] = number
                this[SponsorTable.position] = index
                this[SponsorTable.name] = s.name
                this[SponsorTable.mpId] = s.mpId
                this[SponsorTable.representative] = s.representative
            }
        }
    }

    override suspend fun saveAuthorizedOffices(term: Int, number: String, offices: List<AuthorizedOffice>) {
        db.dbQuery {
            val g = GovernmentRepresentativeTable
            g.deleteWhere { (g.term eq term) and (g.number eq number) }
            g.batchInsert(offices.withIndex()) { (index, o) ->
                this[g.term] = term
                this[g.number] = number
                this[g.position] = index
                this[g.office] = o.office
                this[g.mention] = o.mention
            }
        }
    }

    override suspend fun saveOsr(term: Int, number: String, osr: Osr?) {
        db.dbQuery {
            OsrTable.deleteWhere { (OsrTable.term eq term) and (OsrTable.number eq number) }
            if (osr == null) return@dbQuery
            OsrTable.insert {
                it[OsrTable.term] = term
                it[OsrTable.number] = number
                it[years] = osr.years
                it[rawText] = osr.rawText
            }
            OsrRowTable.batchInsert(osr.rows.withIndex()) { (index, row) ->
                this[OsrRowTable.term] = term
                this[OsrRowTable.number] = number
                this[OsrRowTable.position] = index
                this[OsrRowTable.section] = row.section.name
                this[OsrRowTable.label] = row.label
                this[OsrRowTable.amounts] = row.amounts
                this[OsrRowTable.total] = row.total
            }
        }
    }

    override suspend fun saveLaw(term: Int, number: String, law: LegalActSource, amended: List<Pair<LegalActSource, LocalDate?>>) {
        db.dbQuery {
            (listOf(law) + amended.map { it.first }).forEach { upsertAct(it) }
            AmendmentTable.deleteWhere { (AmendmentTable.term eq term) and (AmendmentTable.number eq number) }
            // ogłoszona ustawa ma akty zmieniane z ELI, więc przywołania z tekstu projektu przestają obowiązywać
            CitationTable.deleteWhere { (CitationTable.term eq term) and (CitationTable.number eq number) }
            amended.distinctBy { it.first.act.eli }.forEach { (source, date) ->
                AmendmentTable.insert {
                    it[AmendmentTable.term] = term
                    it[AmendmentTable.number] = number
                    it[eli] = source.act.eli
                    it[entryIntoForce] = date
                }
            }
        }
    }

    private fun upsertAct(source: LegalActSource) {
        val a = source.act
        LegalActTable.upsert {
            it[eli] = a.eli
            it[title] = a.title
            it[publishedIn] = a.publishedIn
            it[status] = a.status
            it[promulgatedOn] = a.promulgatedOn
            it[entryIntoForce] = a.entryIntoForce
            it[executiveActs] = a.executiveActs
            it[tribunalRulings] = a.tribunalRulings
            it[isapId] = a.isapId
            it[rawResponseId] = source.rawResponseId
        }
    }

    private fun ResultRow.toLegalAct(): LegalAct {
        val t = LegalActTable
        return LegalAct(
            this[t.eli], this[t.title], this[t.publishedIn], this[t.status], this[t.promulgatedOn],
            this[t.entryIntoForce], this[t.executiveActs], this[t.tribunalRulings], this[t.isapId],
        )
    }

    private fun List<StoredProcess>.withEntryDates(): List<StoredProcess> {
        val elis = mapNotNull { it.process.eli }
        if (elis.isEmpty()) return this
        val acts = LegalActTable
        val lawDates = acts.select(acts.eli, acts.entryIntoForce).where { acts.eli inList elis }.associate { it[acts.eli] to it[acts.entryIntoForce] }
        val a = AmendmentTable
        val amendmentDates = a.select(a.term, a.number, a.entryIntoForce)
            .where { (a.number inList map { it.process.number }) and a.entryIntoForce.isNotNull() }
            .groupBy({ it[a.term] to it[a.number] }, { it.required(a.entryIntoForce) })
        return map { s ->
            val eli = s.process.eli
            if (eli == null || eli !in lawDates) s
            else s.copy(entryDates = amendmentDates[s.process.term to s.process.number] ?: listOfNotNull(lawDates[eli]))
        }
    }

    private fun osr(term: Int, number: String): Osr? {
        val head = OsrTable.selectAll().where { (OsrTable.term eq term) and (OsrTable.number eq number) }.singleOrNull() ?: return null
        val rows = OsrRowTable.selectAll()
            .where { (OsrRowTable.term eq term) and (OsrRowTable.number eq number) }
            .orderBy(OsrRowTable.position)
            .map { OsrRow(OsrSection.valueOf(it[OsrRowTable.section]), it[OsrRowTable.label], it[OsrRowTable.amounts], it[OsrRowTable.total]) }
        return Osr(head[OsrTable.years], rows, head[OsrTable.rawText])
    }

    private fun ResultRow.toStoredProcess(): StoredProcess {
        val t = LegislativeProcessTable
        return StoredProcess(
            LegislativeProcess(
                term = this[t.term],
                number = this[t.number],
                title = this[t.title],
                proposer = Proposer.valueOf(this[t.proposer]),
                keyDates = KeyDates(this[t.receivedOn], this[t.passedOn], this[t.signedOn]),
                changedAt = this[t.changedAt]?.toInstant(),
                status = this[t.status]?.let { ProjectStatus.valueOf(it) },
                eli = this[t.eli],
            ),
            this[t.fetchedAt].toInstant(),
        )
    }
}
