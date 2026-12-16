package pl.panstworp.importsejm

import pl.panstworp.domain.Osr
import pl.panstworp.domain.OsrRow
import pl.panstworp.domain.OsrSection
import java.math.BigDecimal
import kotlin.math.abs

private val POINT_6 = Regex("""^\s*6\.\s*Wpływ na sektor finansów publicznych""")
private val NEXT_POINT = Regex("""^\s*7\.\s""")
/** Koniec tabeli: „Źródła finansowania” (w 2178 samo „Źródła” z tekstem w drugiej kolumnie) albo „Dodatkowe informacje”. */
private val TABLE_END = Regex("""^\s*(Źródła|Dodatkowe)""")
private val FIRST_ROW = Regex("""^\s*Dochody""")
private val ROW_KEYWORD = Regex("""^(Dochody|Wydatki|Saldo|budżet|JST|pozostałe)""")
/** Rok kalendarzowy w nagłówku; „(2026–” i „2035)” to zakres kolumny „Łącznie”, nie rok. */
private val YEAR = Regex("""(?<![(\d])20\d\d(?![\d)–-])""")
/** Numer kolumny 0–10 w nagłówku; „(0–10)” przy „Łącznie” się nie liczy. */
private val INDEX = Regex("""(?<![\d(–-])\d{1,2}(?![\d)–-])""")
/** Komórka: słowa rozdzielone pojedynczą spacją; kolumny dzieli co najmniej podwójna spacja. */
private val CHUNK = Regex("""\S+(?: \S+)*""")
private val SIGN = Regex("""[-–−]""")
/** Kwota: „1800”, „-33”, „118,0”, „4.354,0”, „4 000 000”, „- 4 000 000” (także z twardą spacją). */
private val AMOUNT = Regex("""[-–−]? ?(?:\d{1,3}(?:[  .]\d{3})+|\d+)(?:,\d+)?|[-–−]?\d+\.\d+""")
private const val TABLE_INDENT = 8

/** Komórka z liczbą albo samym znakiem („–” to zero, „-” nad liczbą to jej minus); [at] to środek komórki w linii. */
private data class Cell(val at: Int, val text: String) {
    val sign get() = SIGN.matches(text)
}

private data class Line(val indent: Int, val label: String?, val cells: List<Cell>, val blankBefore: Boolean)

private class Row(val section: OsrSection, var label: String) {
    val lines = mutableListOf<List<Cell>>()
}

/** Kolumny lat (środki numerów 0–10 albo lat z nagłówka) i kolumna „Łącznie”, jeśli nagłówek ją ma. */
private class Layout(val years: List<Int>, val totalAt: Int?) {
    val size get() = years.size
    /** Indeks roku albo [size] dla „Łącznie”. */
    fun column(at: Int) = (years + listOfNotNull(totalAt)).withIndex().minBy { abs(it.value - at) }.index
}

/**
 * OSR z tekstu PDF druku (`pdftotext -layout`): tabela z pkt 6 od „Dochodów” do „Źródeł finansowania”, tekst pkt 6 do pkt 7.
 * Kwoty w mln zł (tabela w tys. zł jest przeliczana). Null, gdy dokument nie ma pkt 6 OSR.
 */
fun parseOsr(text: String): Osr? {
    val lines = text.lines()
    val start = lines.indexOfFirst { POINT_6.containsMatchIn(it) }.takeIf { it >= 0 } ?: return null
    val end = (start + 1 until lines.size).firstOrNull { NEXT_POINT.containsMatchIn(lines[it]) } ?: lines.size
    val section = lines.subList(start, end)
    val rawText = section.joinToString("\n").trim().replace(Regex("""\n{3,}"""), "\n\n")
    val first = section.indexOfFirst { FIRST_ROW.containsMatchIn(it) }.takeIf { it >= 0 } ?: return Osr(emptyList(), emptyList(), rawText)

    val header = section.subList(0, first)
    val yearLines = header.filterNot { "ceny" in it }
    val years = yearLines.flatMap { line -> YEAR.findAll(line).map { it.range.center() to it.value.toInt() } }.sortedBy { it.first }
    val indices = header.firstNotNullOfOrNull { line ->
        INDEX.findAll(line).toList().takeIf { m -> m.size >= 5 && m.map { it.value.toInt() } == (m.first().value.toInt()..m.last().value.toInt()).toList() && m.first().value.toInt() <= 1 }
    }
    val totalAt = header.firstNotNullOfOrNull { line -> line.indexOf("Łącznie").takeIf { it >= 0 }?.let { it + "Łącznie".length / 2 } }
    val columns = indices?.map { it.range.center() } ?: years.map { it.first }.takeIf { it.size >= 2 }
    val layout = columns?.let { Layout(it, totalAt) }
    val scale = if (header.any { "tys. zł" in it }) 3 else 0

    val rows = rowsOf(tableLines(section.subList(first, section.size)), layout)
    return Osr(
        years.map { it.second }.takeIf { it.size >= 2 }.orEmpty(),
        rows.mapNotNull { row -> amounts(row, layout)?.let { (amounts, total) -> OsrRow(row.section, row.label, amounts.map { it.movePointLeft(scale) }, total.movePointLeft(scale)) } },
        rawText,
    )
}

