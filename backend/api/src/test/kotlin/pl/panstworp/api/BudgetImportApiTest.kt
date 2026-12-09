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
import pl.panstworp.importbudget.TrezorImport
import pl.panstworp.persistence.DbConfig
import pl.panstworp.persistence.SCHEMA
import java.sql.DriverManager
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BudgetImportApiTest {
    private val postgres = PostgreSQLContainer("postgres:19").apply { start() }
    private val dbConfig get() = DbConfig(postgres.jdbcUrl, postgres.username, postgres.password)

    @AfterTest
    fun stop() = postgres.stop()

    @Test
    fun `manual Trezor import reads 2026 month by month until unpublished October and serves the state budget`() = testApplication {
        val source = RecordedSourceClient.trezor2026()
        lateinit var koin: Koin
        application {
            module(dbConfig, source)
            koin = getKoin()
        }

        val started = client.post("/api/import-runs?source=budget&year=2026")
        assertEquals(HttpStatusCode.Accepted, started.status)
        Contract.assertResponseMatches(client, "POST", "/api/import-runs", started)

        val run = awaitFinishedRun(client)
        assertEquals(emptyList(), run.errors, "204 za październik to nie błąd")
        assertEquals(RECORDED_ROWS, run.recordCount)
        assertTrue(source.requested.none { "miesiac=11" in it })

        val response = client.get("/api/budget/2026")
        assertEquals(HttpStatusCode.OK, response.status)
        Contract.assertResponseMatches(client, "GET", "/api/budget/2026", response)
        val budget = Json.decodeFromString<StateBudget>(response.bodyAsText())

        assertEquals(9, budget.latestMonth)
        assertEquals((1..9).toList(), budget.months.map { it.month })
        // Expected sums worked out from the recordings without the aggregate (zbiorczy) disposers' rows.
        val september = budget.summary
        assertAmounts(341_500_000_000.00, 365_912_304_514.35, september.revenue)
        assertAmounts(35_019_455.88, 20_866_671.80, september.expenditure)
        assertAmounts(341_464_980_544.12, 365_891_437_842.55, september.deficit)
        // Trezor has no plan before April 2026; January execution is cumulative from the start of the year.
        val january = budget.months.first()
        assertAmounts(0.0, 53_506_629_030.05, january.revenue)
        assertAmounts(0.0, 1_411_560.84, january.expenditure)
        // Self-check for every month: deficit = revenue − expenditure.
        budget.months.forEach {
            assertEquals(it.revenue.planAfterChanges - it.expenditure.planAfterChanges, it.deficit.planAfterChanges, 0.005)
            assertEquals(it.revenue.executed - it.expenditure.executed, it.deficit.executed, 0.005)
        }

        assertEquals(listOf("vat", "other"), budget.revenueBySource.map { it.code })
        assertEquals("Podatek od towarów i usług (VAT)", budget.revenueBySource[0].name)
        assertAmounts(341_500_000_000.00, 365_513_053_839.44, budget.revenueBySource[0].amounts)
        assertAmounts(0.0, 399_250_674.91, budget.revenueBySource[1].amounts)

        assertEquals(listOf("750" to "Administracja publiczna", "752" to "Obrona narodowa"), budget.expenditureByDivision.map { it.code to it.name })
        assertAmounts(35_014_455.88, 20_866_671.80, budget.expenditureByDivision[0].amounts)
        assertAmounts(5_000.00, 0.0, budget.expenditureByDivision[1].amounts)

        // Deriving again from stored raw responses gives the same budget without any source request.
        val requestsBefore = source.requested.size
        assertEquals(RECORDED_ROWS, koin.get<TrezorImport>().derive(null, 2026))
        assertEquals(requestsBefore, source.requested.size)
        assertEquals(budget, Json.decodeFromString<StateBudget>(client.get("/api/budget/2026").bodyAsText()))

        // The next import asks only for the dictionaries and the still unpublished October.
        source.requested.clear()
        client.post("/api/import-runs?source=budget&year=2026")
        assertEquals(0, awaitFinishedRun(client).recordCount)
        val reports = source.requested.filter { "sprawozdania" in it }
        assertEquals(2, reports.size)
        assertTrue(reports.all { "miesiac=10" in it })
    }

    @Test
    fun `every revenue source code is in the recorded Trezor dictionary for each year it is mapped, including the 2027 classification`() = testApplication {
        application { module(dbConfig, RecordedSourceClient.trezor2026()) }
        client.post("/api/import-runs?source=budget&year=2026")
        assertEquals(emptyList(), awaitFinishedRun(client).errors)

        // No HTTP route exposes the map, so it is checked against the stored dictionaries in SQL.
        DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { db ->
            db.schema = SCHEMA
            fun query(sql: String) = db.createStatement().executeQuery(sql).use { r ->
                buildList { while (r.next()) add((1..r.metaData.columnCount).joinToString(" ") { r.getString(it) }) }
            }
            val unmatched = query(
                """
                SELECT m.source, coalesce(m.chapter, m.paragraph), y
                FROM budget_revenue_source_map m, generate_series(m.year_from, coalesce(m.year_to, 2027)) y
                WHERE NOT EXISTS (SELECT 1
                                  FROM budget_classification c
                                  WHERE c.kind = CASE WHEN m.chapter IS NULL THEN 'paragraphs' ELSE 'chapters' END
                                    AND c.code = coalesce(m.chapter, m.paragraph)
                                    AND c.valid_from <= make_date(y, 1, 1)
                                    AND (c.valid_to IS NULL OR c.valid_to >= make_date(y, 12, 31))
                                    AND c.name ILIKE CASE m.source
                                                         WHEN 'vat' THEN '%towarów i usług%'
                                                         WHEN 'excise' THEN '%akcyzow%'
                                                         WHEN 'cit' THEN '%osób prawnych%'
                                                         ELSE '%osób fizycznych%' END)
                ORDER BY 1, 2, 3
                """
            )
            assertEquals(emptyList(), unmatched, "kod źródła dochodu bez pasującego wpisu w słowniku w danym roku")
            assertEquals(
                listOf("cit", "excise", "pit", "vat"),
                query("SELECT DISTINCT source FROM budget_revenue_source_map WHERE paragraph IS NOT NULL AND year_from >= 2027 ORDER BY 1"),
            )
        }
    }

    @Test
    fun `budget of a year without data is 404, matching the contract`() = testApplication {
        application { module(dbConfig, RecordedSourceClient(emptyMap())) }

        val response = client.get("/api/budget/2025")

        assertEquals(HttpStatusCode.NotFound, response.status)
        Contract.assertResponseMatches(client, "GET", "/api/budget/2025", response)
    }

    private fun assertAmounts(plan: Double, executed: Double, actual: BudgetAmounts) {
        assertEquals(plan, actual.planAfterChanges, 0.005, "plan po zmianach")
        assertEquals(executed, actual.executed, 0.005, "wykonanie")
    }

    private suspend fun awaitFinishedRun(client: HttpClient): ImportRun {
        repeat(100) {
            val run = Json.decodeFromString<List<ImportRun>>(client.get("/api/import-runs").bodyAsText()).first()
            if (run.finishedAt != null) return run
            delay(100)
        }
        error("import nie skończył się w 10 s")
    }
}

private const val RECORDED_ROWS = 713
