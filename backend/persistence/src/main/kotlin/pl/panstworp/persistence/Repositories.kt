package pl.panstworp.persistence

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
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

internal fun Instant.odt(): OffsetDateTime = atOffset(ZoneOffset.UTC)

data class ImportErrorRecord(val key: String, val message: String)

data class ImportRunRecord(
    val id: Long,
    val source: String,
    val mode: String,
    val startedAt: Instant,
    val finishedAt: Instant?,
    val recordCount: Int?,
    val errors: List<ImportErrorRecord>,
)

/** Przebiegi importu: start, błędy pojedynczych rekordów, koniec z liczbą rekordów. */
class ImportRuns(private val db: Database) {
    fun start(source: String, mode: String, at: Instant = Instant.now()): Long = transaction(db) {
        ImportRunTable.insert {
            it[ImportRunTable.sourceName] = source
            it[ImportRunTable.mode] = mode
            it[startedAt] = at.odt()
        } get ImportRunTable.id
    }

    fun addError(runId: Long, key: String, message: String) {
        transaction(db) {
            ImportErrorTable.insert {
                it[ImportErrorTable.runId] = runId
                it[ImportErrorTable.key] = key
                it[ImportErrorTable.message] = message
            }
        }
    }

    fun finish(runId: Long, recordCount: Int?, at: Instant = Instant.now()) {
        transaction(db) {
            ImportRunTable.update({ ImportRunTable.id eq runId }) {
                it[finishedAt] = at.odt()
                it[ImportRunTable.recordCount] = recordCount
            }
        }
    }

    fun latest(limit: Int = 50): List<ImportRunRecord> = transaction(db) {
        records(ImportRunTable.selectAll().orderBy(ImportRunTable.id, SortOrder.DESC).limit(limit).toList())
    }

    fun get(id: Long): ImportRunRecord? = transaction(db) {
        records(ImportRunTable.selectAll().where { ImportRunTable.id eq id }.toList()).firstOrNull()
    }

    private fun records(runs: List<ResultRow>): List<ImportRunRecord> {
        val errors = ImportErrorTable.selectAll()
            .where { ImportErrorTable.runId inList runs.map { it[ImportRunTable.id] } }
            .orderBy(ImportErrorTable.id)
            .groupBy({ it[ImportErrorTable.runId] }, { ImportErrorRecord(it[ImportErrorTable.key], it[ImportErrorTable.message]) })
        return runs.map {
            ImportRunRecord(
                id = it[ImportRunTable.id],
                source = it[ImportRunTable.sourceName],
                mode = it[ImportRunTable.mode],
                startedAt = it[ImportRunTable.startedAt].toInstant(),
                finishedAt = it[ImportRunTable.finishedAt]?.toInstant(),
                recordCount = it[ImportRunTable.recordCount],
                errors = errors[it[ImportRunTable.id]].orEmpty(),
            )
        }
    }
}

/** Surowa odpowiedź źródła: JSON trafia do `body_json`, pliki do `body_bytes` (ADR-0001). */
class RawResponse(
    val source: String,
    val resource: String,
    val url: String,
    val fetchedAt: Instant,
    val status: Int,
    val contentType: String?,
    val bodyJson: String?,
    val bodyBytes: ByteArray?,
)

data class StoredJson(val id: Long, val resource: String, val fetchedAt: Instant, val body: String)

/** Surowa odpowiedź zapisana jako bajty (DOCX, PDF). */
class StoredFile(val id: Long, val resource: String, val body: ByteArray)
class StoredBytes(val id: Long, val fetchedAt: Instant, val body: ByteArray)

class RawResponses(private val db: Database) {
    fun save(runId: Long?, r: RawResponse): Long = transaction(db) {
        RawResponseTable.insert {
            it[RawResponseTable.runId] = runId
            it[sourceName] = r.source
            it[resource] = r.resource
            it[url] = r.url
            it[fetchedAt] = r.fetchedAt.odt()
            it[status] = r.status
            it[contentType] = r.contentType
            it[bodyJson] = r.bodyJson
            it[bodyBytes] = r.bodyBytes
        } get RawResponseTable.id
    }

    /** Najnowsza udana odpowiedź JSON dla każdego zasobu zaczynającego się od [resourcePrefix]. */
    fun latestJson(source: String, resourcePrefix: String): List<StoredJson> = transaction(db) {
        val t = RawResponseTable
        latest(source, resourcePrefix, t.bodyJson.isNotNull()).map {
            StoredJson(it[t.id], it[t.resource], it[t.fetchedAt].toInstant(), it[t.bodyJson]!!)
        }
    }

