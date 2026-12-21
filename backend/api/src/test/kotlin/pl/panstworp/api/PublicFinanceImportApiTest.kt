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
import org.testcontainers.postgresql.PostgreSQLContainer
import pl.panstworp.persistence.database.DatabaseConfig
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PublicFinanceImportApiTest {
    private val postgres = PostgreSQLContainer("postgres:19").apply { start() }
    private val dbConfig get() = DatabaseConfig(postgres.jdbcUrl, postgres.username, postgres.password)
    private val clock = Clock.fixed(Instant.parse("2026-12-11T12:00:00Z"), ZoneOffset.UTC)

    @AfterTest
    fun stop() = postgres.stop()

    @Test
    fun `MF time series import serves NFZ and local governments by quarter, skips an unchanged file and re-derives without requests`() = testApplication {
        val source = RecordedSourceClient.publicFinance()
        application { module(dbConfig, source, clock) }

        val run = startAndAwait(client, "public_finance")
        assertEquals("public_finance", run.source)
        assertEquals(emptyList(), run.errors)
        assertEquals(listOf(RecordedSourceClient.SERIES_LIST, RecordedSourceClient.SERIES_FILE), source.requested.toList())

        val response = client.get("/api/public-finance/entities/nfz")
        assertEquals(HttpStatusCode.OK, response.status)
        Contract.assertResponseMatches(client, "GET", "/api/public-finance/entities/nfz", response)
        val nfz = Json.decodeFromString<PublicFinanceEntity>(response.bodyAsText())
        assertEquals("NFZ", nfz.entity)
        assertEquals(RecordedSourceClient.SERIES_FILE, nfz.sourceUrl)
        assertEquals("Narodowy Fundusz Zdrowia", nfz.rows.first().subject)
        assertEquals(listOf("Przychody", "ze składek"), nfz.rows.take(2).map { it.item })
        // Quarters, not cumulative: the year is the sum of four (MF: NFZ 2025 revenue 213.7 bln zł, of which contributions 170.2 bln zł).
        assertEquals(213_660.15147, nfz.year("Przychody", 2025), 0.001)
        assertEquals(170_186.90389, nfz.year("ze składek", 2025), 0.001)
        assertEquals(QuarterValue(2009, 1, 14_596.384), nfz.rows.first().values.first())

        val jst = Json.decodeFromString<PublicFinanceEntity>(client.get("/api/public-finance/entities/JST").bodyAsText())
        assertEquals("mld zł", jst.rows.first().unit)
        assertEquals(173.452600683, jst.year("Podatek dochodowy od osób fizycznych", 2025), 0.000001)
        // "b.d." in the source is a missing quarter, not zero: development grants start later than the sheet.
        assertEquals(2008, jst.rows.first().values.first().year)
        assertEquals(true, jst.rows.single { it.item == "Dotacje rozwojowe" }.values.first().year > 2008)

        // The same file is not downloaded again; only the resource list is checked.
        source.requested.clear()
        assertEquals(emptyList(), startAndAwait(client, "public_finance").errors)
        assertEquals(listOf(RecordedSourceClient.SERIES_LIST), source.requested.toList())

        source.requested.clear()
        assertEquals(HttpStatusCode.Accepted, client.post("/api/import-runs?source=public_finance&rederive=true").status)
        awaitRun(client)
        assertEquals(emptyList(), source.requested.toList())
        assertEquals(nfz, Json.decodeFromString<PublicFinanceEntity>(client.get("/api/public-finance/entities/NFZ").bodyAsText()))
    }

    @Test
    fun `an unknown entity is 404 with a problem`() = testApplication {
        application { module(dbConfig, RecordedSourceClient.publicFinance(), clock) }
        startAndAwait(client, "public_finance")

        val response = client.get("/api/public-finance/entities/XYZ")

        assertEquals(HttpStatusCode.NotFound, response.status)
        Contract.assertResponseMatches(client, "GET", "/api/public-finance/entities/XYZ", response)
    }

    private fun PublicFinanceEntity.year(item: String, year: Int) =
        rows.single { it.item == item }.values.filter { it.year == year }.also { assertEquals(4, it.size) }.sumOf { it.value }

    private suspend fun startAndAwait(client: HttpClient, source: String): ImportRun {
        assertEquals(HttpStatusCode.Accepted, client.post("/api/import-runs?source=$source").status)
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
