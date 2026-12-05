package pl.panstworp.api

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
import pl.panstworp.importsejm.SejmImport
import pl.panstworp.persistence.DbConfig
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProcessImportApiTest {
    private val postgres = PostgreSQLContainer("postgres:19").apply { start() }
    private val dbConfig get() = DbConfig(postgres.jdbcUrl, postgres.username, postgres.password)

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
        assertTrue(run.errors.last().message.contains("nie jest JSON-em"))

        val all = client.get("/api/processes")
        Contract.assertResponseMatches(client, "GET", "/api/processes", all)
        val page = Json.decodeFromString<ProcessPage>(all.bodyAsText())
        assertEquals(4, page.total)
        assertEquals(setOf("3136", "3137", "3245", "611"), page.items.map { it.number }.toSet())

        val akcyza = Json.decodeFromString<ProcessPage>(client.get("/api/processes?q=AKCYZOWYM").bodyAsText())
        assertEquals(
            ProcessSummary(10, "3136", akcyza.items.single().title, ProposerDto.GOVERNMENT, ProcessKindDto.LAW, null,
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
        assertEquals(StageDto("2026-10-21", "CommitteeReport", "Sprawozdanie komisji", null, "3250", null, emptyList()), law.stages[3].children.single())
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
