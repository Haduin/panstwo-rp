package pl.panstworp.api.routes

import io.github.smiley4.ktoropenapi.get
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import org.koin.ktor.ext.inject
import pl.panstworp.api.models.SourceFetch
import pl.panstworp.api.services.SourceService

fun Route.sourceRoutes() {
    val sources by inject<SourceService>()

    get("/api/sources", {
        operationId = "listSourceFetches"
        tags = listOf("sources")
        summary = "Kiedy ostatnio pobraliśmy dane z każdego źródła"
        description = "Czas ostatniej udanej odpowiedzi (HTTP 200) zapisanej w surowych kopiach; źródło bez żadnej nie pojawia się na liście."
        response {
            code(HttpStatusCode.OK) {
                description = "Źródła i czasy ostatniego pobrania, w kolejności alfabetycznej."
                body<List<SourceFetch>> { example("sejm") { value = listOf(SourceFetch("sejm", "2026-12-05T03:12:00Z")) } }
            }
        }
    }) {
        call.respond(sources.lastFetches())
    }
}