    /** Najnowsza udana odpowiedź z bajtami (plik) dla każdego zasobu zaczynającego się od [resourcePrefix]. */
    fun latestFiles(source: String, resourcePrefix: String): List<StoredFile> = transaction(db) {
        val t = RawResponseTable
        latest(source, resourcePrefix, t.bodyBytes.isNotNull()).map { StoredFile(it[t.id], it[t.resource], it[t.bodyBytes]!!) }
    }

    /** Id najnowszej udanej odpowiedzi JSON każdego zasobu z prefiksem, bez treści: do sprawdzenia, czego brakuje albo co się zmieniło. */
    fun latestJsonIds(source: String, resourcePrefix: String): Map<String, Long> = transaction(db) {
        latestIds(source, resourcePrefix, RawResponseTable.bodyJson.isNotNull())
    }

    private fun latestIds(source: String, resourcePrefix: String, hasBody: Op<Boolean>): Map<String, Long> {
        val t = RawResponseTable
        val maxId = t.id.max()
        return t.select(t.resource, maxId)
            .where { (t.sourceName eq source) and (t.resource like LikePattern(escapeLike(resourcePrefix) + "%", '\\')) and (t.status eq 200) and hasBody }
            .groupBy(t.resource)
            .associate { it[t.resource] to it[maxId]!! }
    }

    private fun latest(source: String, resourcePrefix: String, hasBody: Op<Boolean>): List<ResultRow> {
        val t = RawResponseTable
        val ids = latestIds(source, resourcePrefix, hasBody).values
        if (ids.isEmpty()) return emptyList()
        return t.selectAll().where { t.id inList ids }.orderBy(t.id).toList()
    }

    /** Czas ostatniej udanej odpowiedzi każdego źródła (sejm, eli, trezor): kiedy ostatnio pobraliśmy z niego dane. */
    fun lastFetched(): Map<String, Instant> = transaction(db) {
        val t = RawResponseTable
        val last = t.fetchedAt.max()
        // shortcut: pełny przegląd raw_response, wystarcza przy tysiącach wierszy; przy wolnym zapytaniu indeks (source, fetched_at)
        t.select(t.sourceName, last).where { t.status eq 200 }.groupBy(t.sourceName)
            .associate { it[t.sourceName] to it[last]!!.toInstant() }
    }

    /** Najnowsza udana odpowiedź z plikiem (PDF, DOCX) dla zasobu [resource]. */
    fun latestBytes(source: String, resource: String): StoredBytes? = transaction(db) {
        val t = RawResponseTable
        t.selectAll()
            .where { (t.sourceName eq source) and (t.resource eq resource) and (t.status eq 200) and t.bodyBytes.isNotNull() }
            .orderBy(t.id, SortOrder.DESC).limit(1)
            .map { StoredBytes(it[t.id], it[t.fetchedAt].toInstant(), it[t.bodyBytes]!!) }
            .singleOrNull()
    }
}

/** [entryDates]: dni wejścia w życie ustawy (zmian, a gdy ELI ich nie podaje, samej ustawy); puste, dopóki ustawy nie ma w ELI. */
data class StoredProcess(val process: LegislativeProcess, val fetchedAt: Instant, val entryDates: List<LocalDate> = emptyList())

data class Page<T>(val items: List<T>, val total: Long)

/**
 * [publication]: ustawa w ELI (gdy proces ma adres ELI i import ELI ją pobrał), [amendments]: akty zmieniane,
 * [citedActs]: akty przywołane w tekście projektu bez adresu ELI (niepotwierdzone),
 * [osr]: null, gdy nie ma OSR z pkt 6 (projekt nierządowy, PDF bez OSR albo niepobrany),
 * [sponsors]: podpisani pod projektem poselskim (puste dla innych projektów i dla druku bez warstwy tekstowej),
 * [representatives]: urzędy upoważnione do przedstawiania stanowiska Rządu (projekt rządowy) z osobami w dniu wpłynięcia.
 */
data class StoredProcessDetail(
    val stored: StoredProcess,
    val stages: List<Stage>,
    val publication: LegalAct? = null,
    val amendments: List<Amendment> = emptyList(),
    val citedActs: List<LegalAct> = emptyList(),
    val osr: Osr? = null,
    val sponsors: List<Sponsor> = emptyList(),
    val representatives: List<GovernmentRepresentative> = emptyList(),
)

