package pl.panstworp.importbudget

import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.apache.poi.ss.usermodel.Cell
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.slf4j.LoggerFactory
import pl.panstworp.domain.PublicFinanceValue
import pl.panstworp.importcore.RawFetcher
import pl.panstworp.importcore.SourceException
import pl.panstworp.importcore.recordOrNull
import pl.panstworp.importcore.str
import pl.panstworp.persistence.repositories.ImportRunRepository
import pl.panstworp.persistence.repositories.JstTaxShare
import pl.panstworp.persistence.repositories.PublicFinanceRepository
import pl.panstworp.persistence.repositories.RawResponseRepository
import java.math.BigDecimal
import java.math.RoundingMode

const val MF_SERIES = "mf-series"

/**
 * Szeregi czasowe MF „Finanse publiczne” (dane.gov.pl, zbiór 4315) w dwóch krokach (ADR-0001):
 * [fetch] zapisuje listę zasobów zbioru i nowy plik XLSX, [derive] wyprowadza z najnowszego zapisanego pliku wartości kwartalne
 * i sprawdza udziały JST w PIT i CIT z budżetem państwa (Rb-27).
 */
class PublicFinanceSeriesImport(
    private val fetcher: RawFetcher,
    private val raw: RawResponseRepository,
    private val series: PublicFinanceRepository,
    private val runs: ImportRunRepository,
    private val baseUrl: String = "https://api.dane.gov.pl/1.4",
) {
    /** Pobiera plik, gdy MF opublikował nowy (inna `data_date` albo inny zasób); true, gdy pobrano nowy. */
    suspend fun fetch(runId: Long): Boolean = runs.recordOrNull(log, runId, "szeregi MF (zbiór $DATASET)") {
        val list = fetcher.fetch(runId, MF_SERIES, "dataset/$DATASET/resources", "$baseUrl/datasets/$DATASET/resources?sort=-data_date&per_page=10")
            .requireJson("lista zasobów").jsonObject
        // MF podmienia plik przy każdej publikacji: nowy zasób z nowym adresem i datą danych
        val resource = list.getValue("data").jsonArray.map { it.jsonObject }
            .firstOrNull { it["attributes"]?.jsonObject?.str("format") == "xlsx" }
            ?: throw SourceException("zbiór $DATASET nie ma pliku XLSX")
        val attributes = resource.getValue("attributes").jsonObject
        val name = fileResource(attributes.str("data_date") ?: throw SourceException("zasób bez data_date"), resource.str("id") ?: "?")
        if (raw.latestBytes(MF_SERIES, name)?.body?.isZip() == true) return@recordOrNull false
        val file = fetcher.fetch(runId, MF_SERIES, name, attributes.str("link") ?: throw SourceException("zasób bez adresu pliku"))
        if (!file.body.isZip()) throw SourceException("plik nie jest arkuszem XLSX: ${file.body.decodeToString().take(80)}")
        log.info("{}: pobrano nowy plik", name)
        true
    } ?: false

    /** Wyprowadza szeregi z najnowszego zapisanego pliku; zwraca liczbę wartości. */
    suspend fun derive(runId: Long?): Int {
        val file = raw.latestFiles(MF_SERIES, "series/").maxByOrNull { it.resource } ?: return 0
        return runs.recordOrNull(log, runId, "szeregi MF ${file.resource}", prefix = "wyprowadzenie: ") {
            val values = parseSeries(file.body)
            series.replaceAll(values, file.id)
            log.info("{}: {} wartości z arkuszy {}", file.resource, values.size, values.map { it.entity }.distinct())
            checkJstShares(values, series.stateBudgetJstTaxShares())
            values.size
        } ?: 0
    }

    /** Samokontrola: rozbieżność tylko w logu, bo dotyczy mapowania rozdziałów budżetu, a nie danych tego pliku. */
    private fun checkJstShares(values: List<PublicFinanceValue>, budget: List<JstTaxShare>) {
        val mismatches = jstShareMismatches(values, budget)
        if (mismatches == null) {
            log.warn("Samokontrola udziałów JST pominięta: arkusz JST nie ma pozycji PIT i CIT")
            return
        }
        mismatches.forEach {
            log.warn(
                "Udziały JST w {} {}/{}: Rb-27 budżetu państwa {} zł, szeregi MF {} zł (różnica ponad {} zł); sprawdzić rozdziały udziałów w Rb-27",
                it.tax.uppercase(), it.month, it.year, it.stateBudget.toPlainString(), it.series.toPlainString(), SHARE_TOLERANCE.toPlainString(),
            )
        }
        log.info("Samokontrola udziałów JST: {} okresów, rozbieżnych {}", budget.size, mismatches.size)
    }

    companion object {
        private val log = LoggerFactory.getLogger(PublicFinanceSeriesImport::class.java)
        const val DATASET = 4315
        fun fileResource(dataDate: String, resourceId: String) = "series/$dataDate/$resourceId"
    }
}

