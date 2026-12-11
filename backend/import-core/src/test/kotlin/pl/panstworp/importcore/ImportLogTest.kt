package pl.panstworp.importcore

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import pl.panstworp.persistence.repositories.ImportRunRecord
import pl.panstworp.persistence.repositories.ImportRunRepository
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ImportLogTest {
    /** Zapamiętuje błędy rekordów; pozostałe operacje przebiegu nie są tu potrzebne. */
    private class RecordedErrors : ImportRunRepository {
        val errors = mutableListOf<Pair<String, String>>()
        override suspend fun addError(runId: Long, key: String, message: String) { errors += key to message }
        override suspend fun start(source: String, mode: String, at: Instant): Long = error("nieużywane")
        override suspend fun finish(runId: Long, recordCount: Int?, at: Instant) = error("nieużywane")
        override suspend fun latest(limit: Int): List<ImportRunRecord> = error("nieużywane")
        override suspend fun get(id: Long): ImportRunRecord? = error("nieużywane")
    }

    private val runs = RecordedErrors()
    private val log = LoggerFactory.getLogger(ImportLogTest::class.java)

    @Test
    fun `a failed record is stored in the run and skipped`() = runBlocking {
        val result = runs.recordOrNull(log, 1, "druk 1", prefix = "ELI: ") { error("brak tytułu") }
        assertNull(result)
        assertEquals(listOf("druk 1" to "ELI: brak tytułu"), runs.errors)
    }

    @Test
    fun `cancellation is rethrown instead of being recorded as a record error`() = runBlocking {
        assertFailsWith<CancellationException> { runs.recordOrNull(log, 1, "druk 1") { throw CancellationException("zamknięcie") } }
        assertEquals(emptyList(), runs.errors)
    }

    @Test
    fun `source block is rethrown instead of being recorded as a record error`() = runBlocking {
        assertFailsWith<SourceBlockedException> { runs.recordOrNull(log, 1, "druk 1") { throw SourceBlockedException("api.sejm.gov.pl: 403") } }
        assertEquals(emptyList(), runs.errors)
    }
}
