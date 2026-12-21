package pl.panstworp.persistence.repositories

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import pl.panstworp.persistence.database.dbQuery
import pl.panstworp.persistence.tables.*
import java.time.Instant

class ExposedRawResponseRepository(private val db: Database) : RawResponseRepository {
    override suspend fun save(runId: Long?, r: RawResponse): Long = db.dbQuery {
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

    override suspend fun latestJson(source: String, resourcePrefix: String): List<StoredJson> = db.dbQuery {
        val t = RawResponseTable
        latest(source, resourcePrefix, t.bodyJson.isNotNull()).map {
            StoredJson(it[t.id], it[t.resource], it[t.fetchedAt].toInstant(), it.required(t.bodyJson))
        }
    }

    override suspend fun latestFiles(source: String, resourcePrefix: String): List<StoredFile> = db.dbQuery {
        val t = RawResponseTable
        latest(source, resourcePrefix, t.bodyBytes.isNotNull()).map { StoredFile(it[t.id], it[t.resource], it.required(t.bodyBytes)) }
    }

    override suspend fun latestJsonIds(source: String, resourcePrefix: String): Map<String, Long> = db.dbQuery {
        latestIds(source, resourcePrefix, RawResponseTable.bodyJson.isNotNull())
    }

    private fun latestIds(source: String, resourcePrefix: String, hasBody: Op<Boolean>): Map<String, Long> {
        val t = RawResponseTable
        val maxId = t.id.max()
        return t.select(t.resource, maxId)
            .where { (t.sourceName eq source) and (t.resource like prefixPattern(resourcePrefix)) and (t.status eq 200) and hasBody }
            .groupBy(t.resource)
            .associate { it[t.resource] to it.required(maxId) }
    }

    private fun latest(source: String, resourcePrefix: String, hasBody: Op<Boolean>): List<ResultRow> {
        val t = RawResponseTable
        val ids = latestIds(source, resourcePrefix, hasBody).values
        if (ids.isEmpty()) return emptyList()
        return t.selectAll().where { t.id inList ids }.orderBy(t.id).toList()
    }

    override suspend fun lastFetched(): Map<String, Instant> = db.dbQuery {
        val t = RawResponseTable
        val last = t.fetchedAt.max()
        // shortcut: pełny przegląd raw_response, wystarcza przy tysiącach wierszy; przy wolnym zapytaniu indeks (source, fetched_at)
        t.select(t.sourceName, last).where { t.status eq 200 }.groupBy(t.sourceName)
            .associate { it[t.sourceName] to it.required(last).toInstant() }
    }

    override suspend fun latestBytes(source: String, resource: String): StoredBytes? = db.dbQuery {
        val t = RawResponseTable
        t.selectAll()
            .where { (t.sourceName eq source) and (t.resource eq resource) and (t.status eq 200) and t.bodyBytes.isNotNull() }
            .orderBy(t.id, SortOrder.DESC).limit(1)
            .map { StoredBytes(it[t.id], it[t.fetchedAt].toInstant(), it.required(t.bodyBytes)) }
            .singleOrNull()
    }
}
