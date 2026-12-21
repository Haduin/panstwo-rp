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
import pl.panstworp.importbudget.TrezorImport
import pl.panstworp.persistence.database.DatabaseConfig
import pl.panstworp.persistence.database.SCHEMA
import pl.panstworp.persistence.repositories.JstTaxShare
import pl.panstworp.persistence.repositories.PublicFinanceRepository
import java.math.BigDecimal
import java.sql.Connection
import java.sql.DriverManager
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BudgetImportApiTest {
    private val postgres = PostgreSQLContainer("postgres:19").apply { start() }
    private val dbConfig get() = DatabaseConfig(postgres.jdbcUrl, postgres.username, postgres.password)

    @AfterTest
    fun stop() = postgres.stop()

    @Test
    fun `manual Trezor import reads 2026 month by month until unpublished October and serves the state budget`() = testApplication {
        val source = RecordedSourceClient.trezor2026()
        lateinit var koin: Koin
        application {
            module(dbConfig, source, DURING_2026)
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
        assertAmounts(225_509_962_679.77, 164_538_607_369.70, september.expenditure)
        assertAmounts(115_990_037_320.23, 201_373_697_144.65, september.deficit)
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

        assertEquals(listOf("753", "758", "851", "010", "750", "752"), budget.expenditureByDivision.map { it.code })
        assertEquals("Obowiązkowe ubezpieczenia społeczne", budget.expenditureByDivision[0].name)
        assertAmounts(141_169_773_844.00, 95_310_858_483.33, budget.expenditureByDivision[0].amounts)
        // NFZ's row appears again in the Ministry of Health's aggregate report; counted once.
        assertAmounts(33_658_256_448.76, 27_644_754_598.17, budget.expenditureByDivision[2].amounts)
        assertAmounts(35_014_455.88, 20_866_671.80, budget.expenditureByDivision[4].amounts)
        assertAmounts(5_000.00, 0.0, budget.expenditureByDivision[5].amounts)

        val sources = client.get("/api/sources")
        Contract.assertResponseMatches(client, "GET", "/api/sources", sources)
        assertEquals(listOf("trezor"), Json.decodeFromString<List<SourceFetch>>(sources.bodyAsText()).map { it.source })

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
        application { module(dbConfig, RecordedSourceClient.trezor2026(), DURING_2026) }
        client.post("/api/import-runs?source=budget&year=2026")
        assertEquals(emptyList(), awaitFinishedRun(client).errors)

        // No HTTP route exposes the map, so it is checked against the stored dictionaries in SQL.
        connect().use { db ->
            val unmatched = db.query(
                """
                SELECT m.source, k.kind, k.code, y
                FROM budget_revenue_source_map m
                         CROSS JOIN generate_series(m.year_from, coalesce(m.year_to, 2027)) y
                         CROSS JOIN LATERAL (VALUES ('chapters', m.chapter), ('paragraphs', m.paragraph)) k (kind, code)
                WHERE k.code IS NOT NULL
                  AND NOT EXISTS (SELECT 1
                                  FROM budget_classification c
                                  WHERE c.kind = k.kind
                                    AND c.code = k.code
                                    AND c.valid_from <= make_date(y, 12, 31)
                                    AND (c.valid_to IS NULL OR c.valid_to >= make_date(y, 1, 1))
                                    AND c.name ILIKE CASE
                                                         WHEN m.source LIKE '%jst_share' AND k.kind = 'chapters' THEN 'Udziały%'
                                                         WHEN m.source = 'vat' THEN '%towarów i usług%'
                                                         WHEN m.source = 'excise' THEN '%akcyzow%'
                                                         WHEN m.source LIKE 'cit%' THEN '%osób prawnych%'
                                                         ELSE '%osób fizycznych%' END)
                ORDER BY 1, 2, 3, 4
                """
            )
            assertEquals(emptyList(), unmatched, "kod źródła dochodu bez pasującego wpisu w słowniku w danym roku")
        }
    }

    @Test
    fun `items with the 2027 paragraphs get the same revenue sources and local government shares as before`() = testApplication {
        lateinit var koin: Koin
        application {
            module(dbConfig, RecordedSourceClient.trezor2026(), DURING_2026)
            koin = getKoin()
        }
        client.post("/api/import-runs?source=budget&year=2026")
        assertEquals(emptyList(), awaitFinishedRun(client).errors)

        // Trezor has no 2027 reports yet, so the rows are made up: chapter, paragraph with the financing digit, amount.
        connect().use { db ->
            db.createStatement().executeUpdate(
                """
                INSERT INTO budget_item (report, year, month, disposer_id, aggregate, part, division, chapter, paragraph, plan, executed, raw_response_id)
                SELECT 'rb27', 2027, 3, 1, false, '77', '756', t.chapter, t.paragraph, 0, t.executed, (SELECT min(id) FROM raw_response)
                FROM (VALUES ('75652', '1010', 100), ('75610', '1060', 50), ('75603', '1200', 40), ('75601', '1100', 80),
                             ('75621', '1190', -30), ('75634', '1190', -1), ('75640', '1220', -10),
                             ('75601', '1180', 2), ('75652', '0140', 3)) t (chapter, paragraph, executed)
                """
            )
            assertEquals(
                listOf("cit 40.00", "cit_jst_share -10.00", "excise 50.00", "other 5.00", "pit 80.00", "pit_jst_share -31.00", "vat 100.00"),
                db.query("SELECT source, executed FROM budget_revenue_by_source WHERE year = 2027 ORDER BY source"),
                "odsetki (118) i wygasły paragraf 014 to inne dochody",
            )
            assertEquals(
                listOf("cit cities_with_county_rights -10.00", "pit metropolitan_union -1.00", "pit municipalities -30.00"),
                db.query("SELECT tax, level, executed FROM budget_jst_tax_share WHERE year = 2027 ORDER BY tax, level"),
            )
        }
        // The self-check against the MF series leaves the metropolitan union out.
        assertEquals(
            listOf(JstTaxShare(2027, 3, "cit", BigDecimal("-10.00")), JstTaxShare(2027, 3, "pit", BigDecimal("-30.00"))),
            koin.get<PublicFinanceRepository>().stateBudgetJstTaxShares().filter { it.year == 2027 },
        )
    }

    @Test
    fun `budget transfers list what the state budget pays to FUS, KRUS, NFZ and local governments in the latest month`() = testApplication {
        application { module(dbConfig, RecordedSourceClient.trezor2026(), DURING_2026) }
        client.post("/api/import-runs?source=budget&year=2026")
        awaitFinishedRun(client)

        val response = client.get("/api/budget/2026/transfers")

        assertEquals(HttpStatusCode.OK, response.status)
        Contract.assertResponseMatches(client, "GET", "/api/budget/2026/transfers", response)
        val transfers = Json.decodeFromString<BudgetTransfers>(response.bodyAsText())
        assertEquals(9, transfers.month)
        assertEquals(
            listOf("fus", "jst_subsidy", "nfz", "commissioned_benefits", "fer", "jst_grants"),
            transfers.transfers.map { it.code },
        )
        val byCode = transfers.transfers.associateBy { it.code }
        // Amounts as in Trezor Rb-28 I–IX 2026; NFZ once despite the aggregate report, without § 2840.
        assertEquals("Narodowy Fundusz Zdrowia", byCode.getValue("nfz").name)
        assertAmounts(33_600_000_000.00, 27_600_000_000.00, byCode.getValue("nfz").amounts)
        assertAmounts(85_752_553_000.00, 47_690_746_344.42, byCode.getValue("fus").amounts)
        assertAmounts(27_555_271_844.00, 20_599_276_009.31, byCode.getValue("fer").amounts)
        assertAmounts(27_861_949_000.00, 27_020_836_129.60, byCode.getValue("commissioned_benefits").amounts)
        assertAmounts(50_489_397_000.00, 41_404_613_895.28, byCode.getValue("jst_subsidy").amounts)
        assertAmounts(157_515_931.13, 157_513_721.12, byCode.getValue("jst_grants").amounts)
    }

    @Test
    fun `closed years import only December and the history lists them before the year in progress, with consistent sums`() = testApplication {
        val source = RecordedSourceClient.trezorClosedYearsAnd2026()
        application { module(dbConfig, source, DURING_2026) }

        assertEquals(BudgetHistory(emptyList()), Json.decodeFromString<BudgetHistory>(client.get("/api/budget/history").bodyAsText()))

        client.post("/api/import-runs?source=budget&year=2025")
        assertEquals(emptyList(), awaitFinishedRun(client).errors)
        val reports = source.requested.filter { "sprawozdania" in it }
        assertEquals(2, reports.size, "zamknięty rok: tylko grudzień Rb-27 i Rb-28")
        assertTrue(reports.all { "rok=2025&miesiac=12" in it })
        client.post("/api/import-runs?source=budget&year=2015")
        assertEquals(emptyList(), awaitFinishedRun(client).errors)
        client.post("/api/import-runs?source=budget&year=2026")
        awaitFinishedRun(client)

        val response = client.get("/api/budget/history")
        assertEquals(HttpStatusCode.OK, response.status)
        Contract.assertResponseMatches(client, "GET", "/api/budget/history", response)
        val history = Json.decodeFromString<BudgetHistory>(response.bodyAsText())

        assertEquals(listOf(2015 to 12, 2025 to 12, 2026 to 9), history.years.map { it.year to it.month })
        // Self-check for every year: divisions add up to expenditure, sources to revenue, and deficit = revenue − expenditure.
        for (year in history.years) {
            val t = year.totals
            assertAmounts(t.expenditure.planAfterChanges, t.expenditure.executed, year.expenditureByDivision.sum(), "${year.year}: suma działów")
            assertAmounts(t.revenue.planAfterChanges, t.revenue.executed, year.revenueBySource.sum(), "${year.year}: suma źródeł")
            assertAmounts(
                t.revenue.planAfterChanges - t.expenditure.planAfterChanges,
                t.revenue.executed - t.expenditure.executed,
                t.deficit,
                "${year.year}: deficyt",
            )
        }
        // 2015, older layout: sums of the recorded rows (revenue: two rows each from divisions 751 and 755; expenditure: three from 751, two from 755).
        val oldest = history.years[0]
        assertAmounts(1_700_000.00, 1_880_650.06, oldest.totals.revenue)
        assertAmounts(1_451_359.00, 1_451_252.19, oldest.totals.expenditure)
        assertEquals(listOf("755", "751"), oldest.expenditureByDivision.map { it.code })
        assertEquals("Wymiar sprawiedliwości", oldest.expenditureByDivision[0].name)
        assertAmounts(384_057.00, 384_037.72, oldest.expenditureByDivision[1].amounts)
        // Sums of the recorded December 2025 rows: revenue = four rows of disposer 39076 (chapter 85132) plus six PIT/CIT rows
        // of the tax disposers (27656, 30411); expenditure includes the 184,000 zł of non-expiring spending (`wydatki_wygasle`),
        // as in the MF annual report.
        val closed = history.years[1]
        assertAmounts(31_735_657_000.00, 127_853_686_301.69, closed.totals.revenue)
        assertAmounts(4_477_129.00, 4_475_653.37, closed.totals.expenditure)
        assertAmounts(31_731_179_871.00, 127_849_210_648.32, closed.totals.deficit)
        // PIT and CIT are gross receipts; the local governments' shares (chapters 75621, 75622, 75640) are separate, negative sources.
        val sources = closed.revenueBySource.associateBy { it.code }
        assertEquals(setOf("pit", "cit", "pit_jst_share", "cit_jst_share", "other"), sources.keys)
        assertAmounts(31_735_610_000.00, 130_562_192_891.31, sources.getValue("pit").amounts)
        assertAmounts(0.0, -79_593_251_436.99, sources.getValue("pit_jst_share").amounts)
        assertAmounts(0.0, 89_379_713_645.39, sources.getValue("cit").amounts)
        assertAmounts(0.0, -12_495_035_731.38, sources.getValue("cit_jst_share").amounts)
        assertEquals("Udziały samorządów w PIT", sources.getValue("pit_jst_share").name)
        // The year's budget splits the shares by tier of local government, most negative first, PIT before CIT.
        val shares = Json.decodeFromString<StateBudget>(client.get("/api/budget/2025").bodyAsText()).jstTaxShares
        assertEquals(
            listOf("pit" to "municipalities", "cit" to "cities_with_county_rights", "cit" to "counties"),
            shares.map { it.tax to it.level },
        )
        assertAmounts(0.0, -9_030_041_099.00, shares[1].amounts)
        assertEquals("Miasta na prawach powiatu", shares[1].name)
        // The year in progress matches its own budget summary.
        val current = Json.decodeFromString<StateBudget>(client.get("/api/budget/2026").bodyAsText())
        assertEquals(current.summary, history.years[2].totals)
        assertEquals(current.revenueBySource, history.years[2].revenueBySource)
        assertEquals(current.expenditureByDivision, history.years[2].expenditureByDivision)
    }

    @Test
    fun `budget of a year without data is 404, matching the contract`() = testApplication {
        application { module(dbConfig, RecordedSourceClient(emptyMap())) }

        val response = client.get("/api/budget/2025")
        assertEquals(HttpStatusCode.NotFound, response.status)
        Contract.assertResponseMatches(client, "GET", "/api/budget/2025", response)

        val transfers = client.get("/api/budget/2025/transfers")
        assertEquals(HttpStatusCode.NotFound, transfers.status)
        Contract.assertResponseMatches(client, "GET", "/api/budget/2025/transfers", transfers)
    }

    private fun connect() = DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).also { it.schema = SCHEMA }

    private fun Connection.query(sql: String) = createStatement().executeQuery(sql).use { r ->
        buildList { while (r.next()) add((1..r.metaData.columnCount).joinToString(" ") { r.getString(it) }) }
    }

    private fun assertAmounts(plan: Double, executed: Double, actual: BudgetAmounts, what: String = "") {
        assertEquals(plan, actual.planAfterChanges, 0.005, "$what plan po zmianach")
        assertEquals(executed, actual.executed, 0.005, "$what wykonanie")
    }

    private fun List<BudgetLine>.sum() = BudgetAmounts(sumOf { it.amounts.planAfterChanges }, sumOf { it.amounts.executed })

    private suspend fun awaitFinishedRun(client: HttpClient): ImportRun {
        repeat(100) {
            val run = Json.decodeFromString<List<ImportRun>>(client.get("/api/import-runs").bodyAsText()).first()
            if (run.finishedAt != null) return run
            delay(100)
        }
        error("import nie skończył się w 10 s")
    }
}

private const val RECORDED_ROWS = 721

// 2026 is the year in progress: the import walks its months instead of taking only December.
private val DURING_2026 = Clock.fixed(Instant.parse("2026-12-05T12:00:00Z"), ZoneOffset.UTC)
