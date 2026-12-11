package pl.panstworp.importcore

import kotlinx.coroutines.CancellationException
import org.jetbrains.exposed.v1.jdbc.Database
import org.slf4j.LoggerFactory
import pl.panstworp.persistence.ImportRuns
import kotlin.test.Test
import kotlin.test.assertFailsWith

class ImportLogTest {
    // Połączenie nigdy nie powstaje: anulowanie ma wyjść z addError przed zapisem błędu do bazy.
    private val runs = ImportRuns(Database.connect({ error("test bez bazy") }))
    private val log = LoggerFactory.getLogger(ImportLogTest::class.java)

    @Test
    fun `cancellation is rethrown instead of being recorded as a record error`() {
        assertFailsWith<CancellationException> { runs.addError(log, 1, "druk 1", CancellationException("zamknięcie")) }
    }

    @Test
    fun `source block is rethrown instead of being recorded as a record error`() {
        assertFailsWith<SourceBlockedException> { runs.addError(log, 1, "druk 1", SourceBlockedException("api.sejm.gov.pl: 403")) }
    }
}
