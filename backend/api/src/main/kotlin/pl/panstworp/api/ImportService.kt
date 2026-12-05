package pl.panstworp.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import pl.panstworp.importeli.EliImport
import pl.panstworp.importsejm.SEJM
import pl.panstworp.importsejm.SejmImport
import pl.panstworp.persistence.ImportRuns
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Uruchamia import w tle aplikacji; jednocześnie działa co najwyżej jeden import danego źródła.
 * Import Sejmu kończy się pobraniem tekstów projektów bez adresu ELI i importem ELI (ustawy, akty zmieniane i przywołane)
 * w tym samym przebiegu.
 */
class ImportService(private val runs: ImportRuns, private val sejm: SejmImport, private val eli: EliImport, private val scope: CoroutineScope) {
    private val sejmRunning = AtomicBoolean(false)

    /** Zwraca id przebiegu albo null, gdy import Sejmu już trwa. */
    fun startSejm(term: Int, year: Int, mode: String = "manual"): Long? {
        if (!sejmRunning.compareAndSet(false, true)) return null
        val runId = try {
            runs.start(SEJM, mode)
        } catch (e: Exception) {
            sejmRunning.set(false)
            throw e
        }
        scope.launch(Dispatchers.IO) {
            var count: Int? = null
            try {
                sejm.fetch(runId, term, year)
                count = sejm.derive(runId, term, year)
                sejm.fetchBillTexts(runId, term)
                eli.fetch(runId, term)
                eli.derive(runId, term)
            } catch (e: Exception) {
                runCatching { runs.addError(runId, "import", e.message ?: e.toString()) }
            } finally {
                runCatching { runs.finish(runId, count) }
                sejmRunning.set(false)
            }
        }
        return runId
    }
}
