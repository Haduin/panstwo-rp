package pl.panstworp.importbudget

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.slf4j.LoggerFactory
import pl.panstworp.domain.ConsumerPriceIndex
import pl.panstworp.importcore.RawFetcher
import pl.panstworp.importcore.SourceException
import pl.panstworp.importcore.recordOrNull
import pl.panstworp.importcore.str
import pl.panstworp.persistence.repositories.ImportRunRepository
import pl.panstworp.persistence.repositories.PriceIndexRepository
import pl.panstworp.persistence.repositories.RawResponseRepository
import java.math.BigDecimal

const val GUS_BDL = "gus-bdl"

/**
 * Wskaźnik cen towarów i usług konsumpcyjnych z GUS BDL w dwóch krokach (ADR-0001).
 * [fetch] zapisuje listę zmiennych kwartalnych (temat P4635, od 2026) i jedną odpowiedź z danymi: średnia roczna (zmienna 217230, temat P2955, do 2025)
 * i kwartały rok do roku. [derive] zapisuje szereg z najnowszej odpowiedzi.
 */
class ConsumerPriceImport(
    private val fetcher: RawFetcher,
    private val raw: RawResponseRepository,
    private val prices: PriceIndexRepository,
    private val runs: ImportRunRepository,
    private val baseUrl: String = "https://bdl.stat.gov.pl/api/v1",
) {
    // shortcut: dwa zapytania przy każdym przebiegu zamiast sprawdzania `lastUpdate`; BDL pozwala na 10 000 zapytań na 7 dni
    suspend fun fetch(runId: Long): Boolean = runs.recordOrNull(log, runId, "CPI (GUS BDL)") {
        val variables = fetcher.fetch(runId, GUS_BDL, VARIABLES, "$baseUrl/variables?subject-id=$QUARTERLY_SUBJECT&format=json&page-size=100")
            .requireJson("lista zmiennych")
        val ids = listOf(ANNUAL_VARIABLE) + quarterlyVariables(variables).keys
        fetcher.fetch(runId, GUS_BDL, DATA, "$baseUrl/data/by-unit/$POLAND?${ids.joinToString("&") { "var-id=$it" }}&format=json")
            .requireJson("dane CPI")
        true
    } ?: false

    /** Zapisuje szereg z najnowszych zapisanych odpowiedzi; zwraca liczbę wartości. */
    suspend fun derive(runId: Long?): Int {
        val stored = raw.latestJson(GUS_BDL, "").associateBy { it.resource }
        val data = stored[DATA] ?: return 0
        val variables = stored[VARIABLES] ?: return 0
        return runs.recordOrNull(log, runId, "CPI (GUS BDL)", prefix = "wyprowadzenie: ") {
            val values = parseConsumerPrices(Json.parseToJsonElement(variables.body), Json.parseToJsonElement(data.body))
            prices.replaceAll(values, data.id)
            log.info("CPI: {} wartości, lata {}–{}", values.size, values.first().year, values.last().year)
            values.size
        } ?: 0
    }

    companion object {
        private val log = LoggerFactory.getLogger(ConsumerPriceImport::class.java)
        const val VARIABLES = "variables/$QUARTERLY_SUBJECT"
        const val DATA = "cpi"
    }
}

/** Średnia roczna CPI, „ogółem”, poprzedni rok = 100 (COICOP 1999, dane do 2025). */
const val ANNUAL_VARIABLE = 217230

/** Temat BDL z kwartalnym CPI w COICOP 2018 (dane od 2026). */
const val QUARTERLY_SUBJECT = "P4635"

private const val POLAND = "000000000000"
private const val YEAR_ON_YEAR = "ogółem - analogiczny okres poprzedniego roku = 100"
private val QUARTER_NAME = Regex("""^([1-4]) kwartał$""")

/** Zmienne „ogółem, rok do roku” z listy tematu kwartalnego: id → kwartał. */
fun quarterlyVariables(list: JsonElement): Map<Int, Int> {
    val root = list.jsonObject
    val results = root.getValue("results").jsonArray.map { it.jsonObject }
    // lista ma jedną stronę (page-size=100); więcej zmiennych to zmiana tematu, którą trzeba obejrzeć
    if ((root["totalRecords"] as? JsonPrimitive)?.int != results.size) throw SourceException("lista zmiennych $QUARTERLY_SUBJECT ma więcej niż jedną stronę")
    return results.filter { it.str("n2") == YEAR_ON_YEAR }.associate { v ->
        val quarter = QUARTER_NAME.find(v.str("n1").orEmpty())?.groupValues?.get(1)?.toInt()
            ?: throw SourceException("zmienna ${v["id"]}: nieznany okres „${v.str("n1")}”")
        v.getValue("id").jsonPrimitive.int to quarter
    }.also { if (it.isEmpty()) throw SourceException("temat $QUARTERLY_SUBJECT nie ma zmiennych „$YEAR_ON_YEAR”") }
}

/**
 * Szereg CPI z odpowiedzi `data/by-unit` dla Polski: średnie roczne ([ANNUAL_VARIABLE]) i kwartały rok do roku (zmienne z [variables]).
 * Wartość z atrybutem innym niż 1 (np. brak danych) pomija.
 */
fun parseConsumerPrices(variables: JsonElement, data: JsonElement): List<ConsumerPriceIndex> {
    val quarters = quarterlyVariables(variables) + (ANNUAL_VARIABLE to 0)
    val values = data.jsonObject.getValue("results").jsonArray.map { it.jsonObject }.flatMap { result ->
        val id = result.getValue("id").jsonPrimitive.int
        val quarter = quarters[id] ?: throw SourceException("nieoczekiwana zmienna $id w danych CPI")
        result.getValue("values").jsonArray.map { it.jsonObject }
            .filter { (it["attrId"] as? JsonPrimitive)?.int == 1 }
            .map { ConsumerPriceIndex(it.getValue("year").jsonPrimitive.content.toInt(), quarter, BigDecimal(it.getValue("val").jsonPrimitive.content)) }
    }
    if (values.none { it.quarter == 0 }) throw SourceException("dane CPI bez średnich rocznych (zmienna $ANNUAL_VARIABLE)")
    return values.sortedWith(compareBy({ it.year }, { it.quarter }))
}
