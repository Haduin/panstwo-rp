package pl.panstworp.api

import io.github.smiley4.ktoropenapi.get
import io.github.smiley4.ktoropenapi.post
import io.ktor.http.HttpStatusCode
import io.ktor.server.plugins.origin
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.koin.ktor.ext.inject
import pl.panstworp.domain.ProjectStatus
import pl.panstworp.persistence.Government
import pl.panstworp.persistence.ImportRuns
import pl.panstworp.persistence.Parliament
import pl.panstworp.persistence.Processes
import pl.panstworp.persistence.RawResponses
import java.net.InetAddress
import java.time.Clock
import java.time.LocalDate

internal const val DEFAULT_TERM = 10
private const val MAX_PAGE_SIZE = 100

fun Route.processRoutes() {
    val processes by inject<Processes>()
    val clock by inject<Clock>()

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
        val kind = params["kind"]?.let { v -> decodeEnum<ProcessKindDto>(v)
            ?: return@get call.respond(HttpStatusCode.BadRequest, Problem("Nieznany rodzaj: $v. Dostępne: project, law.")) }
        val status = params["status"]?.let { v -> decodeEnum<ProjectStatusDto>(v)
            ?: return@get call.respond(HttpStatusCode.BadRequest,
                Problem("Nieznany status: $v. Dostępne: ${ProjectStatusDto.entries.joinToString { Json.encodeToString(it).trim('"') }}.")) }
        val page = params["page"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val pageSize = params["pageSize"]?.toIntOrNull()?.coerceIn(1, MAX_PAGE_SIZE) ?: 20
        val result = withContext(Dispatchers.IO) {
            processes.search(params["q"], kind?.let { it == ProcessKindDto.LAW }, status?.let { ProjectStatus.valueOf(it.name) }, (page - 1L) * pageSize, pageSize)
        }
        call.respond(ProcessPage(result.items.map { it.toDto(LocalDate.now(clock)) }, result.total, page, pageSize))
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
        val term = call.parameters["term"]?.toIntOrNull()
        val number = call.parameters["number"]!!
        val detail = term?.let { withContext(Dispatchers.IO) { processes.get(it, number) } }
            ?: return@get call.respond(HttpStatusCode.NotFound, Problem("Nie ma procesu nr $number w kadencji ${call.parameters["term"]}."))
        call.respond(detail.toDto(LocalDate.now(clock)))
    }
}

fun Route.votingRoutes() {
    val parliament by inject<Parliament>()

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
        val p = call.request.queryParameters
        val term = call.parameters["term"]?.toIntOrNull()
            ?: return@get call.respond(HttpStatusCode.NotFound, Problem("Nie ma kadencji ${call.parameters["term"]}."))
        val page = p["page"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val pageSize = p["pageSize"]?.toIntOrNull()?.coerceIn(1, MAX_PAGE_SIZE) ?: 20
        val (result, sittings) = withContext(Dispatchers.IO) {
            parliament.votings(term, p["sitting"]?.toIntOrNull(), p["legislative"]?.toBooleanStrictOrNull(), p["q"], (page - 1L) * pageSize, pageSize) to
                parliament.sittings(term)
        }
        call.respond(VotingPage(result.items.map { it.toDto() }, result.total, page, pageSize, sittings))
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
        val voting = if (term != null && sitting != null && number != null) withContext(Dispatchers.IO) { parliament.voting(term, sitting, number) } else null
        if (voting == null) {
            return@get call.respond(HttpStatusCode.NotFound, Problem("Nie ma głosowania nr ${p["number"]} z posiedzenia ${p["sitting"]} w kadencji ${p["term"]}."))
        }
        call.respond(voting.toDto())
    }
}

fun Route.governmentRoutes() {
    val government by inject<Government>()

    get("/api/government/ministers", {
        operationId = "listMinisterRoles"
        tags = listOf("government")
        summary = "Skład Rady Ministrów w czasie: urzędy osób z postanowień Prezydenta o powołaniu i odwołaniu"
        description = "Bez wiceministrów (nie ma ich w Monitorze Polskim). Urzędy objęte przed 2023 r. i niczym potem niezmienione nie występują."
        response {
            code(HttpStatusCode.OK) {
                description = "Najpierw urzędy sprawowane dziś (alfabetycznie), potem od ostatnio zakończonych."
                body<List<MinisterRoleDto>> {
                    example("Minister Finansów i Gospodarki") { value = listOf(MinisterRoleDto("Minister Finansów i Gospodarki", "Andrzej Domański", "2025-07-24", null, "MP/2025/690")) }
                }
            }
        }
    }) {
        val roles = withContext(Dispatchers.IO) { government.ministerRoles() }
        call.respond(roles.map { MinisterRoleDto(it.office, it.person, it.startedOn?.toString(), it.endedOn?.toString(), it.source) })
    }
}

/** Wartość parametru w zapisie z kontraktu (`@SerialName`) albo null. */
private inline fun <reified E : Enum<E>> decodeEnum(value: String): E? =
    runCatching { Json.decodeFromString<E>(JsonPrimitive(value).toString()) }.getOrNull()

fun Route.sourceRoutes() {
    val raw by inject<RawResponses>()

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
        val fetched = withContext(Dispatchers.IO) { raw.lastFetched() }
        call.respond(fetched.toSortedMap().map { (source, at) -> SourceFetch(source, at.toString()) })
    }
}

fun Route.importRoutes() {
    val runs by inject<ImportRuns>()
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
        call.respond(withContext(Dispatchers.IO) { runs.latest().map { it.toDto() } })
    }

    post("/api/import-runs", {
        operationId = "startImport"
        tags = listOf("import")
        summary = "Uruchamia import w tle (tylko z localhost): jedno źródło albo pełny, przyrostowo; albo samo przeliczenie z surowych kopii"
        request {
            queryParameter<ImportSourceDto>("source") {
                description = "Źródło: sejm (procesy legislacyjne, OSR, teksty projektów), mps (posłowie, kluby, komisje i wszystkie głosowania kadencji), eli (akty prawne), government (skład Rady Ministrów z postanowień Prezydenta w M.P.), budget (budżet państwa z Trezora) albo all (wszystkie po kolei)"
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
        val source = params["source"]?.let { v -> decodeEnum<ImportSourceDto>(v) }
            ?: return@post call.respond(HttpStatusCode.BadRequest, Problem("Nieznane źródło: ${params["source"]}. Dostępne: sejm, mps, eli, budget, all."))
        val term = params["term"]?.toIntOrNull() ?: DEFAULT_TERM
        val year = params["year"]?.toIntOrNull() ?: LocalDate.now(clock).year
        val mode = if (params["rederive"] == "true") "rederive" else "manual"
        val runId = withContext(Dispatchers.IO) { imports.start(ImportSource.valueOf(source.name), term, year, mode) }
            ?: return@post call.respond(HttpStatusCode.Conflict, Problem("Inny import już trwa."))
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
    kind = ProcessKindDto.LAW,
    status = null,
    lawLabel = LawLabelDto.AWAITING_ENTRY_INTO_FORCE,
    receivedOn = "2026-09-24",
    passedOn = "2026-10-22",
    signedOn = "2026-11-18",
    fetchedAt = "2026-12-05T03:12:00Z",
)

private val EXAMPLE_DETAIL = ProcessDetail(
    process = EXAMPLE_PROCESS,
    finalVoting = VotingDto(377, 59, 1),
    stages = listOf(
        StageDto("2026-09-24", "Start", "Projekt wpłynął do Sejmu", null, "3136", null, emptyList()),
        StageDto("2026-10-21", "CommitteeWork", "Praca w komisjach po I czytaniu", null, null, null,
            listOf(StageDto("2026-10-21", "CommitteeReport", "Sprawozdanie komisji", null, "3250", null, emptyList(), rapporteur = RapporteurDto(233, "Dorota Marek")))),
        StageDto("2026-10-22", "SejmReading", "III czytanie na posiedzeniu Sejmu", "uchwalono", null, null,
            listOf(StageDto("2026-10-22", "Voting", "Głosowanie", null, null, VotingDto(377, 59, 1), emptyList(), VotingKeyDto(67, 63)))),
        StageDto("2026-11-18", "PresidentSignature", "Prezydent podpisał ustawę", null, null, null, emptyList()),
        StageDto(null, "End", "Uchwalono", null, null, null, emptyList()),
    ),
    publication = LegalActDto(
        "DU/2026/1540",
        "Ustawa z dnia 22 października 2026 r. o zmianie ustawy o podatku akcyzowym oraz ustawy o świadczeniach opieki zdrowotnej finansowanych ze środków publicznych",
        "Dz.U. 2026 poz. 1540", "obowiązujący", "2026-11-23", "2027-01-01", 0, 0,
        "https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id=WDU20260001540",
    ),
    lawLabel = LawLabelDto.AWAITING_ENTRY_INTO_FORCE,
    amendedActs = listOf(
        AmendedActDto(
            LegalActDto(
                "DU/2009/11", "Ustawa z dnia 6 grudnia 2008 r. o podatku akcyzowym", "Dz.U. 2009 nr 3 poz. 11",
                "akt posiada tekst jednolity", "2009-01-12", "2009-03-01", 374, 1,
                "https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id=WDU20090030011",
            ),
            "2027-01-01",
        ),
    ),
    citedActs = emptyList(),
    osr = OsrDto(
        status = OsrStatusDto.AVAILABLE,
        years = (2027..2036).toList(),
        rows = listOf(
            OsrRowDto(OsrSectionDto.INCOME, "Dochody ogółem", List(10) { 1800.0 }, 18000.0),
            OsrRowDto(OsrSectionDto.INCOME, "budżet państwa", List(10) { 400.0 }, 4000.0),
            OsrRowDto(OsrSectionDto.BALANCE, "Saldo ogółem", List(10) { 1800.0 }, 18000.0),
        ),
        rawText = "6. Wpływ na sektor finansów publicznych\n…\nŹródła finansowania  Środki w szacunkowej wysokości 1,4 mld zł…",
    ),
    sponsors = emptyList(),
    representatives = listOf(GovernmentRepresentativeDto("Minister Finansów i Gospodarki", "Andrzej Domański", "MP/2025/690")),
)

private val EXAMPLE_VOTING = VotingDetail(
    term = 10,
    sitting = 67,
    number = 63,
    sittingDay = 3,
    votedAt = "2026-10-22T15:55:12Z",
    kind = VotingKindDto.ELECTRONIC,
    title = "Pkt. 21 Sprawozdanie Komisji o rządowym projekcie ustawy o zmianie ustawy o podatku akcyzowym oraz ustawy o świadczeniach opieki zdrowotnej finansowanych ze środków publicznych (druki nr 3136, 3250 i 3250-A)",
    topic = "głosowanie nad całością projektu.",
    result = VotingDto(377, 59, 1),
    notParticipating = 23,
    totalVoted = 437,
    majority = VotingMajorityDto.SIMPLE_MAJORITY,
    majorityVotes = 60,
    options = emptyList(),
    legislative = true,
    processes = listOf(VotingProcessDto("3136", EXAMPLE_PROCESS.title)),
    clubs = listOf(ClubResultDto("KO", 148, 1, 0, 7, 0)),
    offClub = listOf(OffClubVoteDto(70, "Robert Dowhan", "KO", VoteDto.NO, VoteDto.YES)),
    votes = listOf(MpVoteDto(1, "Andrzej Adamczyk", "PiS", VoteDto.YES), MpVoteDto(233, "Dorota Marek", "KO", VoteDto.YES)),
)

private val EXAMPLE_VOTING_SUMMARY = VotingSummaryDto(
    term = 10, sitting = 67, number = 63, sittingDay = 3, votedAt = EXAMPLE_VOTING.votedAt, kind = VotingKindDto.ELECTRONIC,
    title = EXAMPLE_VOTING.title, topic = EXAMPLE_VOTING.topic, result = EXAMPLE_VOTING.result, notParticipating = 23, legislative = true,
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
