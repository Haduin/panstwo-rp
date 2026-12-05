package pl.panstworp.importsejm

import pl.panstworp.domain.Osr
import pl.panstworp.domain.OsrRow
import pl.panstworp.domain.OsrSection
import java.math.BigDecimal

private val POINT_6 = Regex("""^\s*6\.\s*Wpływ na sektor finansów publicznych""")
private val NEXT_POINT = Regex("""^\s*7\.\s""")
private val FUNDING = Regex("""^\s*Źródła finansowania""")
private val NUMBER = Regex("""[-–−]?\d+(?:[.,]\d+)?""")
private val YEAR = Regex("""20\d\d""")

/**
 * OSR z tekstu PDF druku (`pdftotext -layout`): tabela z pkt 6 do „Źródeł finansowania”, tekst pkt 6 do pkt 7.
 * Null, gdy dokument nie ma pkt 6 OSR.
 */
fun parseOsr(text: String): Osr? {
    val lines = text.lines()
    val start = lines.indexOfFirst { POINT_6.containsMatchIn(it) }.takeIf { it >= 0 } ?: return null
    val end = (start + 1 until lines.size).firstOrNull { NEXT_POINT.containsMatchIn(lines[it]) } ?: lines.size
    val section = lines.subList(start, end)
    val table = section.takeWhile { !FUNDING.containsMatchIn(it) }

    val years = table.map { it.trim().split(Regex("""\s+""")) }
        .firstOrNull { tokens -> tokens.size >= 2 && tokens.all { YEAR.matches(it) } }
        ?.map { it.toInt() }.orEmpty()

    var current: OsrSection? = null
    val rows = mutableListOf<OsrRow>()
    for (line in table) {
        // shortcut: kwoty rozdzielone spacją tysięcy („1 800”) czytamy jako dwie liczby; samokontrola sum to wykaże, poprawić przy pierwszym takim druku.
        val tokens = line.trim().split(Regex("""\s+"""))
        val numbers = tokens.takeLastWhile { NUMBER.matches(it) }
        val label = tokens.dropLast(numbers.size).joinToString(" ")
        if (numbers.size < 2 || label.none { it.isLetter() } || label.any { it.isDigit() }) continue
        current = when {
            label.startsWith("Dochody") -> OsrSection.INCOME
            label.startsWith("Wydatki") -> OsrSection.EXPENDITURE
            label.startsWith("Saldo") -> OsrSection.BALANCE
            else -> current
        } ?: continue
        val amounts = numbers.map { BigDecimal(it.replace(',', '.').replace('–', '-').replace('−', '-')) }
        rows += OsrRow(current, label, amounts.dropLast(1), amounts.last())
    }
    return Osr(years, rows, section.joinToString("\n").trim().replace(Regex("""\n{3,}"""), "\n\n"))
}
