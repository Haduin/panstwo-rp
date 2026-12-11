package pl.panstworp.api

import pl.panstworp.api.models.*
import pl.panstworp.api.services.NightlyImport
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.ktor.ext.getKoin
import org.testcontainers.postgresql.PostgreSQLContainer
import pl.panstworp.persistence.database.DatabaseConfig
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ScheduledImportApiTest {
    private val postgres = PostgreSQLContainer("postgres:19").apply { start() }
    private val dbConfig get() = DatabaseConfig(postgres.jdbcUrl, postgres.username, postgres.password)

    @AfterTest
    fun stop() = postgres.stop()

    @Test
    fun `a second Sejm import fetches only the process whose changeDate changed, and ELI only acts it has not stored or laws not yet in force`() = testApplication {
        val source = RecordedSourceClient.sejm2026()
        application { module(dbConfig, source, Clock.fixed(Instant.parse("2026-12-05T12:00:00Z"), ZoneOffset.UTC)) }
        client.post("/api/import-runs?source=sejm&term=10&year=2026")
        awaitFinishedRun(client)
        client.post("/api/import-runs?source=eli&term=10")
        awaitFinishedRun(client)
        val law = client.get("/api/processes/10/3136").bodyAsText()
        assertEquals("DU/2026/1540", Json.decodeFromString<ProcessDetail>(law).publication?.eli)

        source.requested.clear()
        source.record(RecordedSourceClient.SEJM_LIST, "sejm/processes-term10-3245-changed.json")
        client.post("/api/import-runs?source=sejm&term=10&year=2026")
        val run = awaitFinishedRun(client)
        assertEquals("sejm", run.source)
        // 223 and 258 failed last time, so they have no stored copy and are tried again.
        assertEquals(listOf("druk 223", "druk 258"), run.errors.map { it.key })
        assertEquals(
            listOf("3245", "223", "258").sorted(),
            source.requested.filter { "/processes/" in it }.map { it.substringAfterLast('/') }.sorted(),
        )
        // Prints, bill texts and OSR PDFs are already stored.
        assertTrue(source.requested.none { "/prints/" in it }, source.requested.toString())

        source.requested.clear()
        client.post("/api/import-runs?source=eli&term=10")
        assertEquals("eli", awaitFinishedRun(client).source)
        // Both laws enter into force on 2027-01-01, so only their own acts are asked again; amended acts are cached.
        assertEquals(
            listOf("https://api.sejm.gov.pl/eli/acts/DU/2026/1540", "https://api.sejm.gov.pl/eli/acts/DU/2026/1585"),
            source.requested.sorted(),
        )
        assertEquals(law, client.get("/api/processes/10/3136").bodyAsText())
    }

    @Test
    fun `an OSR PDF or bill text that failed to download is fetched on the next run although the process did not change`() = testApplication {
        val pdf = "https://api.sejm.gov.pl/sejm/term10/prints/3136/3136.pdf"
        val docx = "https://api.sejm.gov.pl/sejm/term10/prints/3245/3245-ustawa.docx"
        val source = RecordedSourceClient.sejm2026().apply { forget(pdf); forget(docx) }
        application { module(dbConfig, source) }
        client.post("/api/import-runs?source=sejm&term=10&year=2026")
        assertEquals(listOf("druk 223", "druk 258", "druk 3136", "druk 3245"), awaitFinishedRun(client).errors.map { it.key }.sorted())
        assertEquals(OsrStatusDto.NO_OSR, Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/3136").bodyAsText()).osr.status)

        source.record(pdf, "sejm/print-term10-3136.pdf")
        source.record(docx, "sejm/print-term10-3245-ustawa.docx")
        source.requested.clear()
        client.post("/api/import-runs?source=sejm&term=10&year=2026")
        assertEquals(listOf("druk 223", "druk 258"), awaitFinishedRun(client).errors.map { it.key })
        assertTrue(pdf in source.requested && docx in source.requested, source.requested.toString())
        // The print JSON of 3245 is already stored, so only the DOCX is fetched again.
        assertTrue(source.requested.none { it.endsWith("/prints/3245") })
        assertEquals(OsrStatusDto.AVAILABLE, Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/3136").bodyAsText()).osr.status)
        client.post("/api/import-runs?source=eli&term=10")
        awaitFinishedRun(client)
        assertEquals(1, Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/3245").bodyAsText()).citedActs.size)
    }

    @Test
    fun `nothing is imported at startup, full import, re-derivation without requests and the nightly run show in the run list`() = testApplication {
        val source = RecordedSourceClient.all2026()
        lateinit var koin: Koin
        application {
            module(dbConfig, source, Clock.fixed(Instant.parse("2026-12-05T12:00:00Z"), ZoneOffset.UTC))
            koin = getKoin()
        }
        assertEquals("[]", client.get("/api/import-runs").bodyAsText())
        assertEquals(emptyList(), source.requested)

        val started = client.post("/api/import-runs?source=all&term=10&year=2026")
        assertEquals(HttpStatusCode.Accepted, started.status)
        Contract.assertResponseMatches(client, "POST", "/api/import-runs", started)
        val full = awaitFinishedRun(client)
        assertEquals("all" to "manual", full.source to full.mode)
        assertEquals(listOf("druk 223", "druk 258"), full.errors.map { it.key })
        val law = client.get("/api/processes/10/3136").bodyAsText()
        val project = client.get("/api/processes/10/3245").bodyAsText()
        val budget = client.get("/api/budget/2026").bodyAsText()
        assertEquals("DU/2026/1540", Json.decodeFromString<ProcessDetail>(law).publication?.eli)
        assertEquals(OsrStatusDto.AVAILABLE, Json.decodeFromString<ProcessDetail>(law).osr.status)
        assertEquals(1, Json.decodeFromString<ProcessDetail>(project).citedActs.size)

        // Re-deriving every source from stored raw responses: same result, zero requests (ADR-0001).
        val requestsBefore = source.requested.size
        client.post("/api/import-runs?source=all&term=10&year=2026&rederive=true")
        val rederived = awaitFinishedRun(client)
        assertEquals("all" to "rederive", rederived.source to rederived.mode)
        assertEquals(emptyList(), rederived.errors)
        assertEquals(requestsBefore, source.requested.size)
        assertEquals(law, client.get("/api/processes/10/3136").bodyAsText())
        assertEquals(project, client.get("/api/processes/10/3245").bodyAsText())
        assertEquals(budget, client.get("/api/budget/2026").bodyAsText())

        // The scheduler waits until 03:00 Warsaw time (02:00 UTC in December), then starts a full nightly import.
        val sleeps = mutableListOf<Duration>()
        assertFailsWith<CancellationException> {
            koin.get<NightlyImport>().run { sleeps += it; if (sleeps.size > 1) throw CancellationException("koniec testu") }
        }
        assertEquals(Duration.ofHours(14), sleeps.first())
        val nightly = awaitFinishedRun(client)
        assertEquals("all" to "nightly", nightly.source to nightly.mode)
        val runs = Json.decodeFromString<List<ImportRun>>(client.get("/api/import-runs").bodyAsText())
        assertEquals(listOf("nightly", "rederive", "manual"), runs.map { it.mode })
    }

    @Test
    fun `a law's own ELI act is fetched again until it lists amended acts and is in force, referenced acts stay cached`() = testApplication {
        val law = "https://api.sejm.gov.pl/eli/acts/DU/2026/1540"
        val source = RecordedSourceClient.sejm2026().apply { record(law, "eli/act-DU-2026-1540-before-references.json") }
        application { module(dbConfig, source, Clock.fixed(Instant.parse("2027-06-01T12:00:00Z"), ZoneOffset.UTC)) }
        client.post("/api/import-runs?source=sejm&term=10&year=2026")
        awaitFinishedRun(client)
        client.post("/api/import-runs?source=eli&term=10")
        awaitFinishedRun(client)
        assertEquals(emptyList(), Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/3136").bodyAsText()).amendedActs)

        // ELI added "Akty zmienione" after publication.
        source.record(law, "eli/act-DU-2026-1540.json")
        source.requested.clear()
        client.post("/api/import-runs?source=eli&term=10")
        assertEquals(emptyList(), awaitFinishedRun(client).errors)
        assertEquals(
            listOf("DU/2004/2135", "DU/2009/11"),
            Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/3136").bodyAsText()).amendedActs.map { it.act.eli },
        )
        assertEquals(listOf(law, "https://api.sejm.gov.pl/eli/acts/DU/2009/11", "https://api.sejm.gov.pl/eli/acts/DU/2004/2135").sorted(), source.requested.sorted())

        // In force with its amended acts: nothing is fetched any more.
        source.requested.clear()
        client.post("/api/import-runs?source=eli&term=10")
        awaitFinishedRun(client)
        assertEquals(emptyList(), source.requested)
    }

    @Test
    fun `the nightly run after New Year still imports the configured year, not the year of the clock`() = testApplication {
        val source = RecordedSourceClient.all2026()
        lateinit var koin: Koin
        application {
            module(dbConfig, source, Clock.fixed(Instant.parse("2026-12-31T12:00:00Z"), ZoneOffset.UTC))
            koin = getKoin()
        }
        startApplication()
        assertFailsWith<CancellationException> {
            var sleeps = 0
            koin.get<NightlyImport>().run { if (++sleeps > 1) throw CancellationException("koniec testu") }
        }
        assertEquals("all" to "nightly", awaitFinishedRun(client).let { it.source to it.mode })
        assertTrue(source.requested.any { "rok=2026" in it })
        assertTrue(source.requested.none { "rok=2027" in it }, source.requested.toString())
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
