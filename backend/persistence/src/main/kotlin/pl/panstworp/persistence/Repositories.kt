package pl.panstworp.persistence

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import pl.panstworp.domain.KeyDates
import pl.panstworp.domain.LegislativeProcess
import pl.panstworp.domain.Proposer
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

private fun Instant.odt(): OffsetDateTime = atOffset(ZoneOffset.UTC)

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
        val maxId = t.id.max()
        val ids = t.select(t.resource, maxId)
            .where { (t.sourceName eq source) and (t.resource like LikePattern(escapeLike(resourcePrefix) + "%", '\\')) and (t.status eq 200) and t.bodyJson.isNotNull() }
            .groupBy(t.resource)
            .mapNotNull { it[maxId] }
        if (ids.isEmpty()) return@transaction emptyList()
        t.selectAll().where { t.id inList ids }.orderBy(t.id).map {
            StoredJson(it[t.id], it[t.resource], it[t.fetchedAt].toInstant(), it[t.bodyJson]!!)
        }
    }
}

data class StoredProcess(val process: LegislativeProcess, val fetchedAt: Instant)

data class Page<T>(val items: List<T>, val total: Long)

class Processes(private val db: Database) {
    fun upsert(p: LegislativeProcess, rawResponseId: Long, fetchedAt: Instant) {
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
                it[LegislativeProcessTable.fetchedAt] = fetchedAt.odt()
                it[LegislativeProcessTable.rawResponseId] = rawResponseId
            }
        }
    }

    /** Lista od ostatnio zmienionych; [query] szuka w tytule bez względu na wielkość liter. */
    fun search(query: String?, offset: Long, limit: Int): Page<StoredProcess> = transaction(db) {
        val t = LegislativeProcessTable
        val q = t.selectAll()
        if (!query.isNullOrBlank()) q.where { t.title.lowerCase() like LikePattern("%" + escapeLike(query.trim().lowercase()) + "%", '\\') }
        val total = q.count()
        val items = q.orderBy(t.changedAt to SortOrder.DESC_NULLS_LAST, t.number to SortOrder.DESC)
            .limit(limit).offset(offset)
            .map {
                StoredProcess(
                    LegislativeProcess(
                        term = it[t.term],
                        number = it[t.number],
                        title = it[t.title],
                        proposer = Proposer.valueOf(it[t.proposer]),
                        keyDates = KeyDates(it[t.receivedOn], it[t.passedOn], it[t.signedOn]),
                        changedAt = it[t.changedAt]?.toInstant(),
                    ),
                    it[t.fetchedAt].toInstant(),
                )
            }
        Page(items, total)
    }
}

private fun escapeLike(s: String) = s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
