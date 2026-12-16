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
import java.time.ZoneId
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GovernmentImportApiTest {
    private val postgres = PostgreSQLContainer("postgres:19").apply { start() }
    private val dbConfig get() = DatabaseConfig(postgres.jdbcUrl, postgres.username, postgres.password)
    private val clock = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneId.of("Europe/Warsaw"))

    @AfterTest
    fun stop() = postgres.stop()

    @Test
    fun `government import rebuilds ministers from the President's decisions, names the minister of a government bill and next time asks only about the current year`() = testApplication {
        val source = RecordedSourceClient.government2026()
        application { module(dbConfig, source, clock) }

        // nagrania Sejmu mają dwa zamierzone błędy (druki 223 i 258), tu nieistotne
        startAndAwait(client, "sejm")
        val run = startAndAwait(client, "government")
        assertEquals(emptyList(), run.errors)
        // the order decision on both search pages is not fetched
        assertEquals(listOf("MP/2025/689", "MP/2025/690", "MP/2026/1165"), source.requested.filter { it.endsWith("text.pdf") }.map { it.substringAfter("/eli/acts/").removeSuffix("/text.pdf") }.sorted())

        // 3136 was filed on 2026-09-24: the Minister of Finance and Economy since the reshuffle of 24 July 2025
        val response = client.get("/api/processes/10/3136")
        Contract.assertResponseMatches(client, "GET", "/api/processes/{term}/{number}", response)
        assertEquals(
            listOf(GovernmentRepresentativeDto("Minister Finansów i Gospodarki", "Andrzej Domański", "MP/2025/690")),
            Json.decodeFromString<ProcessDetail>(response.bodyAsText()).representatives,
        )
        // the composition lists the current minister with the decision that appointed him
        val ministers = client.get("/api/government/ministers")
        Contract.assertResponseMatches(client, "GET", "/api/government/ministers", ministers)
        val roles = Json.decodeFromString<List<MinisterRoleDto>>(ministers.bodyAsText())
        assertEquals(MinisterRoleDto("Minister Finansów i Gospodarki", "Andrzej Domański", "2025-07-24", null, "MP/2025/690"), roles.single { it.office == "Minister Finansów i Gospodarki" })
        // current offices first, then ended ones
        assertEquals(roles.sortedBy { it.endedOn != null }, roles)
        // every ended office points at the decision that ended it
        assertEquals(emptyList(), roles.filter { it.endedOn != null && it.endSource == null })

        // a bill by MPs has no government representative
        assertEquals(emptyList(), Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/611").bodyAsText()).representatives)

        // closed years were searched after their end and stored PDFs do not change: only the current year is asked again
        val before = source.requested.size
        assertEquals(emptyList(), startAndAwait(client, "government").errors)
        assertEquals(
            listOf("https://api.sejm.gov.pl/eli/acts/search?publisher=MP&year=2026&title=Postanowienie%20Prezydenta&limit=500&offset=0"),
            source.requested.drop(before),
        )
    }

    private suspend fun startAndAwait(client: HttpClient, source: String): ImportRun {
        val previous = Json.decodeFromString<List<ImportRun>>(client.get("/api/import-runs").bodyAsText()).firstOrNull()?.id
        assertEquals(HttpStatusCode.Accepted, client.post("/api/import-runs?source=$source&term=10&year=2026").status)
        repeat(300) {
            val run = Json.decodeFromString<List<ImportRun>>(client.get("/api/import-runs").bodyAsText()).first()
            if (run.id != previous && run.finishedAt != null) return run
            delay(100)
        }
        error("import nie skończył się w 30 s")
    }
}
