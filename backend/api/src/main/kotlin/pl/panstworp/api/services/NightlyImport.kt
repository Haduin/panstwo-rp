package pl.panstworp.api.services

import kotlinx.coroutines.delay
import java.time.Clock
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import org.slf4j.LoggerFactory

/**
 * Harmonogram w procesie `api`: pełny import raz na dobę o [at] czasu warszawskiego; nic nie rusza przy starcie aplikacji.
 * [year] z konfiguracji, nie z zegara: po Nowym Roku dalej dochodzą listopad i grudzień roku POC.
 */
class NightlyImport(
    private val imports: ImportService,
    private val clock: Clock,
    private val term: Int,
    private val year: Int,
    private val at: LocalTime = LocalTime.of(3, 0),
) {
    /** Działa do anulowania; [sleep] podmieniany w testach, żeby nie czekać. */
    suspend fun run(sleep: suspend (Duration) -> Unit = { delay(it.toMillis()) }) {
        while (true) {
            val now = clock.instant().atZone(WARSAW)
            val next = now.with(at).let { if (it.isAfter(now)) it else it.plusDays(1) }
            log.info("Następny import nocny: {}", next)
            sleep(Duration.between(now, next))
            // przebieg nocny pomija się, gdy trwa import ręczny
            imports.start(ImportSource.ALL, term, year, ImportMode.NIGHTLY)
        }
    }

    private companion object {
        val log = LoggerFactory.getLogger(NightlyImport::class.java)
        val WARSAW: ZoneId = ZoneId.of("Europe/Warsaw")
    }
}
