package pl.panstworp.persistence.repositories

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import pl.panstworp.persistence.database.dbQuery
import pl.panstworp.persistence.tables.*
import java.time.Instant

class ExposedImportRunRepository(private val db: Database) : ImportRunRepository {
    override suspend fun start(source: String, mode: String, at: Instant): Long = db.dbQuery {
        ImportRunTable.insert {
            it[ImportRunTable.sourceName] = source
            it[ImportRunTable.mode] = mode
            it[startedAt] = at.odt()
        } get ImportRunTable.id
    }

    override suspend fun addError(runId: Long, key: String, message: String) {
        db.dbQuery {
            ImportErrorTable.insert {
                it[ImportErrorTable.runId] = runId
                it[ImportErrorTable.key] = key
                it[ImportErrorTable.message] = message
            }
        }
    }

    override suspend fun finish(runId: Long, recordCount: Int?, at: Instant) {
        db.dbQuery {
            ImportRunTable.update({ ImportRunTable.id eq runId }) {
                it[finishedAt] = at.odt()
                it[ImportRunTable.recordCount] = recordCount
            }
        }
    }

    override suspend fun latest(limit: Int): List<ImportRunRecord> = db.dbQuery {
        records(ImportRunTable.selectAll().orderBy(ImportRunTable.id, SortOrder.DESC).limit(limit).toList())
    }

    override suspend fun get(id: Long): ImportRunRecord? = db.dbQuery {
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