private fun IntRange.center() = (first + last) / 2

/** Linie tabeli do jej końca: „Źródła…”, „Dodatkowe…” albo tekst wcięty jak opis, a nie etykieta wiersza. Numery stron pominięte. */
private fun tableLines(lines: List<String>): List<Line> {
    val result = mutableListOf<Line>()
    var blank = false
    for ((i, raw) in lines.withIndex()) {
        if (TABLE_END.containsMatchIn(raw)) break
        if (raw.isBlank()) { blank = true; continue }
        val line = parseLine(raw.replace("\u000C", ""), blank)
        blank = false
        if (line.label != null && line.indent >= TABLE_INDENT) break
        val pageBreak = line.blankBefore || lines.getOrNull(i + 1)?.startsWith('\u000C') == true
        val pageNumber = line.label == null && pageBreak && line.cells.singleOrNull()?.text?.matches(Regex("""\d{1,3}""")) == true
        if (!pageNumber) result += line
    }
    return result
}

/** Etykieta z liczbą po pojedynczej spacji („pozostałe jednostki (oddzielnie) 0”): liczba idzie do [cells]. */
private fun labelAndAmount(chunk: MatchResult, cells: MutableList<Cell>): String {
    val words = Regex("""\S+""").findAll(chunk.value).toList()
    // sam myślnik zostaje w etykiecie („budżet państwa –” nad kwotami)
    val firstAmount = words.indices.firstOrNull { i -> words.drop(i).all { AMOUNT.matches(it.value) } } ?: -1
    if (firstAmount <= 0) return chunk.value
    val tail = words.drop(firstAmount)
    val joined = chunk.value.substring(tail.first().range.first)
    if (AMOUNT.matches(joined)) cells += Cell(chunk.range.first + (tail.first().range.first + tail.last().range.last) / 2, joined)
    else tail.forEach { cells += Cell(chunk.range.first + it.range.center(), it.value) }
    return chunk.value.substring(0, tail.first().range.first).trimEnd()
}

private fun parseLine(raw: String, blankBefore: Boolean): Line {
    val label = mutableListOf<String>()
    val cells = mutableListOf<Cell>()
    for (chunk in CHUNK.findAll(raw)) {
        val parts = when {
            SIGN.matches(chunk.value) || AMOUNT.matches(chunk.value) -> listOf(Cell(chunk.range.center(), chunk.value))
            // „12 13”: dwie kolumny dzielone pojedynczą spacją, a nie spacja tysięcy
            chunk.value.split(' ').all { AMOUNT.matches(it) } -> Regex("""\S+""").findAll(chunk.value).map { Cell(chunk.range.first + it.range.center(), it.value) }.toList()
            else -> null
        }
        // tekst bez liter („,48”) to resztka komórki rozbitej przez pdftotext: pomijana
        if (parts != null) cells += parts else if (cells.isEmpty() && chunk.value.any { it.isLetter() }) label += labelAndAmount(chunk, cells)
    }
    return Line(raw.indexOfFirst { !it.isWhitespace() }, label.joinToString(" ").trimEnd(':').ifEmpty { null }, cells, blankBefore)
}

/**
 * Wiersze z linii: linia z etykietą zaczyna wiersz (nazwa odbiorcy albo jednostka z wielkiej litery z liczbami w tej lub następnej linii)
 * albo dopisuje dalszą część etykiety („(oddzielnie)”, „Kosztów Emisji”, „jednostki” z kwotą „Łącznie”).
 * Linia z samymi liczbami należy do wiersza wyżej, jeśli jego kolumny są wolne, inaczej do następnego (wiersz złamany nad i pod etykietą).
 */
