package pl.panstworp.persistence.repositories

import java.time.Instant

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
interface ImportRunRepository {
    suspend fun start(source: String, mode: String, at: Instant = Instant.now()): Long
    suspend fun addError(runId: Long, key: String, message: String)
    suspend fun finish(runId: Long, recordCount: Int?, at: Instant = Instant.now())
    suspend fun latest(limit: Int = 50): List<ImportRunRecord>
    suspend fun get(id: Long): ImportRunRecord?
}
