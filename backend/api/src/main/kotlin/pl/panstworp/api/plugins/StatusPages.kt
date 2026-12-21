package pl.panstworp.api.plugins

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.NotFoundException
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.httpMethod
import io.ktor.server.request.uri
import io.ktor.server.response.respond
import pl.panstworp.api.models.Problem

/** Wyjątki z tras jako [Problem] z właściwym kodem; trasa rzuca `NotFoundException`/`BadRequestException` z polskim komunikatem. */
fun Application.configureStatusPages() {
    install(StatusPages) {
        // bez tego handler Throwable zamieniałby 400 Ktora (np. zły parametr) na 500
        exception<BadRequestException> { call, cause -> call.respond(HttpStatusCode.BadRequest, Problem(cause.message ?: "Błędne żądanie.")) }
        exception<NotFoundException> { call, cause -> call.respond(HttpStatusCode.NotFound, Problem(cause.message ?: "Nie znaleziono.")) }
        exception<Throwable> { call, cause ->
            httpLog.error("{} {}: nieobsłużony wyjątek", call.request.httpMethod.value, call.request.uri, cause)
            call.respond(HttpStatusCode.InternalServerError, Problem("Błąd serwera."))
        }
    }
}
