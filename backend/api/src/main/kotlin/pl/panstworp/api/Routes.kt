package pl.panstworp.api

import io.github.smiley4.ktoropenapi.get
import io.github.smiley4.ktoropenapi.post
import io.ktor.http.HttpStatusCode
import io.ktor.server.plugins.origin
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.ktor.ext.inject
import pl.panstworp.persistence.ImportRuns
import pl.panstworp.persistence.Processes
import java.net.InetAddress
import java.time.LocalDate

private const val DEFAULT_TERM = 10
private const val MAX_PAGE_SIZE = 100

fun Route.processRoutes() {
    val processes by inject<Processes>()

    get("/api/processes", {
        operationId = "listProcesses"
        tags = listOf("processes")
        summary = "Procesy legislacyjne z aktywnością w bieżącym roku, od ostatnio zmienionych"
        request {
            queryParameter<String>("q") { description = "Fragment tytułu (bez względu na wielkość liter)"; required = false }
            queryParameter<Int>("page") { description = "Numer strony, od 1"; required = false }
            queryParameter<Int>("pageSize") { description = "Rekordów na stronę, 1–$MAX_PAGE_SIZE (domyślnie 20)"; required = false }
        }
        response {
            code(HttpStatusCode.OK) {
                description = "Strona listy z łączną liczbą wyników."
                body<ProcessPage> { example("druk 3136") { value = ProcessPage(listOf(EXAMPLE_PROCESS), 1, 1, 20) } }
            }
        }
    }) {
        val params = call.request.queryParameters
        val page = params["page"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val pageSize = params["pageSize"]?.toIntOrNull()?.coerceIn(1, MAX_PAGE_SIZE) ?: 20
        val result = withContext(Dispatchers.IO) { processes.search(params["q"], (page - 1L) * pageSize, pageSize) }
        call.respond(ProcessPage(result.items.map { it.toDto() }, result.total, page, pageSize))
    }
}

fun Route.importRoutes() {
    val runs by inject<ImportRuns>()
    val imports by inject<ImportService>()

    get("/api/import-runs", {
        operationId = "listImportRuns"
        tags = listOf("import")
        summary = "Ostatnie przebiegi importu (najnowsze pierwsze)"
        response {
            code(HttpStatusCode.OK) {
                description = "Do 50 ostatnich przebiegów z błędami pojedynczych rekordów."
                body<List<ImportRun>> { example("sejm") { value = listOf(EXAMPLE_RUN) } }
            }
        }
    }) {
        call.respond(withContext(Dispatchers.IO) { runs.latest().map { it.toDto() } })
    }

    post("/api/import-runs", {
        operationId = "startImport"
        tags = listOf("import")
        summary = "Uruchamia import źródła w tle (tylko z localhost)"
        request {
            queryParameter<String>("source") { description = "Źródło: sejm (procesy legislacyjne) albo trezor (budżet państwa)"; required = true }
            queryParameter<Int>("term") { description = "Kadencja Sejmu (domyślnie $DEFAULT_TERM; tylko sejm)"; required = false }
            queryParameter<Int>("year") { description = "Rok aktywności procesu albo rok budżetu (domyślnie bieżący)"; required = false }
        }
        response {
            code(HttpStatusCode.Accepted) {
                description = "Import ruszył; stan w GET /api/import-runs."
                body<ImportRun> { example("start") { value = EXAMPLE_RUN.copy(finishedAt = null, recordCount = null, errors = emptyList()) } }
            }
            code(HttpStatusCode.BadRequest) { description = "Nieznane źródło."; body<Problem>() }
            code(HttpStatusCode.Forbidden) { description = "Wyzwalacz działa tylko lokalnie."; body<Problem>() }
            code(HttpStatusCode.Conflict) { description = "Import tego źródła już trwa."; body<Problem>() }
        }
    }) {
        if (!isLoopback(call.request.origin.remoteAddress)) {
            return@post call.respond(HttpStatusCode.Forbidden, Problem("Import można uruchomić tylko lokalnie."))
        }
        val params = call.request.queryParameters
        val source = params["source"]
        if (source != "sejm" && source != "trezor") {
            return@post call.respond(HttpStatusCode.BadRequest, Problem("Nieznane źródło: $source. Dostępne: sejm, trezor."))
        }
        val term = params["term"]?.toIntOrNull() ?: DEFAULT_TERM
        val year = params["year"]?.toIntOrNull() ?: LocalDate.now().year
        val runId = withContext(Dispatchers.IO) { if (source == "sejm") imports.startSejm(term, year) else imports.startTrezor(year) }
            ?: return@post call.respond(HttpStatusCode.Conflict, Problem("Import tego źródła już trwa."))
        call.respond(HttpStatusCode.Accepted, withContext(Dispatchers.IO) { runs.get(runId)!!.toDto() })
    }
}

// shortcut: zakłada brak reverse proxy na tym samym hoście (wtedy każde żądanie jest „lokalne”); przy wdrożeniu zamienić na token.
internal fun isLoopback(address: String): Boolean =
    address == "localhost" || runCatching { InetAddress.ofLiteral(address).isLoopbackAddress }.getOrDefault(false)

private val EXAMPLE_PROCESS = ProcessSummary(
    term = 10,
    number = "3136",
    title = "Rządowy projekt ustawy o zmianie ustawy o podatku akcyzowym oraz ustawy o świadczeniach opieki zdrowotnej finansowanych ze środków publicznych",
    proposer = ProposerDto.GOVERNMENT,
    receivedOn = "2026-09-24",
    passedOn = "2026-10-22",
    signedOn = "2026-11-18",
    fetchedAt = "2026-12-05T03:12:00Z",
)

private val EXAMPLE_RUN = ImportRun(
    id = 1,
    source = "sejm",
    mode = "manual",
    startedAt = "2026-12-05T03:00:00Z",
    finishedAt = "2026-12-05T03:12:00Z",
    recordCount = 412,
    errors = listOf(ImportError("druk 223", "HTTP 500 dla https://api.sejm.gov.pl/sejm/term10/processes/223")),
)