/** Akt prawny razem z surową odpowiedzią ELI, z której go wyprowadzono. */
data class LegalActSource(val act: LegalAct, val rawResponseId: Long)

class Processes(private val db: Database) {
    /** Zapisuje proces razem z drzewem etapów; poprzednie etapy procesu są zastępowane. */
    fun upsert(p: LegislativeProcess, stages: List<Stage>, rawResponseId: Long, fetchedAt: Instant) {
        transaction(db) {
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

    /**
     * Lista od ostatnio zmienionych; [query] szuka w tytule bez względu na wielkość liter.
     * [law] = true: tylko ustawy (bez statusu), false: tylko projekty ustaw; [status] zawęża projekty.
     */
    fun search(query: String?, law: Boolean?, status: ProjectStatus?, offset: Long, limit: Int): Page<StoredProcess> = transaction(db) {
        val t = LegislativeProcessTable
        val conditions = listOfNotNull(
            query?.takeIf { it.isNotBlank() }?.let { t.title.lowerCase() like LikePattern("%" + escapeLike(it.trim().lowercase()) + "%", '\\') },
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

    fun get(term: Int, number: String): StoredProcessDetail? = transaction(db) {
        val t = LegislativeProcessTable
        val stored = t.selectAll().where { (t.term eq term) and (t.number eq number) }.singleOrNull()?.toStoredProcess()
            ?.let { listOf(it).withEntryDates().single() }
            ?: return@transaction null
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
                voting = it[StageTable.votingYes]?.let { yes -> Voting(yes, it[StageTable.votingNo]!!, it[StageTable.votingAbstain]!!) },
                children = tree(it[StageTable.id]),
                votingKey = it[StageTable.votingSitting]?.let { sitting -> VotingKey(sitting, it[StageTable.votingNumber]!!) },
                rapporteur = it[StageTable.rapporteurMpId]?.let { mpId -> Rapporteur(mpId, it[StageTable.rapporteurName]!!) },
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
                (r.kind eq MINISTER) and (r.office eq office) and (r.startedOn.isNull() or (r.startedOn lessEq day)) and
                    (r.endedOn.isNull() or (r.endedOn greater day))
            }
            .map { it[p.firstLastName] to it[r.sourceId] }
    }

    /** Adresy ELI procesów kadencji, które je mają: numer druku → adres. */
    fun eliAddresses(term: Int): Map<String, String> = transaction(db) {
        val t = LegislativeProcessTable
        t.select(t.number, t.eli).where { (t.term eq term) and t.eli.isNotNull() }.associate { it[t.number] to it[t.eli]!! }
    }

    /** Numery druków procesów kadencji bez adresu ELI (projekty ustaw i ustawy jeszcze nieogłoszone). */
    fun numbersWithoutEli(term: Int): Set<String> = transaction(db) {
        val t = LegislativeProcessTable
        t.select(t.number).where { (t.term eq term) and t.eli.isNull() }.map { it[t.number] }.toSet()
    }

    /** Zapisuje akty przywołane w tekście projektu; poprzednie akty przywołane procesu są zastępowane. */
    fun saveCitations(term: Int, number: String, cited: List<LegalActSource>) {
        transaction(db) {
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

    /** Zastępuje podpisanych pod projektem poselskim. Proces musi już być zapisany. */
    fun saveSponsors(term: Int, number: String, sponsors: List<Sponsor>) {
        transaction(db) {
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

    /** Zastępuje urzędy upoważnione przy projekcie rządowym. Proces musi już być zapisany. */
    fun saveAuthorizedOffices(term: Int, number: String, offices: List<AuthorizedOffice>) {
        transaction(db) {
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

    /** Zastępuje OSR procesu; null usuwa poprzedni. Proces musi już być zapisany. */
    fun saveOsr(term: Int, number: String, osr: Osr?) {
        transaction(db) {
            OsrTable.deleteWhere { (OsrTable.term eq term) and (OsrTable.number eq number) }
            if (osr == null) return@transaction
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

    /** Zapisuje ustawę i akty zmieniane (każdy akt raz, wspólny dla procesów); poprzednie akty zmieniane procesu są zastępowane. */
    fun saveLaw(term: Int, number: String, law: LegalActSource, amended: List<Pair<LegalActSource, LocalDate?>>) {
        transaction(db) {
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
            .groupBy({ it[a.term] to it[a.number] }, { it[a.entryIntoForce]!! })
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

internal fun escapeLike(s: String) = s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
