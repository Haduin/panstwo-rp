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
import pl.panstworp.persistence.database.DatabaseConfig
import pl.panstworp.persistence.repositories.ParliamentRepository
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MpImportApiTest {
    private val postgres = PostgreSQLContainer("postgres:19").apply { start() }
    private val dbConfig get() = DatabaseConfig(postgres.jdbcUrl, postgres.username, postgres.password)

    @AfterTest
    fun stop() = postgres.stop()

    @Test
    fun `MP import stores MPs, clubs, full committees and every voting with roll-call votes, and fetches only new votings next time`() = testApplication {
        val source = RecordedSourceClient.sejm2026()
        lateinit var koin: Koin
        application {
            module(dbConfig, source)
            koin = getKoin()
        }

        val run = startAndAwait(client, "mps", 10)
        assertEquals(emptyList(), run.errors)
        assertEquals(499 + 4, run.recordCount)
        assertEquals(
            mapOf("mps" to 499L, "clubs" to 12L, "clubMembers" to 460L, "committees" to 40L, "committeeMembers" to 1051L, "votings" to 4L),
            koin.get<ParliamentRepository>().counts(10),
        )

        val response = client.get("/api/votings/10/67/63")
        assertEquals(HttpStatusCode.OK, response.status)
        Contract.assertResponseMatches(client, "GET", "/api/votings/{term}/{sitting}/{number}", response)
        val voting = Json.decodeFromString<VotingDetail>(response.bodyAsText())
        assertEquals(VotingDto(377, 59, 1), voting.result)
        assertEquals("głosowanie nad całością projektu.", voting.topic)
        assertEquals(460, voting.votes.size)
        // KO in the club of the moment of the vote, the biggest club first.
        assertEquals(ClubResultDto("KO", 148, 1, 0, 7, 0), voting.clubs.first())
        assertEquals(MpVoteDto(233, "Dorota Marek", "KO", VoteDto.YES), voting.votes.single { it.mpId == 233 })
        // Before the Sejm import no process stage points at this voting.
        assertEquals(false, voting.legislative)
        assertEquals(VotingMajorityDto.SIMPLE_MAJORITY to 60, voting.majority to voting.majorityVotes)
        assertEquals(emptyList(), voting.options)
        // Votes other than the majority of the present club members; KO and PiS mostly voted yes.
        assertTrue(OffClubVoteDto(70, "Robert Dowhan", "KO", VoteDto.NO, VoteDto.YES) in voting.offClub, voting.offClub.toString())
        assertTrue(OffClubVoteDto(151, "Mariusz Kałużny", "PiS", VoteDto.ABSTAIN, VoteDto.YES) in voting.offClub)
        assertTrue(voting.offClub.none { it.club == "niez." })

        val list = client.get("/api/votings/10")
        Contract.assertResponseMatches(client, "GET", "/api/votings/{term}", list)
        val page = Json.decodeFromString<VotingPage>(list.bodyAsText())
        assertEquals(4, page.total)
        assertEquals(listOf(67, 1), page.sittings)
        assertEquals(VotingSummaryDto(10, 67, 63, 3, voting.votedAt, VotingKindDto.ELECTRONIC, voting.title, voting.topic, voting.description, voting.result, 23, false), page.items.first())
        assertEquals(page.items.sortedByDescending { it.votedAt }, page.items)
        suspend fun count(query: String) = Json.decodeFromString<VotingPage>(client.get("/api/votings/10?$query").bodyAsText()).total
        assertEquals(listOf(1L, 3L, 1L, 0L), listOf(count("sitting=1"), count("sitting=67"), count("q=MARSZAŁKA"), count("legislative=true")))

        val onList = Json.decodeFromString<VotingDetail>(client.get("/api/votings/10/1/1").bodyAsText())
        assertEquals(VotingKindDto.ON_LIST, onList.kind)
        assertEquals(459, onList.clubs.sumOf { it.onList })
        assertEquals(listOf(VotingOptionDto(1, "HOŁOWNIA SZYMON", 265), VotingOptionDto(2, "WITEK ELŻBIETA", 193)), onList.options)

        val missing = client.get("/api/votings/10/67/999")
        assertEquals(HttpStatusCode.NotFound, missing.status)
        Contract.assertResponseMatches(client, "GET", "/api/votings/{term}/{sitting}/{number}", missing)

        // Second run: sitting lists and votings already stored, only the MP, club, committee and day lists are asked again.
        val before = source.requested.size
        assertEquals(emptyList(), startAndAwait(client, "mps", 10).errors)
        assertEquals(
            listOf("MP", "clubs", "committees", "votings").map { "https://api.sejm.gov.pl/sejm/term10/$it" },
            source.requested.drop(before),
        )

        // Re-deriving from stored copies gives the same data without requests.
        val requests = source.requested.size
        assertEquals(499 + 4, koin.get<pl.panstworp.importsejm.MpImport>().derive(null, 10, full = true))
        assertEquals(requests, source.requested.size)
        assertEquals(460, Json.decodeFromString<VotingDetail>(client.get("/api/votings/10/67/63").bodyAsText()).votes.size)
    }

    @Test
    fun `Sejm import links stages to the rapporteur and the voting, which becomes legislative, and reads sponsors of an MP bill`() = testApplication {
        val source = RecordedSourceClient.sejm2026()
        RecordedSourceClient.MP_BILLS.forEach { (url, path) -> source.record(url, path) }
        source.record(RecordedSourceClient.SEJM_LIST, RecordedSourceClient.MP_BILLS_LIST)
        application { module(dbConfig, source) }

        startAndAwait(client, "mps", 10)
        val run = startAndAwait(client, "sejm", 10)
        assertEquals(listOf("druk 223", "druk 258"), run.errors.map { it.key })

        val detail = Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/3136").bodyAsText())
        val stages = detail.stages.flatMap { listOf(it) + it.children }
        assertEquals(RapporteurDto(233, "Dorota Marek"), stages.first { it.type == "CommitteeReport" }.rapporteur)
        assertEquals(listOf(VotingKeyDto(66, 159), VotingKeyDto(67, 63)), stages.mapNotNull { it.votingKey })
        assertEquals(emptyList(), detail.sponsors)

        val voting = Json.decodeFromString<VotingDetail>(client.get("/api/votings/10/67/63").bodyAsText())
        assertEquals(true, voting.legislative)
        assertEquals(listOf("3136"), voting.processes.map { it.number })
        assertEquals(false, Json.decodeFromString<VotingDetail>(client.get("/api/votings/10/67/1").bodyAsText()).legislative)
        val legislative = Json.decodeFromString<VotingPage>(client.get("/api/votings/10?legislative=true").bodyAsText())
        // 67/50 is the final vote on print 3137
        assertEquals(listOf(67 to 63, 67 to 50), legislative.items.map { it.sitting to it.number })
        assertTrue(legislative.items.all { it.legislative })
        assertEquals(2, Json.decodeFromString<VotingPage>(client.get("/api/votings/10?legislative=false").bodyAsText()).total)

        val response = client.get("/api/processes/10/3416")
        Contract.assertResponseMatches(client, "GET", "/api/processes/{term}/{number}", response)
        val sponsors = Json.decodeFromString<ProcessDetail>(response.bodyAsText()).sponsors
        assertEquals(20, sponsors.size)
        assertEquals(listOf(SponsorDto("Anna Maria Żukowska", 460, true)), sponsors.filter { it.representative })
        assertTrue(sponsors.all { it.mpId != null }, sponsors.filter { it.mpId == null }.toString())
        assertTrue(SponsorDto("Agnieszka Dziemianowicz-Bąk", 76, false) in sponsors)

        // 2872: no 2872.pdf, the PDF is listed among print attachments under a name with the amendment.
        val amended = Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/2872").bodyAsText()).sponsors
        assertTrue(amended.size >= 8 && amended.any { it.representative }, amended.toString())

        // 611: two representatives, signatures over two pages of the print.
        val veto = Json.decodeFromString<ProcessDetail>(client.get("/api/processes/10/611").bodyAsText()).sponsors
        assertEquals(listOf("Dorota Łoboda", "Anna Maria Żukowska"), veto.filter { it.representative }.map { it.name })
        // Signed in 2024 before a change of surname; the API knows her today as Uznańska-Wiśniewska (id 425), so no guessing (#66).
        assertEquals(listOf(SponsorDto("Aleksandra Karolina Wiśniewska", null, false)), veto.filter { it.mpId == null })
    }

    @Test
    fun `term 9 is imported separately, with MP ids of its own`() = testApplication {
        lateinit var koin: Koin
        application {
            module(dbConfig, RecordedSourceClient.sejmTerm9())
            koin = getKoin()
        }

        val run = startAndAwait(client, "mps", 9)
        assertEquals(emptyList(), run.errors)
        assertEquals(
            mapOf("mps" to 475L, "clubs" to 10L, "clubMembers" to 459L, "committees" to 32L, "committeeMembers" to 898L, "votings" to 1L),
            koin.get<ParliamentRepository>().counts(9),
        )
        val voting = Json.decodeFromString<VotingDetail>(client.get("/api/votings/9/1/1").bodyAsText())
        assertEquals(VotingKindDto.ELECTRONIC, voting.kind)
        // the same person has id 174 in term 10
        assertEquals(MpVoteDto(169, "Władysław Kosiniak-Kamysz", voting.votes.single { it.mpId == 169 }.club, VoteDto.YES), voting.votes.single { it.mpId == 169 })
        assertEquals(HttpStatusCode.NotFound, client.get("/api/votings/10/1/1").status)
    }

    private suspend fun startAndAwait(client: HttpClient, source: String, term: Int): ImportRun {
        assertEquals(HttpStatusCode.Accepted, client.post("/api/import-runs?source=$source&term=$term&year=2026").status)
        repeat(300) {
            val run = Json.decodeFromString<List<ImportRun>>(client.get("/api/import-runs").bodyAsText()).first()
            if (run.finishedAt != null) return run
            delay(100)
        }
        error("import nie skończył się w 30 s")
    }
}
