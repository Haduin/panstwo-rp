package pl.panstworp.api

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import pl.panstworp.importbudget.TrezorImport
import pl.panstworp.importeli.EliImport
import pl.panstworp.importsejm.SejmImport
import pl.panstworp.persistence.ImportRuns
import java.util.concurrent.atomic.AtomicBoolean

/** Źródło importu; [ALL] to Sejm, ELI i budżet po kolei w jednym przebiegu. */
enum class ImportSource { SEJM, ELI, BUDGET, ALL;
    val key get() = name.lowercase()
}

/**
 * Uruchamia import w tle aplikacji; jednocześnie działa co najwyżej jeden import (Sejm i ELI zapisują te same procesy).
 * Sejm: procesy ze zmienionym `changeDate`, PDF-y z OSR i teksty projektów; ELI: akty, których jeszcze nie ma;
 * budżet: kolejne nieopublikowane miesiące Trezora. `rederive` przelicza dane domenowe z surowych kopii bez zapytań do źródeł.
 */
class ImportService(
    private val runs: ImportRuns,
    private val sejm: SejmImport,
    private val eli: EliImport,
    private val trezor: TrezorImport,
    private val scope: CoroutineScope,
) {
    private val running = AtomicBoolean(false)

    /** Zwraca id przebiegu albo null, gdy inny import już trwa. [mode]: `manual`, `nightly` albo `rederive`. */
    fun start(source: ImportSource, term: Int, year: Int, mode: String = "manual"): Long? {
        if (!running.compareAndSet(false, true)) return null
        val runId = try {
            runs.start(source.key, mode)
        } catch (e: Exception) {
            running.set(false)
            throw e
        }
        scope.launch(Dispatchers.IO) {
            var count: Int? = null
            try {
                count = if (source == ImportSource.ALL) {
                    // błąd jednego źródła nie zatrzymuje pozostałych
                    listOf(ImportSource.SEJM, ImportSource.ELI, ImportSource.BUDGET).sumOf { step ->
                        try {
                            run(step, runId, term, year, mode == "rederive")
                        } catch (e: Exception) {
                            runCatching { runs.addError(runId, "import ${step.key}", e.message ?: e.toString()) }
                            0
                        }
                    }
                } else {
                    run(source, runId, term, year, mode == "rederive")
                }
            } catch (e: Exception) {
                runCatching { runs.addError(runId, "import", e.message ?: e.toString()) }
            } finally {
                runCatching { runs.finish(runId, count) }
                running.set(false)
            }
        }
        return runId
    }

    private suspend fun run(source: ImportSource, runId: Long, term: Int, year: Int, rederive: Boolean): Int = when (source) {
        ImportSource.SEJM -> {
            if (!rederive) sejm.fetch(runId, term, year)
            sejm.derive(runId, term, year).also { if (!rederive) sejm.fetchBillTexts(runId, term) }
        }
        ImportSource.ELI -> {
            if (!rederive) eli.fetch(runId, term)
            eli.derive(runId, term)
        }
        ImportSource.BUDGET -> if (rederive) trezor.derive(runId, year) else trezor.derive(runId, year, trezor.fetch(runId, year))
        ImportSource.ALL -> error("ALL to nie pojedyncze źródło")
    }
}
