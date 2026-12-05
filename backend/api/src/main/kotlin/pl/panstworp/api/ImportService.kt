package pl.panstworp.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import pl.panstworp.importeli.EliImport
import pl.panstworp.importbudget.TREZOR
import pl.panstworp.importbudget.TrezorImport
import pl.panstworp.importsejm.SEJM
import pl.panstworp.importsejm.SejmImport
import pl.panstworp.persistence.ImportRuns
import java.util.concurrent.ConcurrentHashMap

/**
 * Uruchamia import w tle aplikacji; jednocześnie działa co najwyżej jeden import danego źródła.
 * Import Sejmu kończy się pobraniem tekstów projektów bez adresu ELI i importem ELI (ustawy, akty zmieniane i przywołane)
 * w tym samym przebiegu.
 */
class ImportService(
    private val runs: ImportRuns,
    private val sejm: SejmImport,
    private val eli: EliImport,
    private val trezor: TrezorImport,
    private val scope: CoroutineScope,
) {
    private val running = ConcurrentHashMap.newKeySet<String>()

    /** Zwraca id przebiegu albo null, gdy import Sejmu już trwa. */
    fun startSejm(term: Int, year: Int, mode: String = "manual"): Long? = start(SEJM, mode) { runId ->
        sejm.fetch(runId, term, year)
        val count = sejm.derive(runId, term, year)
        sejm.fetchBillTexts(runId, term)
        eli.fetch(runId, term)
        eli.derive(runId, term)
        count
    }

    /** Zwraca id przebiegu albo null, gdy import Trezora już trwa. */
    fun startTrezor(year: Int, mode: String = "manual"): Long? = start(TREZOR, mode) { runId ->
        trezor.derive(runId, year, trezor.fetch(runId, year))
    }

    private fun start(source: String, mode: String, work: suspend (Long) -> Int): Long? {
        if (!running.add(source)) return null
        val runId = try {
            runs.start(source, mode)
        } catch (e: Exception) {
            running.remove(source)
            throw e
        }
        scope.launch(Dispatchers.IO) {
            var count: Int? = null
            try {
                count = work(runId)
            } catch (e: Exception) {
                runCatching { runs.addError(runId, "import", e.message ?: e.toString()) }
            } finally {
                runCatching { runs.finish(runId, count) }
                running.remove(source)
            }
        }
        return runId
    }
}
