package pl.panstworp.api.routes

import io.github.smiley4.ktoropenapi.get
import io.ktor.http.HttpStatusCode
import io.ktor.server.plugins.NotFoundException
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import org.koin.ktor.ext.inject
import pl.panstworp.api.models.BudgetAmounts
import pl.panstworp.api.models.BudgetHistory
import pl.panstworp.api.models.BudgetLine
import pl.panstworp.api.models.JstTaxShare
import pl.panstworp.api.models.BudgetMonth
import pl.panstworp.api.models.BudgetTransfers
import pl.panstworp.api.models.BudgetYear
import pl.panstworp.api.models.Inflation
import pl.panstworp.api.models.InflationYear
import pl.panstworp.api.models.Problem
import pl.panstworp.api.models.StateBudget
import pl.panstworp.api.services.BudgetService

fun Route.budgetRoutes() {
    val budget by inject<BudgetService>()

    get("/api/budget/history", {
        operationId = "getBudgetHistory"
        tags = listOf("budget")
        summary = "Budżet państwa rok po roku: dochody, wydatki, deficyt, źródła dochodów i wydatki według działów (Trezor MF, Rb-27 i Rb-28)"
        description = "Kwoty w zł, nominalnie. Dla zamkniętego roku stan na koniec grudnia (wykonanie roczne), dla roku w toku najnowszy miesiąc " +
            "z oboma sprawozdaniami (`month` < 12). Plan to plan po zmianach. To dochody budżetu państwa: udziały samorządów w PIT i CIT są poza nim. " +
            "`inflation`: wskaźnik cen towarów i usług konsumpcyjnych (CPI, GUS BDL) rok do roku, do przeliczenia kwot na ceny stałe."
        response {
            code(HttpStatusCode.OK) {
                description = "Lata od najstarszego; pusta lista, gdy nic nie zaimportowano."
                body<BudgetHistory> { example("2025 i 2026") { value = EXAMPLE_HISTORY } }
            }
        }
    }) {
        call.respond(budget.history())
    }

    get("/api/budget/{year}", {
        operationId = "getStateBudget"
        tags = listOf("budget")
        summary = "Budżet państwa w roku: plan po zmianach i wykonanie narastająco (Trezor MF, Rb-27 i Rb-28)"
        description = "Kwoty w zł. Plan to plan po zmianach, a nie plan z ustawy budżetowej. Wykonanie jest częściowe: " +
            "do końca miesiąca `latestMonth`, najnowszego z oboma sprawozdaniami. Deficyt = dochody − wydatki (ujemny przy deficycie). " +
            "PIT i CIT to wpływy brutto, a udziały samorządów (`pit_jst_share`, `cit_jst_share`, ujemne) są osobnymi źródłami; " +
            "`jstTaxShares` rozbija je na szczeble samorządu."
        request {
            pathParameter<Int>("year") { description = "Rok budżetowy, np. 2026" }
        }
        response {
            code(HttpStatusCode.OK) {
                description = "Podsumowanie, przebieg miesięczny, dochody według źródeł, udziały samorządów w PIT i CIT oraz wydatki według działów."
                body<StateBudget> { example("2026, styczeń–wrzesień") { value = EXAMPLE_BUDGET } }
            }
            code(HttpStatusCode.NotFound) { description = "Brak zaimportowanych danych za ten rok."; body<Problem>() }
        }
    }) {
        val year = call.parameters["year"]
        call.respond(year?.toIntOrNull()?.let { budget.year(it) } ?: throw NotFoundException("Brak danych budżetu państwa za rok $year."))
    }

    get("/api/budget/{year}/transfers", {
        operationId = "getBudgetTransfers"
        tags = listOf("budget")
        summary = "Komu budżet państwa przekazuje pieniądze: FUS, KRUS, NFZ, samorządy (Trezor MF, Rb-28)"
        description = "Kwoty w zł, ujęcie kasowe, narastająco do końca miesiąca `month` (najnowszego z oboma sprawozdaniami). " +
            "Plan to plan po zmianach. Bez sprawozdań zbiorczych, więc kwoty się nie dublują. " +
            "To wypływ z budżetu, nie całe przychody odbiorców (np. NFZ żyje głównie ze składki zdrowotnej)."
        request {
            pathParameter<Int>("year") { description = "Rok budżetowy, np. 2026" }
        }
        response {
            code(HttpStatusCode.OK) {
                description = "Transfery według odbiorcy, od największego wykonania."
                body<BudgetTransfers> { example("2026, styczeń–wrzesień") { value = EXAMPLE_TRANSFERS } }
            }
            code(HttpStatusCode.NotFound) { description = "Brak zaimportowanych danych za ten rok."; body<Problem>() }
        }
    }) {
        val year = call.parameters["year"]
        call.respond(year?.toIntOrNull()?.let { budget.transfers(it) } ?: throw NotFoundException("Brak danych budżetu państwa za rok $year."))
    }
}

