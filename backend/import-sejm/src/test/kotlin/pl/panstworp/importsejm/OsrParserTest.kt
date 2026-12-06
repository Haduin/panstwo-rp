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
            listOf(INCOME to "Dochody ogółem", INCOME to "budżet państwa", INCOME to "pozostałe jednostki",
                BALANCE to "Saldo ogółem", BALANCE to "budżet państwa", BALANCE to "pozostałe jednostki"),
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
