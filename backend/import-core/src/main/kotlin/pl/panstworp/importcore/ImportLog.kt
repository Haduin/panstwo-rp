package pl.panstworp.importcore

import org.slf4j.Logger
import pl.panstworp.persistence.ImportRuns

/**
 * Błąd rekordu: do przebiegu (źródło prawdy dla UI) i do logu ze stack trace'em (diagnostyka).
 * Bez [runId] (przeliczenie poza przebiegiem) tylko log.
 */
fun ImportRuns.addError(log: Logger, runId: Long?, key: String, e: Exception, prefix: String = "") {
    val message = prefix + (e.message ?: e.toString())
    log.warn("{}: {}", key, message, e)
    if (runId != null) addError(runId, key, message)
}

/** Postęp długiej pętli: INFO co [every] elementów i na ostatnim; [done] liczony od 1. */
fun Logger.progress(what: String, done: Int, total: Int, every: Int = 50) {
    if (done % every == 0 || done == total) info("{}: {}/{}", what, done, total)
}
