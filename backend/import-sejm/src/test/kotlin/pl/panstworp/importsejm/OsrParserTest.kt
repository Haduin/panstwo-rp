package pl.panstworp.importsejm

import pl.panstworp.domain.OsrSection.BALANCE
import pl.panstworp.domain.OsrSection.EXPENDITURE
import pl.panstworp.domain.OsrSection.INCOME
import pl.panstworp.domain.balanceMismatches
import pl.panstworp.domain.totalMismatches
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Wejście: fragmenty prawdziwego wyjścia `pdftotext -layout` z PDF-ów druków. */
class OsrParserTest {
    private fun text(number: String) = javaClass.getResource("/osr/$number.txt")!!.readText()
    private fun BigDecimal.int() = intValueExact()

    @Test
    fun `print 3136 gives ten years from the header and income of 18 000 mln zl in total, ignoring point 7`() {
        val osr = assertNotNull(parseOsr(text("3136")))
        assertEquals((2027..2036).toList(), osr.years)
        assertEquals(
            listOf(INCOME to "Dochody ogółem", INCOME to "budżet państwa", INCOME to "pozostałe jednostki (oddzielnie) – NFZ",
                BALANCE to "Saldo ogółem", BALANCE to "budżet państwa", BALANCE to "pozostałe jednostki (oddzielnie) – NFZ"),
            osr.rows.map { it.section to it.label },
        )
        val income = osr.rows.first()
        assertEquals(List(10) { 1800 }, income.amounts.map { it.int() })
        assertEquals(18000, income.total.int())
        assertEquals(14000, osr.rows[2].total.int())
        assertTrue(osr.rawText.startsWith("6. Wpływ na sektor finansów publicznych"))
        assertTrue("Źródła finansowania" in osr.rawText && "budżetu państwa pozostaje kwota 400 mln zł" in osr.rawText)
        assertTrue("7. Wpływ na konkurencyjność" !in osr.rawText)
        assertEquals(emptyList(), osr.totalMismatches())
    }

    @Test
    fun `print 3137 gives year 0 to 10 and negative income of -284 mln zl with every reported row`() {
        val osr = assertNotNull(parseOsr(text("3137")))
        assertEquals((2026..2036).toList(), osr.years)
        val income = osr.rows.filter { it.section == INCOME }
        assertEquals(listOf("Dochody ogółem", "budżet państwa (CIT)", "JST (CIT)", "Fundusz Solidarnościowy"), income.map { it.label })
        assertEquals(listOf(-284, -288, -132, 136), income.map { it.total.int() })
        assertEquals(listOf(0, -33, -23, -24, -25, -27, -28, -29, -30, -32, -33), income.first().amounts.map { it.int() })
        assertEquals(listOf("Wydatki ogółem", "budżet państwa", "JST"), osr.rows.filter { it.section == EXPENDITURE }.map { it.label })
        assertEquals(-284, osr.rows.first { it.section == BALANCE }.total.int())
        assertEquals(emptyList(), osr.totalMismatches())
    }

    @Test
    fun `print 3245 without calendar years keeps rows split by a page break`() {
        val osr = assertNotNull(parseOsr(text("3245")))
        assertEquals(emptyList(), osr.years)
        assertEquals(4 + 4 + 4, osr.rows.size)
        assertTrue(osr.rows.all { it.amounts.size == 11 && it.total.signum() == 0 })
    }

    private fun row(osr: pl.panstworp.domain.Osr, section: pl.panstworp.domain.OsrSection, label: String) = osr.rows.single { it.section == section && it.label == label }
    private fun List<BigDecimal>.plain() = map { it.stripTrailingZeros().toPlainString() }
    private fun cleanCheck(osr: pl.panstworp.domain.Osr) {
        assertEquals(emptyList(), osr.totalMismatches())
        assertEquals(emptyList(), osr.balanceMismatches())
    }

    @Test
    fun `print 2178 reads a dash as zero, a dot as thousands separator and a balance row broken over four lines, without the second table`() {
        val osr = assertNotNull(parseOsr(text("2178")))
        assertEquals((2025..2035).toList(), osr.years)
        val spending = row(osr, EXPENDITURE, "Wydatki ogółem")
        assertEquals(listOf("0", "118", "89", "469", "587", "617", "448", "548", "573", "408", "497"), spending.amounts.plain())
        assertEquals(4354, spending.total.int())
        val balance = row(osr, BALANCE, "budżet państwa")
        assertEquals(listOf("0", "-118", "-89", "-469", "-587", "-617", "-448", "-548", "-573", "-408", "-497"), balance.amounts.plain())
        assertEquals(-4354, balance.total.int())
        // druga tabela z „Dodatkowych informacji” (opłaty za podręczniki) nie trafia do wierszy
        assertEquals(12, osr.rows.size)
        assertEquals("pozostałe jednostki (oddzielnie)", osr.rows[3].label)
        cleanCheck(osr)
    }