// Trezor, Rb-28 za I–IX 2026 (pobrane 2026-12-09).
private val EXAMPLE_TRANSFERS = BudgetTransfers(
    year = 2026,
    month = 9,
    transfers = listOf(
        BudgetLine("fus", "Fundusz Ubezpieczeń Społecznych (ZUS)", BudgetAmounts(85_752_553_000.0, 47_690_746_344.42)),
        BudgetLine("nfz", "Narodowy Fundusz Zdrowia", BudgetAmounts(33_600_000_000.0, 27_600_000_000.0)),
    ),
)

// Trezor, styczeń–wrzesień 2026 (pobrane 2026-12-05); sumy zgodne ze sprawozdaniem operatywnym MF za I–IX 2026.
private val EXAMPLE_SEPTEMBER = BudgetMonth(
    month = 9,
    revenue = BudgetAmounts(647_200_000_000.0, 438_818_836_230.0),
    expenditure = BudgetAmounts(918_940_000_000.0, 611_027_555_790.0),
    deficit = BudgetAmounts(-271_740_000_000.0, -172_208_719_560.0),
)

private val EXAMPLE_BUDGET = StateBudget(
    year = 2026,
    latestMonth = 9,
    summary = EXAMPLE_SEPTEMBER,
    months = listOf(EXAMPLE_SEPTEMBER),
    revenueBySource = listOf(
        BudgetLine("vat", "Podatek od towarów i usług (VAT)", BudgetAmounts(341_500_000_000.0, 244_086_456_720.0)),
        // PIT brutto 156,8 mld zł minus udziały samorządów 163,9 mld zł: w budżecie państwa zostaje −7,1 mld zł (plan 32,0 mld zł)
        BudgetLine("pit", "Podatek dochodowy od osób fizycznych (PIT)", BudgetAmounts(32_036_796_000.0, 156_814_096_870.04)),
        BudgetLine("pit_jst_share", "Udziały samorządów w PIT", BudgetAmounts(0.0, -163_945_204_167.0)),
    ),
    expenditureByDivision = listOf(
        BudgetLine("753", "Obowiązkowe ubezpieczenia społeczne", BudgetAmounts(190_971_660_176.0, 131_873_452_937.41)),
    ),
    jstTaxShares = listOf(
        JstTaxShare("pit", "municipalities", "Gminy", BudgetAmounts(0.0, -74_572_855_115.0)),
        JstTaxShare("pit", "cities_with_county_rights", "Miasta na prawach powiatu", BudgetAmounts(0.0, -61_629_739_127.0)),
    ),
)

// Trezor: grudzień 2015 (pobrane 2026-12-09, dział 753 2026-12-10; sumy zgodne ze sprawozdaniem z wykonania budżetu za 2015) i I–IX 2026.
private val EXAMPLE_HISTORY = BudgetHistory(
    years = listOf(
        BudgetYear(
            year = 2015,
            month = 12,
            totals = BudgetMonth(
                month = 12,
                revenue = BudgetAmounts(286_700_000_000.0, 289_136_706_217.55),
                expenditure = BudgetAmounts(336_680_000_000.0, 331_743_437_240.16),
                deficit = BudgetAmounts(-49_980_000_000.0, -42_606_731_022.61),
            ),
            revenueBySource = listOf(BudgetLine("vat", "Podatek od towarów i usług (VAT)", BudgetAmounts(121_301_000_000.0, 123_120_798_097.84))),
            expenditureByDivision = listOf(
                BudgetLine("753", "Obowiązkowe ubezpieczenia społeczne", BudgetAmounts(82_145_916_191.0, 82_050_409_261.72)),
            ),
        ),
        BudgetYear(
            year = 2026,
            month = 9,
            totals = EXAMPLE_SEPTEMBER,
            revenueBySource = EXAMPLE_BUDGET.revenueBySource,
            expenditureByDivision = EXAMPLE_BUDGET.expenditureByDivision,
        ),
    ),
    // GUS BDL, odpowiedź z 2026-12-16: 2025 średnia roczna, 2026 średnia I i II kw. (102,4 i 102,9)
    inflation = Inflation(
        sourceUrl = "https://bdl.stat.gov.pl/api/v1/data/by-unit/000000000000?var-id=217230&var-id=1753092&var-id=1753110&format=json",
        fetchedAt = "2026-12-16T03:10:00Z",
        years = listOf(InflationYear(2025, 103.6), InflationYear(2026, 102.65, 2)),
    ),
)
