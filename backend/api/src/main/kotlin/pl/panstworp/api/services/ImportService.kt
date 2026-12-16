package pl.panstworp.api.services

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.slf4j.MDCContext
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory
import pl.panstworp.api.models.ImportRun
import pl.panstworp.api.models.toDto
import pl.panstworp.importbudget.ConsumerPriceImport
import pl.panstworp.importbudget.PublicFinanceSeriesImport
import pl.panstworp.importbudget.TrezorImport
import pl.panstworp.importeli.EliImport
import pl.panstworp.importeli.GovernmentImport
import pl.panstworp.importsejm.MpImport
import pl.panstworp.importsejm.SejmImport
import pl.panstworp.persistence.repositories.ImportRunRepository
import java.time.Clock
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Źródło importu; [MPS]: posłowie, kluby, komisje i głosowania; [GOVERNMENT]: skład Rady Ministrów;
 * [PUBLIC_FINANCE]: szeregi czasowe MF sektora finansów publicznych; [INFLATION]: wskaźnik cen konsumpcyjnych (GUS BDL);
 * [ALL] to wszystkie po kolei w jednym przebiegu.
 */
enum class ImportSource {
    SEJM, MPS, ELI, GOVERNMENT, BUDGET, PUBLIC_FINANCE, INFLATION, ALL;

    val key get() = name.lowercase()
}

/** Tryb przebiegu: z wyzwalacza, z harmonogramu albo samo przeliczenie z surowych kopii bez zapytań do źródeł. */
enum class ImportMode {
    MANUAL, NIGHTLY, REDERIVE;

    val key get() = name.lowercase()
}

/**
 * Uruchamia import w tle aplikacji; jednocześnie działa co najwyżej jeden import (Sejm i ELI zapisują te same procesy).
 * Sejm: procesy ze zmienionym `changeDate`, PDF-y druków i teksty projektów; posłowie: posłowie, kluby, komisje i nowe głosowania; ELI: akty, których jeszcze nie ma;
 * rząd: nowe postanowienia Prezydenta o składzie Rady Ministrów (M.P.);
 * budżet: kolejne nieopublikowane miesiące Trezora (za zamknięty rok tylko grudzień); sektor: nowy plik szeregów MF (dane.gov.pl 4315); inflacja: CPI z GUS BDL. `rederive` przelicza dane domenowe z surowych kopii bez zapytań do źródeł.
 */
class ImportService(
    private val runs: ImportRunRepository,
    private val sejm: SejmImport,
    private val mps: MpImport,
    private val eli: EliImport,
    private val government: GovernmentImport,
    private val trezor: TrezorImport,
    private val publicFinance: PublicFinanceSeriesImport,
    private val consumerPrices: ConsumerPriceImport,
    private val scope: CoroutineScope,
    private val clock: Clock,
) {
    private val running = AtomicBoolean(false)

    /** Ostatnie przebiegi, najnowsze pierwsze. */
    suspend fun latestRuns(): List<ImportRun> = runs.latest().map { it.toDto() }

    /** Uruchamia przebieg w tle i zwraca go; null, gdy inny import już trwa. */
    suspend fun start(source: ImportSource, term: Int, year: Int, mode: ImportMode = ImportMode.MANUAL): ImportRun? {
        if (!running.compareAndSet(false, true)) {
            log.info("Import {} ({}) pominięty: trwa inny import", source.key, mode.key)
            return null
        }
        val runId = try {
            runs.start(source.key, mode.key)
        } catch (e: Exception) {
            running.set(false)
            throw e
        }
        // MDC przechodzi z korutyną między wątkami; każda linia przebiegu ma runId, source i mode
        val mdc = mapOf("runId" to runId.toString(), "source" to source.key, "mode" to mode.key)
        val rederive = mode == ImportMode.REDERIVE
        scope.launch(Dispatchers.IO + MDCContext(mdc)) {
            val started = System.nanoTime()
            log.info("Import start: kadencja {}, rok {}", term, year)
            var count: Int? = null
            try {
                count = if (source == ImportSource.ALL) {
                    // błąd jednego źródła nie zatrzymuje pozostałych
                    // posłowie przed procesami: wnioskodawców projektów poselskich dopasowujemy do posłów kadencji
                    // sektor po budżecie: samokontrola udziałów JST porównuje szeregi z Rb-27
                    listOf(ImportSource.MPS, ImportSource.SEJM, ImportSource.ELI, ImportSource.GOVERNMENT, ImportSource.BUDGET, ImportSource.PUBLIC_FINANCE, ImportSource.INFLATION).sumOf { step ->
                        withContext(MDCContext(mdc + ("source" to step.key))) {
                            try {
                                run(step, runId, term, year, rederive)
                            } catch (e: CancellationException) {
                                throw e // zamknięcie aplikacji kończy cały przebieg, a nie tylko ten krok
                            } catch (e: Exception) {
                                log.error("Import {} przerwany", step.key, e)
                                recordFailure(runId, "import ${step.key}", e.message ?: e.toString())
                                0
                            }
                        }
                    }
                } else {
                    run(source, runId, term, year, rederive)
                }
            } catch (e: CancellationException) {
                log.warn("Import anulowany (zamknięcie aplikacji)")
                withContext(NonCancellable) { recordFailure(runId, "import", "Import anulowany przy zamknięciu aplikacji.") }
                throw e
            } catch (e: Exception) {
                log.error("Import przerwany", e)
                recordFailure(runId, "import", e.message ?: e.toString())
            } finally {
                // zapis końca przebiegu musi przejść także po anulowaniu, inaczej przebieg wisi jako „trwa”
                withContext(NonCancellable) {
                    try {
                        runs.finish(runId, count)
                    } catch (e: Exception) {
                        log.error("Nie zapisano końca przebiegu", e)
                    }
                }
                running.set(false)
                log.info("Import koniec po {}: rekordów {}", elapsed(started), count ?: "brak")
            }
        }
        return runs.get(runId)?.toDto()
    }

    /** Błąd całego przebiegu albo kroku; gdy nie da się go zapisać (np. baza padła), zostaje w logu. */
    private suspend fun recordFailure(runId: Long, key: String, message: String) {
        try {
            runs.addError(runId, key, message)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.error("Nie zapisano błędu przebiegu {}: {}", key, message, e)
        }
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
        ImportSource.PUBLIC_FINANCE -> {
            if (!rederive) stage("pobieranie") { publicFinance.fetch(runId) }
            // zawsze: plik ma ok. 135 kB, a samokontrola ma widzieć świeże Rb-27
            stage("wyprowadzanie") { publicFinance.derive(runId) }
        }
        ImportSource.INFLATION -> {
            if (!rederive) stage("pobieranie") { consumerPrices.fetch(runId) }
            stage("wyprowadzanie") { consumerPrices.derive(runId) }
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
