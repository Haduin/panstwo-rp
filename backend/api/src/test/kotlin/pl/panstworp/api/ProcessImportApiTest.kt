package pl.panstworp.api

import pl.panstworp.api.models.*
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.ktor.ext.getKoin
import org.testcontainers.postgresql.PostgreSQLContainer
import pl.panstworp.importeli.EliImport
import pl.panstworp.importsejm.SejmImport
import pl.panstworp.persistence.database.DatabaseConfig
import java.net.http.HttpTimeoutException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProcessImportApiTest {
    private val postgres = PostgreSQLContainer("postgres:19").apply { start() }
    private val dbConfig get() = DatabaseConfig(postgres.jdbcUrl, postgres.username, postgres.password)

    @AfterTest
    fun stop() = postgres.stop()

    @Test
    fun `manual Sejm import lists 2026 processes, skips the broken one and stores raw responses`() = testApplication {
        val source = RecordedSourceClient.sejm2026()
        lateinit var koin: Koin
        application {
            module(dbConfig, source)
            koin = getKoin()
        }

        val started = client.post("/api/import-runs?source=sejm&term=10&year=2026")
        assertEquals(HttpStatusCode.Accepted, started.status)
        Contract.assertResponseMatches(client, "POST", "/api/import-runs", started)

        val run = awaitFinishedRun(client)
        assertEquals(4, run.recordCount)
        assertEquals(listOf("druk 223", "druk 258"), run.errors.map { it.key })
        assertTrue(run.errors.last().message.startsWith("odpowiedź nie jest JSON-em: <!doctype html>"), run.errors.last().message)

        val all = client.get("/api/processes")
        Contract.assertResponseMatches(client, "GET", "/api/processes", all)
        val page = Json.decodeFromString<ProcessPage>(all.bodyAsText())
        assertEquals(4, page.total)
        assertEquals(setOf("3136", "3137", "3245", "611"), page.items.map { it.number }.toSet())

        val akcyza = Json.decodeFromString<ProcessPage>(client.get("/api/processes?q=AKCYZOWYM").bodyAsText())
        assertEquals(
            ProcessSummary(10, "3136", akcyza.items.single().title, ProposerDto.GOVERNMENT, ProcessKindDto.LAW, null, akcyza.items.single().lawLabel,
                "2026-09-24", "2026-10-22", "2026-11-18", akcyza.items.single().fetchedAt),
            akcyza.items.single(),
        )
        assertTrue(akcyza.items.single().title.startsWith("Rządowy projekt ustawy o zmianie ustawy o podatku akcyzowym"))

        val secondPage = Json.decodeFromString<ProcessPage>(client.get("/api/processes?page=2&pageSize=3").bodyAsText())
        assertEquals(1, secondPage.items.size)
        assertEquals(4, secondPage.total)

        // Process 24 changed before 2026, so its details were never requested; no live calls at all.
        assertTrue(source.requested.none { it.endsWith("/processes/24") })

        // Deriving again from stored raw responses gives the same result without any source request.
        val requestsBefore = source.requested.size
        assertEquals(4, koin.get<SejmImport>().derive(null, 10, 2026))
        assertEquals(requestsBefore, source.requested.size)
        assertEquals(4, Json.decodeFromString<ProcessPage>(client.get("/api/processes").bodyAsText()).total)
        // Re-deriving does not duplicate the stage tree.
        assertEquals(11, Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/3136").bodyAsText()).stages.size)
    }

    @Test
    fun `list splits projects from laws, filters by project status, and details give the stage tree with the final vote`() = testApplication {
        application { module(dbConfig, RecordedSourceClient.sejm2026()) }
        client.post("/api/import-runs?source=sejm&term=10&year=2026")
        awaitFinishedRun(client)

        suspend fun numbers(query: String): List<String> {
            val response = client.get("/api/processes?$query")
            assertEquals(HttpStatusCode.OK, response.status)
            Contract.assertResponseMatches(client, "GET", "/api/processes", response)
            return Json.decodeFromString<ProcessPage>(response.bodyAsText()).items.map { it.number }.sorted()
        }
        assertEquals(listOf("3136", "3137"), numbers("kind=law"))
        assertEquals(listOf("3245", "611"), numbers("kind=project"))
        // A vetoed bill stays a project with status veto.
        assertEquals(listOf("611"), numbers("kind=project&status=vetoed"))
        assertEquals(listOf("3245"), numbers("status=with_president"))
        assertEquals(emptyList(), numbers("status=rejected"))

        val badStatus = client.get("/api/processes?status=podpisana")
        assertEquals(HttpStatusCode.BadRequest, badStatus.status)
        Contract.assertResponseMatches(client, "GET", "/api/processes", badStatus)

        val signed = client.get("/api/processes/10/3136")
        assertEquals(HttpStatusCode.OK, signed.status)
        Contract.assertResponseMatches(client, "GET", "/api/processes/10/3136", signed)
        val law = Json.decodeFromString<ProcessDetail>(signed.bodyAsText())
        assertEquals(ProcessKindDto.LAW, law.process.kind)
        assertEquals(null, law.process.status)
        // The vote on the whole is the third reading (377 for), not the motion to reject in the first (57 for).
        assertEquals(VotingDto(377, 59, 1), law.finalVoting)
        assertEquals(
            listOf("Start", "ReadingReferral", "SejmReading", "CommitteeWork", "SejmReading", "CommitteeWork", "SejmReading",
                "SenatePosition", "ToPresident", "PresidentSignature", "End"),
            law.stages.map { it.type },
        )
        val firstReading = law.stages[2]
        assertEquals("2026-10-08", firstReading.date)
        assertEquals(VotingDto(57, 380, 1), firstReading.children.single { it.type == "Voting" }.voting)
        assertEquals(StageDto("2026-10-21", "CommitteeReport", "Sprawozdanie komisji", null, "3250", null, emptyList(), rapporteur = RapporteurDto(233, "Dorota Marek")), law.stages[3].children.single())
        assertEquals("skierowano ponownie do komisji w celu przedstawienia sprawozdania", law.stages[4].decision)
        assertEquals(null, law.stages.last().date)

        assertEquals(VotingDto(230, 206, 1), Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/3137").bodyAsText()).finalVoting)

        val pending = Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/3245").bodyAsText())
        assertEquals(ProcessKindDto.PROJECT, pending.process.kind)
        assertEquals(ProjectStatusDto.WITH_PRESIDENT, pending.process.status)
        assertEquals(VotingDto(437, 1, 1), pending.finalVoting)

        val vetoed = Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/611").bodyAsText())
        assertEquals(ProjectStatusDto.VETOED, vetoed.process.status)
        assertEquals(VotingDto(217, 213, 3), vetoed.finalVoting)
        assertEquals("3420", vetoed.stages.single { it.type == "Veto" }.printNumber)

        val missing = client.get("/api/processes/10/99999")
        assertEquals(HttpStatusCode.NotFound, missing.status)
        Contract.assertResponseMatches(client, "GET", "/api/processes/10/99999", missing)
    }

    @Test
    fun `a published law shows its promulgation and the acts it amends with entry into force and reach, from ELI`() = testApplication {
        val source = RecordedSourceClient.sejm2026()
        lateinit var koin: Koin
        application {
            module(dbConfig, source, Clock.fixed(Instant.parse("2026-12-05T12:00:00Z"), ZoneOffset.UTC))
            koin = getKoin()
        }
        client.post("/api/import-runs?source=sejm&term=10&year=2026")
        assertEquals(listOf("druk 223", "druk 258"), awaitFinishedRun(client).errors.map { it.key })
        client.post("/api/import-runs?source=eli&term=10")
        assertEquals(emptyList(), awaitFinishedRun(client).errors)
        // Raw ELI responses are stored like Sejm ones; the vetoed 611 and pending 3245 have no ELI address.
        assertTrue(source.requested.any { it == "https://api.sejm.gov.pl/eli/acts/DU/2026/1540" })
        assertTrue(source.requested.none { it.endsWith("/eli/acts/DU/2025/1820") })

        val response = client.get("/api/processes/10/3136")
        Contract.assertResponseMatches(client, "GET", "/api/processes/10/3136", response)
        val law = Json.decodeFromString<ProcessDetail>(response.bodyAsText())
        assertEquals(
            LegalActDto(
                eli = "DU/2026/1540",
                title = "Ustawa z dnia 22 października 2026 r. o zmianie ustawy o podatku akcyzowym oraz ustawy o świadczeniach opieki zdrowotnej finansowanych ze środków publicznych",
                publishedIn = "Dz.U. 2026 poz. 1540",
                status = "obowiązujący",
                promulgatedOn = "2026-11-23",
                entryIntoForce = "2027-01-01",
                executiveActs = 0,
                tribunalRulings = 0,
                isapUrl = "https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id=WDU20260001540",
            ),
            law.publication,
        )
        assertEquals(LawLabelDto.AWAITING_ENTRY_INTO_FORCE, law.lawLabel)

        // The list shows the same label, so a law can be told apart without opening it; projects have none.
        val listed = client.get("/api/processes")
        Contract.assertResponseMatches(client, "GET", "/api/processes", listed)
        assertEquals(
            mapOf("3136" to LawLabelDto.AWAITING_ENTRY_INTO_FORCE, "3137" to LawLabelDto.AWAITING_ENTRY_INTO_FORCE, "3245" to null, "611" to null),
            Json.decodeFromString<ProcessPage>(listed.bodyAsText()).items.associate { it.number to it.lawLabel },
        )
        assertEquals(
            listOf(
                Triple("DU/2004/2135", "Ustawa z dnia 27 sierpnia 2004 r. o świadczeniach opieki zdrowotnej finansowanych ze środków publicznych", "2027-01-01"),
                Triple("DU/2009/11", "Ustawa z dnia 6 grudnia 2008 r. o podatku akcyzowym", "2027-01-01"),
            ),
            law.amendedActs.map { Triple(it.act.eli, it.act.title, it.entryIntoForce) },
        )
        val excise = law.amendedActs.single { it.act.eli == "DU/2009/11" }.act
        assertEquals(374, excise.executiveActs)
        assertEquals(1, excise.tribunalRulings)
        assertEquals("https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id=WDU20090030011", excise.isapUrl)

        // 3137 amends the PIT, CIT and flat-rate tax acts; the PIT act has 26 TK rulings.
        val pit = Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/3137").bodyAsText())
        assertEquals(listOf("DU/1991/350", "DU/1992/86", "DU/1998/930"), pit.amendedActs.map { it.act.eli })
        assertEquals(26, pit.amendedActs.first().act.tribunalRulings)

        val project = Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/3245").bodyAsText())
        assertEquals(null, project.publication)
        assertEquals(null, project.lawLabel)
        assertEquals(emptyList(), project.amendedActs)

        // Re-deriving from stored raw responses needs no request and gives the same acts.
        val requestsBefore = source.requested.size
        koin.get<EliImport>().derive(null, 10)
        assertEquals(requestsBefore, source.requested.size)
        assertEquals(law, Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/3136").bodyAsText()))
    }

    @Test
    fun `a project without ELI shows the acts cited in its text, resolved through ELI and apart from amended acts`() = testApplication {
        val source = RecordedSourceClient.sejm2026()
        lateinit var koin: Koin
        application {
            module(dbConfig, source)
            koin = getKoin()
        }
        client.post("/api/import-runs?source=sejm&term=10&year=2026")
        // 611 has no `-ustawa.docx`: no cited acts and no import error.
        assertEquals(listOf("druk 223", "druk 258"), awaitFinishedRun(client).errors.map { it.key })
        client.post("/api/import-runs?source=eli&term=10")
        assertEquals(emptyList(), awaitFinishedRun(client).errors)
        assertTrue(source.requested.contains("https://api.sejm.gov.pl/sejm/term10/prints/3245/3245-ustawa.docx"))
        // Laws take their acts from ELI; their bill text is not needed.
        assertTrue(source.requested.none { it.endsWith("/prints/3136") || it.endsWith("3136-ustawa.docx") })

        val response = client.get("/api/processes/10/3245")
        Contract.assertResponseMatches(client, "GET", "/api/processes/10/3245", response)
        val project = Json.decodeFromString<ProcessDetail>(response.bodyAsText())
        // The text cites the 2026 consolidated text (DU/2026/1263), which resolves to the VAT act itself.
        assertEquals(
            listOf("DU/2004/535" to "Ustawa z dnia 11 marca 2004 r. o podatku od towarów i usług"),
            project.citedActs.map { it.eli to it.title },
        )
        assertEquals(394, project.citedActs.single().executiveActs)
        assertEquals(emptyList(), project.amendedActs)

        assertEquals(emptyList(), Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/611").bodyAsText()).citedActs)
        assertEquals(emptyList(), Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/3136").bodyAsText()).citedActs)

        // Re-deriving from stored raw responses needs no request and gives the same acts.
        val requestsBefore = source.requested.size
        koin.get<EliImport>().derive(null, 10)
        assertEquals(requestsBefore, source.requested.size)
        assertEquals(project, Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/3245").bodyAsText()))
    }

    @Test
    fun `details of a government bill give the OSR table from the print PDF, other bills say OSR is not available`() = testApplication {
        val source = RecordedSourceClient.sejm2026()
        application { module(dbConfig, source) }
        client.post("/api/import-runs?source=sejm&term=10&year=2026")
        awaitFinishedRun(client)

        suspend fun osr(number: String): OsrDto {
            val response = client.get("/api/processes/10/$number")
            Contract.assertResponseMatches(client, "GET", "/api/processes/10/$number", response)
            return Json.decodeFromString<ProcessDetail>(response.bodyAsText()).osr
        }

        val akcyza = osr("3136")
        assertEquals(OsrStatusDto.AVAILABLE, akcyza.status)
        assertEquals((2027..2036).toList(), akcyza.years)
        val akcyzaIncome = akcyza.rows.first()
        assertEquals(OsrRowDto(OsrSectionDto.INCOME, "Dochody ogółem", List(10) { 1800.0 }, 18000.0), akcyzaIncome)
        assertTrue(akcyza.rawText!!.contains("Źródła finansowania"))

        val cit = osr("3137")
        assertEquals(OsrStatusDto.AVAILABLE, cit.status)
        assertEquals(-284.0, cit.rows.first { it.section == OsrSectionDto.INCOME && it.label == "Dochody ogółem" }.total)

        assertEquals(OsrStatusDto.NOT_GOVERNMENT, osr("611").status)
        assertEquals(OsrDto(OsrStatusDto.NOT_GOVERNMENT, emptyList(), emptyList(), null), osr("611"))

        // The PDF is a raw copy: a second import reuses it instead of downloading it again.
        client.post("/api/import-runs?source=sejm&term=10&year=2026")
        awaitFinishedRun(client)
        assertEquals(1, source.requested.count { it.endsWith("/prints/3136/3136.pdf") })
        assertEquals(akcyza, osr("3136"))
    }

    @Test
    fun `a dropped connection is retried, so a broken process list no longer empties the run`() = testApplication {
        val source = RecordedSourceClient.sejm2026()
        source.dropConnection(RecordedSourceClient.SEJM_LIST)
        source.dropConnection("https://api.sejm.gov.pl/sejm/term10/processes/3136")
        application { module(dbConfig, source) }

        client.post("/api/import-runs?source=sejm&term=10&year=2026")
        val run = awaitFinishedRun(client)

        assertEquals(4, run.recordCount)
        assertEquals(listOf("druk 223", "druk 258"), run.errors.map { it.key })
        assertEquals(2, source.requested.count { it == RecordedSourceClient.SEJM_LIST })
        assertEquals(2, source.requested.count { it.endsWith("/processes/3136") })
    }

    @Test
    fun `a server that does not answer in time is not asked again, the record fails at once`() = testApplication {
        val source = RecordedSourceClient.sejm2026()
        source.dropConnection("https://api.sejm.gov.pl/sejm/term10/processes/3136", error = HttpTimeoutException("request timed out"))
        application { module(dbConfig, source) }

        client.post("/api/import-runs?source=sejm&term=10&year=2026")
        val run = awaitFinishedRun(client)

        assertEquals(1, source.requested.count { it.endsWith("/processes/3136") })
        assertEquals(setOf("druk 223", "druk 258", "druk 3136"), run.errors.map { it.key }.toSet())
        assertEquals("request timed out", run.errors.single { it.key == "druk 3136" }.message)
    }

    @Test
    fun `HTTP 503 with Retry-After stops the run and blocks the server for that long, not the default hour`() = testApplication {
        val source = RecordedSourceClient.sejm2026()
        val unavailable = "https://api.sejm.gov.pl/sejm/term10/processes/3136"
        source.respond(unavailable, 503, retryAfter = Duration.ofMinutes(10))
        application { module(dbConfig, source) }

        val before = Instant.now()
        client.post("/api/import-runs?source=sejm&term=10&year=2026")
        val run = awaitFinishedRun(client)
        val after = Instant.now()

        assertEquals(unavailable, source.requested.last())
        val error = run.errors.single { it.key == "import" }
        assertTrue(error.message.startsWith("api.sejm.gov.pl odpowiada HTTP 503; przebieg przerwany"), error.message)
        val hour = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.of("Europe/Warsaw"))
        val expected = setOf(hour.format(before + Duration.ofMinutes(10)), hour.format(after + Duration.ofMinutes(10)))
        assertTrue(error.message.takeLast(5) in expected, "${error.message} nie kończy się na $expected")
    }

    @Test
    fun `a firewall page stops the whole run with one error and no more requests to that server`() = testApplication {
        val source = RecordedSourceClient.sejm2026()
        val rejected = "https://api.sejm.gov.pl/sejm/term10/processes/3136"
        source.record(rejected, "sejm/request-rejected.html")
        application { module(dbConfig, source) }

        client.post("/api/import-runs?source=sejm&term=10&year=2026")
        val run = awaitFinishedRun(client)

        assertEquals(null, run.recordCount)
        val error = run.errors.last()
        assertEquals("import", error.key)
        assertTrue(error.message.startsWith("api.sejm.gov.pl odrzuca zapytania (strona zapory „Request Rejected”"), error.message)
        assertEquals(1, run.errors.count { it.key == "import" })
        assertEquals(rejected, source.requested.last())

        // Kolejny przebieg w czasie blokady kończy się od razu, bez zapytania do serwera.
        val requestsBefore = source.requested.size
        // flaga trwającego importu schodzi chwilę po zapisaniu końca przebiegu
        while (client.post("/api/import-runs?source=sejm&term=10&year=2026").status != HttpStatusCode.Accepted) delay(50)
        val next = awaitFinishedRun(client)
        assertTrue(next.id != run.id)
        assertEquals(listOf("import"), next.errors.map { it.key })
        assertEquals(requestsBefore, source.requested.size)
    }

    @Test
    fun `import runs list matches the contract and unknown source is rejected`() = testApplication {
        application { module(dbConfig, RecordedSourceClient(emptyMap())) }

        val unknown = client.post("/api/import-runs?source=nik")
        assertEquals(HttpStatusCode.BadRequest, unknown.status)
        Contract.assertResponseMatches(client, "POST", "/api/import-runs", unknown)

        val runs = client.get("/api/import-runs")
        assertEquals(HttpStatusCode.OK, runs.status)
        assertEquals("[]", runs.bodyAsText())
        Contract.assertResponseMatches(client, "GET", "/api/import-runs", runs)
    }

    private suspend fun awaitFinishedRun(client: HttpClient): ImportRun {
        repeat(100) {
            val response = client.get("/api/import-runs")
            Contract.assertResponseMatches(client, "GET", "/api/import-runs", response)
            val run = Json.decodeFromString<List<ImportRun>>(response.bodyAsText()).first()
            if (run.finishedAt != null) return run
            delay(100)
        }
        error("import nie skończył się w 10 s")
    }
}
