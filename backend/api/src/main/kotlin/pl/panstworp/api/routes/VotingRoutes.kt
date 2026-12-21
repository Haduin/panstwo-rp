package pl.panstworp.api.routes

import io.github.smiley4.ktoropenapi.get
import io.ktor.http.HttpStatusCode
import io.ktor.server.plugins.NotFoundException
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import org.koin.ktor.ext.inject
import pl.panstworp.api.models.Problem
import pl.panstworp.api.models.VotingDetail
import pl.panstworp.api.models.VotingPage
import pl.panstworp.api.services.VotingService

fun Route.votingRoutes() {
    val votings by inject<VotingService>()

    get("/api/votings/{term}", {
        operationId = "listVotings"
        tags = listOf("votings")
        summary = "Głosowania Sejmu w kadencji, od najnowszych, bez głosów imiennych"
        request {
            pathParameter<Int>("term") { description = "Kadencja Sejmu" }
            queryParameter<Int>("sitting") { description = "Tylko głosowania z tego posiedzenia"; required = false }
            queryParameter<Boolean>("legislative") { description = "`true`: tylko głosowania z etapów procesów legislacyjnych, `false`: tylko pozostałe"; required = false }
            queryParameter<String>("q") { description = "Fragment tematu lub tytułu (bez względu na wielkość liter)"; required = false }
            queryParameter<Int>("page") { description = "Numer strony, od 1"; required = false }
            queryParameter<Int>("pageSize") { description = "Rekordów na stronę, 1–$MAX_PAGE_SIZE (domyślnie 20)"; required = false }
        }
        response {
            code(HttpStatusCode.OK) {
                description = "Strona listy z łączną liczbą wyników i numerami posiedzeń kadencji."
                body<VotingPage> { example("druk 3136, III czytanie") { value = VotingPage(listOf(EXAMPLE_VOTING_SUMMARY), 1, 1, 20, listOf(67)) } }
            }
            code(HttpStatusCode.NotFound) { description = "Kadencja nie jest liczbą."; body<Problem>() }
        }
    }) {
        val query = call.request.queryParameters
        val term = call.parameters["term"]?.toIntOrNull() ?: throw NotFoundException("Nie ma kadencji ${call.parameters["term"]}.")
        call.respond(
            votings.list(term, query["sitting"]?.toIntOrNull(), query["legislative"]?.toBooleanStrictOrNull(), query["q"], query.pageRequest()),
        )
    }

    get("/api/votings/{term}/{sitting}/{number}", {
        operationId = "getVoting"
        tags = listOf("votings")
        summary = "Głosowanie Sejmu z głosami imiennymi i wynikiem według klubów"
        request {
            pathParameter<Int>("term") { description = "Kadencja Sejmu" }
            pathParameter<Int>("sitting") { description = "Numer posiedzenia" }
            pathParameter<Int>("number") { description = "Numer głosowania na posiedzeniu" }
        }
        response {
            code(HttpStatusCode.OK) {
                description = "Głosowanie; kluby od najliczniejszego, głosy imienne alfabetycznie."
                body<VotingDetail> { example("druk 3136, III czytanie") { value = EXAMPLE_VOTING } }
            }
            code(HttpStatusCode.NotFound) { description = "Nie ma takiego głosowania (albo import posłów go jeszcze nie pobrał)."; body<Problem>() }
        }
    }) {
        val p = call.parameters
        val term = p["term"]?.toIntOrNull()
        val sitting = p["sitting"]?.toIntOrNull()
        val number = p["number"]?.toIntOrNull()
        val voting = if (term != null && sitting != null && number != null) votings.get(term, sitting, number) else null
        call.respond(voting ?: throw NotFoundException("Nie ma głosowania nr ${p["number"]} z posiedzenia ${p["sitting"]} w kadencji ${p["term"]}."))
    }
}
