package pl.panstworp.api.routes

import io.github.smiley4.ktoropenapi.get
import io.github.smiley4.ktoropenapi.post
import io.ktor.http.HttpStatusCode
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.origin
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import org.koin.ktor.ext.inject
import pl.panstworp.api.config.DEFAULT_TERM
import pl.panstworp.api.models.ImportRun
import pl.panstworp.api.models.ImportSourceDto
import pl.panstworp.api.models.Problem
import pl.panstworp.api.services.ImportMode
import pl.panstworp.api.services.ImportService
import pl.panstworp.api.services.ImportSource
import java.net.InetAddress
import java.time.Clock
import java.time.LocalDate

fun Route.importRoutes() {
    val imports by inject<ImportService>()
    val clock by inject<Clock>()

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
        call.respond(imports.latestRuns())
    }

    post("/api/import-runs", {
        operationId = "startImport"
        tags = listOf("import")
        summary = "Uruchamia import w tle (tylko z localhost): jedno źródło albo pełny, przyrostowo; albo samo przeliczenie z surowych kopii"
        request {
            queryParameter<ImportSourceDto>("source") {
                description = "Źródło: sejm (procesy legislacyjne, OSR, teksty projektów), mps (posłowie, kluby, komisje i wszystkie głosowania kadencji), eli (akty prawne), government (skład Rady Ministrów z postanowień Prezydenta w M.P.), budget (budżet państwa z Trezora), public_finance (szeregi czasowe MF: budżet państwa, JST, FUS, FER, FP, NFZ, fundusze BGK; dane.gov.pl, zbiór 4315), inflation (wskaźnik cen towarów i usług konsumpcyjnych z GUS BDL) albo all (wszystkie po kolei)"
                required = true
            }
            queryParameter<Int>("term") { description = "Kadencja Sejmu (domyślnie $DEFAULT_TERM; sejm, mps, eli, all)"; required = false }
            queryParameter<Int>("year") { description = "Rok aktywności procesu albo rok budżetu (domyślnie bieżący)"; required = false }
            queryParameter<Boolean>("rederive") {
                description = "true: bez zapytań do źródeł, tylko ponowne wyprowadzenie danych z zapisanych surowych odpowiedzi (tryb przebiegu `rederive`)"
                required = false
            }
        }
        response {
            code(HttpStatusCode.Accepted) {
                description = "Import ruszył; stan w GET /api/import-runs."
                body<ImportRun> { example("start") { value = EXAMPLE_RUN.copy(finishedAt = null, recordCount = null, errors = emptyList()) } }
            }
            code(HttpStatusCode.BadRequest) { description = "Nieznane źródło."; body<Problem>() }
            code(HttpStatusCode.Forbidden) { description = "Wyzwalacz działa tylko lokalnie."; body<Problem>() }
            code(HttpStatusCode.Conflict) { description = "Inny import już trwa."; body<Problem>() }
        }
    }) {
        if (!isLoopback(call.request.origin.remoteAddress)) {
            return@post call.respond(HttpStatusCode.Forbidden, Problem("Import można uruchomić tylko lokalnie."))
        }
        val params = call.request.queryParameters
        val source = params["source"]?.let { decodeEnum<ImportSourceDto>(it) }
            ?: throw BadRequestException("Nieznane źródło: ${params["source"]}. Dostępne: sejm, mps, eli, government, budget, public_finance, inflation, all.")
        val term = params["term"]?.toIntOrNull() ?: DEFAULT_TERM
        val year = params["year"]?.toIntOrNull() ?: LocalDate.now(clock).year
        val mode = if (params["rederive"] == "true") ImportMode.REDERIVE else ImportMode.MANUAL
        val run = imports.start(ImportSource.valueOf(source.name), term, year, mode)
            ?: return@post call.respond(HttpStatusCode.Conflict, Problem("Inny import już trwa."))
        call.respond(HttpStatusCode.Accepted, run)
    }
}

// shortcut: zakłada brak reverse proxy na tym samym hoście (wtedy każde żądanie jest „lokalne”); przy wdrożeniu zamienić na token.
internal fun isLoopback(address: String): Boolean =
    address == "localhost" || runCatching { InetAddress.ofLiteral(address).isLoopbackAddress }.getOrDefault(false)
