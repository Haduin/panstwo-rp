package pl.panstworp.api

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import org.testcontainers.postgresql.PostgreSQLContainer
import pl.panstworp.api.models.BudgetHistory
import pl.panstworp.api.models.ImportRun
import pl.panstworp.api.models.InflationYear
import pl.panstworp.persistence.database.DatabaseConfig
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class InflationImportApiTest {
    private val postgres = PostgreSQLContainer("postgres:19").apply { start() }
    private val dbConfig get() = DatabaseConfig(postgres.jdbcUrl, postgres.username, postgres.password)
    private val clock = Clock.fixed(Instant.parse("2026-12-16T12:00:00Z"), ZoneOffset.UTC)

    @AfterTest
    fun stop() = postgres.stop()

    @Test
    fun `CPI import adds yearly inflation to budget history, the year in progress from its quarters, and re-derives without requests`() = testApplication {
        val source = RecordedSourceClient.consumerPrices()
        application { module(dbConfig, source, clock) }

        val before = client.get("/api/budget/history")
        assertEquals(null, Json.decodeFromString<BudgetHistory>(before.bodyAsText()).inflation)

        val run = startAndAwait(client)
        assertEquals("inflation", run.source)
        assertEquals(emptyList(), run.errors)
        assertEquals(listOf(RecordedSourceClient.CPI_VARIABLES, RecordedSourceClient.CPI_DATA), source.requested.toList())

        val response = client.get("/api/budget/history")
        Contract.assertResponseMatches(client, "GET", "/api/budget/history", response)
        val inflation = Json.decodeFromString<BudgetHistory>(response.bodyAsText()).inflation!!
        assertEquals(RecordedSourceClient.CPI_DATA, inflation.sourceUrl)
        assertEquals(InflationYear(2003, 100.8), inflation.years.first())
        // GUS: 2022 r. 14,4%, 2025 r. 3,6%; 2026 bez średniej rocznej: (102,4 + 102,9) / 2 z I i II kw.
        assertEquals(InflationYear(2022, 114.4), inflation.years.single { it.year == 2022 })
        assertEquals(InflationYear(2025, 103.6), inflation.years.single { it.year == 2025 })
        assertEquals(InflationYear(2026, 102.65, 2), inflation.years.last())

        source.requested.clear()
        assertEquals(HttpStatusCode.Accepted, client.post("/api/import-runs?source=inflation&rederive=true").status)
        assertEquals(emptyList(), awaitRun(client).errors)
        assertEquals(emptyList(), source.requested.toList())
        assertEquals(inflation, Json.decodeFromString<BudgetHistory>(client.get("/api/budget/history").bodyAsText()).inflation)
    }

    private suspend fun startAndAwait(client: HttpClient): ImportRun {
        assertEquals(HttpStatusCode.Accepted, client.post("/api/import-runs?source=inflation").status)
        return awaitRun(client)
    }

    private suspend fun awaitRun(client: HttpClient): ImportRun {
        repeat(100) {
            val run = Json.decodeFromString<List<ImportRun>>(client.get("/api/import-runs").bodyAsText()).first()
            if (run.finishedAt != null) return run
            delay(100)
        }
        error("import nie skończył się w 10 s")
    }
}
