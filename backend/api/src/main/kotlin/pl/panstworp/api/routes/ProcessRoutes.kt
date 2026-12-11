package pl.panstworp.api.routes

import io.github.smiley4.ktoropenapi.get
import io.ktor.http.HttpStatusCode
import io.ktor.server.plugins.NotFoundException
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import org.koin.ktor.ext.inject
import pl.panstworp.api.models.ProcessDetail
import pl.panstworp.api.models.ProcessKindDto
import pl.panstworp.api.models.ProcessPage
import pl.panstworp.api.models.Problem
import pl.panstworp.api.models.ProjectStatusDto
import pl.panstworp.api.services.ProcessService

fun Route.processRoutes() {
    val processes by inject<ProcessService>()

    get("/api/processes", {
        operationId = "listProcesses"
        tags = listOf("processes")
        summary = "Procesy legislacyjne z aktywnością w bieżącym roku, od ostatnio zmienionych"
        request {
            queryParameter<String>("q") { description = "Fragment tytułu (bez względu na wielkość liter)"; required = false }
            queryParameter<ProcessKindDto>("kind") { description = "Tylko projekty ustaw (`project`) albo tylko ustawy (`law`)"; required = false }
            queryParameter<ProjectStatusDto>("status") { description = "Status projektu ustawy (ustawy nie mają statusu)"; required = false }
            queryParameter<Int>("page") { description = "Numer strony, od 1"; required = false }
            queryParameter<Int>("pageSize") { description = "Rekordów na stronę, 1–$MAX_PAGE_SIZE (domyślnie 20)"; required = false }
        }
        response {
            code(HttpStatusCode.OK) {
                description = "Strona listy z łączną liczbą wyników."
                body<ProcessPage> { example("druk 3136") { value = ProcessPage(listOf(EXAMPLE_PROCESS), 1, 1, 20) } }
            }
            code(HttpStatusCode.BadRequest) { description = "Nieznany rodzaj lub status."; body<Problem>() }
        }
    }) {
        val params = call.request.queryParameters
        val kind = params.optionalEnum<ProcessKindDto>("kind") { "Nieznany rodzaj: $it. Dostępne: project, law." }
        val status = params.optionalEnum<ProjectStatusDto>("status") { "Nieznany status: $it. Dostępne: ${serialNames<ProjectStatusDto>()}." }
        call.respond(processes.search(params["q"], kind, status, params.pageRequest()))
    }

    get("/api/processes/{term}/{number}", {
        operationId = "getProcess"
        tags = listOf("processes")
        summary = "Szczegóły procesu: drzewo etapów, wynik głosowania nad całością, ogłoszenie ustawy, akty zmieniane i OSR"
        request {
            pathParameter<Int>("term") { description = "Kadencja Sejmu" }
            pathParameter<String>("number") { description = "Numer druku" }
        }
        response {
            code(HttpStatusCode.OK) {
                description = "Proces z etapami w kolejności z API Sejmu."
                body<ProcessDetail> { example("druk 3136") { value = EXAMPLE_DETAIL } }
            }
            code(HttpStatusCode.NotFound) { description = "Nie ma takiego procesu."; body<Problem>() }
        }
    }) {
        val number = call.parameters["number"].orEmpty()
        val detail = call.parameters["term"]?.toIntOrNull()?.let { processes.get(it, number) }
            ?: throw NotFoundException("Nie ma procesu nr $number w kadencji ${call.parameters["term"]}.")
        call.respond(detail)
    }
}