    @Test
    fun `print 128 in thousands of zloty puts year 0 amounts in year 0 and converts them to millions`() {
        val osr = assertNotNull(parseOsr(text("128")))
        val state = row(osr, INCOME, "budżet państwa")
        assertEquals(listOf("4000") + List(10) { "0" }, state.amounts.plain())
        assertEquals("4000", state.total.stripTrailingZeros().toPlainString())
        assertEquals(BigDecimal("-885.805"), row(osr, EXPENDITURE, "budżet państwa").total)
        // etykieta w dwóch liniach, a za numerem strony „6” kolejny wiersz
        assertEquals(-4000, row(osr, BALANCE, "Fundusz Rekompensat Pośrednich Kosztów Emisji").total.int())
        assertEquals(-500, row(osr, BALANCE, "Rządowa Agencja Rezerw Strategicznych").total.int())
        cleanCheck(osr)
    }

    @Test
    fun `print 142 without amounts under Łącznie sums the years, reads a minus split by a space and labels around the amount`() {
        val osr = assertNotNull(parseOsr(text("142")))
        assertEquals("2729", row(osr, INCOME, "Dochody ogółem").total.stripTrailingZeros().toPlainString())
        assertEquals(-4000, row(osr, INCOME, "pozostałe jednostki").total.int())
        assertEquals(-4000, row(osr, BALANCE, "Fundusz Rekompensat Pośrednich Kosztów Emisji").amounts.first().int())
        assertEquals(-500, row(osr, BALANCE, "Rządowa Agencja Rezerw Strategicznych").total.int())
        cleanCheck(osr)
    }

    @Test
    fun `print 2120 with years one under another, a label in two lines and the total in the next line`() {
        val osr = assertNotNull(parseOsr(text("2120")))
        assertEquals((2026..2036).toList(), osr.years)
        assertEquals(listOf("Dochody ogółem", "budżet państwa", "JST", "pozostałe jednostki (oddzielnie)"), osr.rows.filter { it.section == INCOME }.map { it.label })
        val spending = row(osr, EXPENDITURE, "Wydatki ogółem")
        assertEquals(listOf("0.64") + List(10) { "0" }, spending.amounts.plain())
        assertEquals("0.64", spending.total.stripTrailingZeros().toPlainString())
        cleanCheck(osr)
    }

    @Test
    fun `prints 924 and 2581 read dashes above the label and a zero glued to the label as rows of zeros`() {
        val dashes = assertNotNull(parseOsr(text("924")))
        assertEquals((2025..2034).toList(), dashes.years)
        assertEquals(12, dashes.rows.size)
        assertTrue(dashes.rows.all { r -> r.amounts.size == 10 && (r.amounts + r.total).all { it.signum() == 0 } })
        val glued = assertNotNull(parseOsr(text("2581")))
        assertEquals("pozostałe jednostki (oddzielnie)", glued.rows.last().label)
        assertTrue(glued.rows.all { r -> r.amounts.size == 11 && r.total.signum() == 0 })
    }

    @Test
    fun `self-check reports a row whose years do not add up to the total`() {
        val broken = text("3136").replaceFirst("1800     18000", "1800     18001")
        val osr = assertNotNull(parseOsr(broken))
        assertEquals(listOf("Dochody ogółem"), osr.totalMismatches().map { it.label })
    }

    @Test
    fun `self-check reports a balance row that is not income minus expenditure in some year, real prints pass`() {
        listOf("3136", "3137", "3245").forEach { assertEquals(emptyList(), assertNotNull(parseOsr(text(it))).balanceMismatches(), it) }
        // 3137: saldo budżetu państwa w roku 2 zmienione z -35 na -36 (suma „Łącznie” poprawiona, więc sumy lat się zgadzają).
        val broken = text("3137").replaceFirst(Regex("""(Saldo ogółem[^\n]*\n[^\n]*\nbudżet państwa\s+0\s+-33\s+)-35(.*)-288"""), "$1-36$2-289")
        val osr = assertNotNull(parseOsr(broken))
        assertEquals(emptyList(), osr.totalMismatches())
        assertEquals(listOf(BALANCE to "budżet państwa"), osr.balanceMismatches().map { it.section to it.label })
    }

    @Test
    fun `point 6 without a table gives an OSR with no rows, and text without point 6 gives none`() {
        val noTable = parseOsr("6. Wpływ na sektor finansów publicznych\nProjekt nie wpływa na sektor finansów publicznych.\n7. Wpływ na konkurencyjność\n")
        assertEquals(emptyList(), assertNotNull(noTable).rows)
        assertNull(parseOsr("UZASADNIENIE\nProjekt dotyczy akcyzy.\n"))
    }
}
