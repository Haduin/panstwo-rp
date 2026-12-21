package pl.panstworp.api.plugins

import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.calllogging.processingTimeMillis
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import io.ktor.server.request.uri
import org.slf4j.LoggerFactory
import org.slf4j.event.Level

internal val httpLog = LoggerFactory.getLogger("pl.panstworp.api.Http")

fun Application.configureMonitoring() {
    install(CallLogging) {
        logger = httpLog
        level = Level.INFO
        // health check odpytywany cyklicznie zaśmiecałby log; treści żądań i odpowiedzi nie logujemy
        filter { it.request.path().startsWith("/api") && it.request.path() != "/api/health" }
        format { "${it.request.httpMethod.value} ${it.request.uri} -> ${it.response.status()?.value} w ${it.processingTimeMillis()} ms" }
    }
}