/** Rozbieżność udziałów JST: [stateBudget] przekazane według Rb-27, [series] otrzymane według szeregów MF; oba w zł, dodatnie. */
data class JstShareMismatch(val year: Int, val month: Int, val tax: String, val stateBudget: BigDecimal, val series: BigDecimal)

/** Szeregi są w mld zł, więc porównujemy z dokładnością do 0,1 mld zł. */
val SHARE_TOLERANCE: BigDecimal = BigDecimal("100000000")

private val SHARE_ITEMS = mapOf("Podatek dochodowy od osób fizycznych" to "pit", "Podatek dochodowy od osób prawnych" to "cit")
private val UNITS = mapOf("mld zł" to BigDecimal("1000000000"), "mln zł" to BigDecimal("1000000"))

/**
 * Porównuje udziały JST w PIT i CIT z Rb-27 budżetu państwa (narastająco do końca miesiąca) z sumą kwartałów arkusza JST;
 * okres bez kompletu kwartałów w szeregach pomija. null, gdy arkusz JST nie ma pozycji udziałów.
 */
fun jstShareMismatches(values: List<PublicFinanceValue>, budget: List<JstTaxShare>): List<JstShareMismatch>? {
    val shares = values.filter { it.entity == "JST" && it.item in SHARE_ITEMS }
    if (shares.map { it.item }.toSet() != SHARE_ITEMS.keys) return null
    val byTaxYear = shares.groupBy { SHARE_ITEMS.getValue(it.item) to it.year }
    return budget.mapNotNull { b ->
        val quarters = byTaxYear[b.tax to b.year].orEmpty().filter { it.quarter <= b.month / 3 }
        if (quarters.size != b.month / 3) return@mapNotNull null
        val received = quarters.sumOf { it.value * (UNITS[it.unit] ?: error("nieznana jednostka ${it.unit}")) }
        val paid = b.executed.negate() // w Rb-27 udziały pomniejszają dochody budżetu państwa
        JstShareMismatch(b.year, b.month, b.tax, paid, received).takeIf { (paid - received).abs() > SHARE_TOLERANCE }
    }
}

private val QUARTER = Regex("""^(I|II|III|IV) kw\. (\d{4})$""")
private val ROMAN = mapOf("I" to 1, "II" to 2, "III" to 3, "IV" to 4)

/**
 * Arkusze pliku 4315: wiersz 1 to „podmiot | wyszczególnienie | jednostka | I kw. RRRR …”, dalej wiersz na pozycję.
 * Arkusze bez takiego nagłówka (spis tablic) pomija, „b.d.” i puste komórki też.
 */
fun parseSeries(xlsx: ByteArray): List<PublicFinanceValue> = XSSFWorkbook(xlsx.inputStream()).use { workbook ->
    val values = workbook.flatMap { sheet ->
        val header = sheet.getRow(0) ?: return@flatMap emptyList()
        if (header.getCell(0)?.text() != "podmiot") return@flatMap emptyList()
        val entity = sheet.sheetName.trim()
        val periods = (3 until header.lastCellNum).associateWith { col ->
            val label = header.getCell(col)?.text().orEmpty()
            val (q, year) = QUARTER.find(label)?.destructured ?: throw SourceException("$entity: nieznany nagłówek kolumny „$label”")
            year.toInt() to ROMAN.getValue(q)
        }
        sheet.drop(1).filter { !it.getCell(1)?.text().isNullOrEmpty() }.flatMap { row ->
            val position = row.rowNum + 1
            val item = row.getCell(1).text()
            val unit = row.getCell(2)?.text()?.takeIf { it in UNITS } ?: throw SourceException("$entity, wiersz $position: nieznana jednostka")
            periods.mapNotNull { (col, period) ->
                row.getCell(col)?.number("$entity, wiersz $position")?.let {
                    PublicFinanceValue(entity, row.getCell(0)?.text().orEmpty(), item, unit, position, period.first, period.second, it)
                }
            }
        }
    }
    if (values.none { it.entity == "JST" }) throw SourceException("plik nie ma arkusza JST")
    values
}

// MF wcina podpozycje spacjami, także twardymi
private fun Cell.text() = stringCellValue.replace(' ', ' ').trim()

private fun Cell.number(where: String): BigDecimal? = when (if (cellType == CellType.FORMULA) cachedFormulaResultType else cellType) {
    CellType.NUMERIC -> BigDecimal.valueOf(numericCellValue).setScale(9, RoundingMode.HALF_UP)
    CellType.BLANK -> null
    CellType.STRING -> stringCellValue.trim().let { s ->
        if (s == "b.d." || s.isEmpty()) null else s.replace(',', '.').toBigDecimalOrNull()?.setScale(9, RoundingMode.HALF_UP) ?: throw SourceException("$where: „$s” to nie liczba")
    }
    else -> throw SourceException("$where: komórka $address nie jest liczbą")
}

private fun ByteArray.isZip() = size > 4 && this[0] == 'P'.code.toByte() && this[1] == 'K'.code.toByte()
