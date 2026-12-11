package pl.panstworp.api

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.slf4j.MDCContext
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory
import pl.panstworp.importbudget.TrezorImport
import pl.panstworp.importeli.EliImport
import pl.panstworp.importeli.GovernmentImport
import pl.panstworp.importsejm.MpImport
import pl.panstworp.importsejm.SejmImport
import pl.panstworp.persistence.ImportRuns
import java.time.Clock
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean

/** Źródło importu; [MPS]: posłowie, kluby, komisje i głosowania; [GOVERNMENT]: skład Rady Ministrów; [ALL] to wszystkie po kolei w jednym przebiegu. */
enum class ImportSource { SEJM, MPS, ELI, GOVERNMENT, BUDGET, ALL;
    val key get() = name.lowercase()
}

/**
 * Uruchamia import w tle aplikacji; jednocześnie działa co najwyżej jeden import (Sejm i ELI zapisują te same procesy).
 * Sejm: procesy ze zmienionym `changeDate`, PDF-y druków i teksty projektów; posłowie: posłowie, kluby, komisje i nowe głosowania; ELI: akty, których jeszcze nie ma;
 * rząd: nowe postanowienia Prezydenta o składzie Rady Ministrów (M.P.);
 * budżet: kolejne nieopublikowane miesiące Trezora (za zamknięty rok tylko grudzień). `rederive` przelicza dane domenowe z surowych kopii bez zapytań do źródeł.
 */
class ImportService(
    private val runs: ImportRuns,
    private val sejm: SejmImport,
    private val mps: MpImport,
    private val eli: EliImport,
    private val government: GovernmentImport,
    private val trezor: TrezorImport,
    private val scope: CoroutineScope,
    private val clock: Clock,
) {
    private val running = AtomicBoolean(false)

    /** Zwraca id przebiegu albo null, gdy inny import już trwa. [mode]: `manual`, `nightly` albo `rederive`. */
    fun start(source: ImportSource, term: Int, year: Int, mode: String = "manual"): Long? {
        if (!running.compareAndSet(false, true)) {
            log.info("Import {} ({}) pominięty: trwa inny import", source.key, mode)
            return null
        }
        val runId = try {
            runs.start(source.key, mode)
        } catch (e: Exception) {
            running.set(false)
            throw e
        }
        // MDC przechodzi z korutyną między wątkami; każda linia przebiegu ma runId, source i mode
        val mdc = mapOf("runId" to runId.toString(), "source" to source.key, "mode" to mode)
        scope.launch(Dispatchers.IO + MDCContext(mdc)) {
            val started = System.nanoTime()
            log.info("Import start: kadencja {}, rok {}", term, year)
            var count: Int? = null
            try {
                count = if (source == ImportSource.ALL) {
                    // błąd jednego źródła nie zatrzymuje pozostałych
                    // posłowie przed procesami: wnioskodawców projektów poselskich dopasowujemy do posłów kadencji
                    listOf(ImportSource.MPS, ImportSource.SEJM, ImportSource.ELI, ImportSource.GOVERNMENT, ImportSource.BUDGET).sumOf { step ->
                        withContext(MDCContext(mdc + ("source" to step.key))) {
                            try {
                                run(step, runId, term, year, mode == "rederive")
                            } catch (e: CancellationException) {
                                throw e // zamknięcie aplikacji kończy cały przebieg, a nie tylko ten krok
                            } catch (e: Exception) {
                                log.error("Import {} przerwany", step.key, e)
                                runCatching { runs.addError(runId, "import ${step.key}", e.message ?: e.toString()) }
                                0
                            }
                        }
                    }
                } else {
                    run(source, runId, term, year, mode == "rederive")
                }
            } catch (e: CancellationException) {
                log.warn("Import anulowany (zamknięcie aplikacji)")
                runCatching { runs.addError(runId, "import", "Import anulowany przy zamknięciu aplikacji.") }
                throw e
            } catch (e: Exception) {
                log.error("Import przerwany", e)
                runCatching { runs.addError(runId, "import", e.message ?: e.toString()) }
            } finally {
                runCatching { runs.finish(runId, count) }.onFailure { log.error("Nie zapisano końca przebiegu", it) }
                running.set(false)
                log.info("Import koniec po {}: rekordów {}", elapsed(started), count ?: "brak")
            }
        }
        return runId
    }

    private suspend fun run(source: ImportSource, runId: Long, term: Int, year: Int, rederive: Boolean): Int = when (source) {
        ImportSource.SEJM -> {
            if (!rederive) stage("pobieranie") { sejm.fetch(runId, term, year) }
            stage("wyprowadzanie") { sejm.derive(runId, term, year) }
                .also { if (!rederive) stage("teksty projektów") { sejm.fetchBillTexts(runId, term) } }
        }
        ImportSource.MPS -> {
            if (!rederive) stage("pobieranie") { mps.fetch(runId, term) }
            stage("wyprowadzanie") { mps.derive(runId, term, full = rederive) }
        }
        ImportSource.ELI -> {
            if (!rederive) stage("pobieranie") { eli.fetch(runId, term) }
            stage("wyprowadzanie") { eli.derive(runId, term) }
        }
        ImportSource.GOVERNMENT -> {
            if (!rederive) stage("pobieranie") { government.fetch(runId) }
            stage("wyprowadzanie") { government.derive(runId) }
        }
        ImportSource.BUDGET -> {
            // Zamknięty rok: tylko grudzień, bo wykonanie jest narastające; 11 pozostałych miesięcy to ok. 3000 zbędnych zapytań.
            val months = if (year < LocalDate.now(clock).year) 12..12 else 1..12
            val periods = if (rederive) null else stage("pobieranie") { trezor.fetch(runId, year, months) }
            stage("wyprowadzanie") { if (periods == null) trezor.derive(runId, year) else trezor.derive(runId, year, periods) }
        }
        ImportSource.ALL -> error("ALL to nie pojedyncze źródło")
    }

    /** Etap z logiem startu i końca; wynik liczbowy to liczba rekordów etapu. */
    private suspend fun <T> stage(name: String, block: suspend () -> T): T {
        val started = System.nanoTime()
        log.info("Etap {}: start", name)
        return block().also { log.info("Etap {}: koniec po {}{}", name, elapsed(started), if (it is Int) ", rekordów $it" else "") }
    }

    private fun elapsed(startedNanos: Long): String = "%.1f s".format((System.nanoTime() - startedNanos) / 1e9)

    private companion object {
        val log = LoggerFactory.getLogger(ImportService::class.java)
    }
}
