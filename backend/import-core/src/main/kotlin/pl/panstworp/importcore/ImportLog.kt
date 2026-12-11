package pl.panstworp.importcore

import kotlinx.coroutines.CancellationException
import org.slf4j.Logger
import pl.panstworp.persistence.repositories.ImportRunRepository

/**
 * Błąd rekordu: do przebiegu (źródło prawdy dla UI) i do logu ze stack trace'em (diagnostyka).
 * Bez [runId] (przeliczenie poza przebiegiem) tylko log.
 * Blokada źródła ([SourceBlockedException]) to nie błąd rekordu: idzie dalej i przerywa przebieg jednym błędem.
 * Anulowanie korutyny (zamknięcie aplikacji) też idzie dalej: inaczej pętla importu zapisałaby błąd dla każdego kolejnego rekordu.
 */
suspend fun ImportRunRepository.addError(log: Logger, runId: Long?, key: String, e: Exception, prefix: String = "") {
    if (e is SourceBlockedException || e is CancellationException) throw e
    val message = prefix + (e.message ?: e.toString())
    log.warn("{}: {}", key, message, e)
    if (runId != null) addError(runId, key, message)
}

/**
 * Jeden rekord importu: wynik [block] albo null, gdy rekord się nie udał (błąd trafia do przebiegu przez [addError]).
 * Blokada źródła i anulowanie korutyny nie są błędami rekordu: przerywają cały przebieg.
 */
suspend inline fun <T> ImportRunRepository.recordOrNull(log: Logger, runId: Long?, key: String, prefix: String = "", block: () -> T): T? =
    try {
        block()
    } catch (e: Exception) {
        addError(log, runId, key, e, prefix)
        null
    }

/** Postęp długiej pętli: INFO co [every] elementów i na ostatnim; [done] liczony od 1. */
fun Logger.progress(what: String, done: Int, total: Int, every: Int = 50) {
    if (done % every == 0 || done == total) info("{}: {}/{}", what, done, total)
}