private fun rowsOf(lines: List<Line>, layout: Layout?): List<Row> {
    val rows = mutableListOf<Row>()
    val pending = mutableListOf<List<Cell>>()
    var section: OsrSection? = null
    for ((i, line) in lines.withIndex()) {
        val previous = rows.lastOrNull()
        if (line.label == null) {
            if (previous != null && pending.isEmpty() && fits(previous, line.cells, layout)) previous.lines += line.cells else pending += line.cells
            continue
        }
        val numbersBelow = lines.getOrNull(i + 1)?.let { it.label == null } == true
        val unitStart = line.label.first().isUpperCase() && (line.cells.isNotEmpty() || numbersBelow)
        // „Fundusz” / „Solidarności 0,00 …”: jednostka bez kwot jeszcze nie skończyła etykiety
        val labelOpen = previous != null && previous.lines.isEmpty() && !ROW_KEYWORD.containsMatchIn(previous.label)
        val newRow = previous == null || ROW_KEYWORD.containsMatchIn(line.label) || (unitStart && !labelOpen)
        if (!newRow) {
            previous.label += " " + line.label
            if (line.cells.isNotEmpty()) previous.lines += line.cells
            continue
        }
        section = when {
            line.label.startsWith("Dochody") -> OsrSection.INCOME
            line.label.startsWith("Wydatki") -> OsrSection.EXPENDITURE
            line.label.startsWith("Saldo") -> OsrSection.BALANCE
            else -> section
        }
        val row = Row(section ?: continue, line.label)
        row.lines += pending
        pending.clear()
        if (line.cells.isNotEmpty()) row.lines += line.cells
        rows += row
    }
    return rows
}

/** Czy komórki zmieszczą się w wierszu: kolumna pusta albo z samym znakiem, pod który trafia liczba („-” nad „573,0”). */
private fun fits(row: Row, cells: List<Cell>, layout: Layout?): Boolean {
    if (layout == null) return row.lines.isEmpty()
    val taken = row.lines.flatten().groupBy { layout.column(it.at) }
    return cells.all { cell -> taken[layout.column(cell.at)].let { it == null || (it.size == 1 && it.single().sign && !cell.sign) } }
}

/** Kwoty lat i „Łącznie”; brak kwoty w kolumnie roku to zero, brak „Łącznie” to suma lat. Null, gdy wiersz nie ma żadnej liczby. */
private fun amounts(row: Row, layout: Layout?): Pair<List<BigDecimal>, BigDecimal>? {
    val cells = row.lines.flatten()
    if (layout == null) return cells.takeIf { it.size >= 2 }?.map { value(listOf(it)) }?.let { it.dropLast(1) to it.last() }
    if (cells.isEmpty()) return null
    val full = row.lines.singleOrNull()?.takeIf { it.size == layout.size + 1 }
    if (full != null) return full.map { value(listOf(it)) }.let { it.dropLast(1) to it.last() }
    val yearsLine = row.lines.singleOrNull { it.size == layout.size }
    if (yearsLine != null && cells.size - yearsLine.size <= 1) {
        val years = yearsLine.map { value(listOf(it)) }
        val total = row.lines.filter { it !== yearsLine }.flatten().singleOrNull()?.let { value(listOf(it)) }
        return years to (total ?: years.sum())
    }
    val byColumn = cells.groupBy { layout.column(it.at) }
    val years = (0 until layout.size).map { byColumn[it]?.let(::value) ?: BigDecimal.ZERO }
    return years to (byColumn[layout.size]?.let(::value) ?: years.sum())
}

private fun List<BigDecimal>.sum() = fold(BigDecimal.ZERO, BigDecimal::add)

/** Wartość komórek jednej kolumny: liczba (z minusem z osobnej komórki nad nią), sam znak to zero. */
private fun value(cells: List<Cell>): BigDecimal {
    val number = cells.firstOrNull { !it.sign } ?: return BigDecimal.ZERO
    val amount = parseAmount(number.text)
    return if (cells.any { it.sign } && amount.signum() > 0) amount.negate() else amount
}

private fun parseAmount(text: String): BigDecimal {
    var s = text.replace(" ", "").replace(" ", "").replace('–', '-').replace('−', '-')
    s = if (',' in s || Regex("""-?\d{1,3}(\.\d{3})+""").matches(s)) s.replace(".", "").replace(',', '.') else s
    return BigDecimal(s)
}
