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
        assertEquals(3, run.recordCount)
        assertEquals(listOf("druk 223", "druk 258"), run.errors.map { it.key })
        assertTrue(run.errors.last().message.contains("nie jest JSON-em"))

        val all = client.get("/api/processes")
        Contract.assertResponseMatches(client, "GET", "/api/processes", all)
        val page = Json.decodeFromString<ProcessPage>(all.bodyAsText())
        assertEquals(3, page.total)
        assertEquals(setOf("3136", "3137", "3245"), page.items.map { it.number }.toSet())

        val akcyza = Json.decodeFromString<ProcessPage>(client.get("/api/processes?q=AKCYZOWYM").bodyAsText())
        assertEquals(
            ProcessSummary(10, "3136", akcyza.items.single().title, ProposerDto.GOVERNMENT, "2026-09-24", "2026-10-22", "2026-11-18", akcyza.items.single().fetchedAt),
            akcyza.items.single(),
        )
        assertTrue(akcyza.items.single().title.startsWith("Rządowy projekt ustawy o zmianie ustawy o podatku akcyzowym"))

        val secondPage = Json.decodeFromString<ProcessPage>(client.get("/api/processes?page=2&pageSize=2").bodyAsText())
        assertEquals(1, secondPage.items.size)
        assertEquals(3, secondPage.total)

        // Process 24 changed before 2026, so its details were never requested; no live calls at all.
        assertTrue(source.requested.none { it.endsWith("/processes/24") })

        // Deriving again from stored raw responses gives the same result without any source request.
        val requestsBefore = source.requested.size
        assertEquals(3, koin.get<SejmImport>().derive(null, 10, 2026))
        assertEquals(requestsBefore, source.requested.size)
        assertEquals(3, Json.decodeFromString<ProcessPage>(client.get("/api/processes").bodyAsText()).total)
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
