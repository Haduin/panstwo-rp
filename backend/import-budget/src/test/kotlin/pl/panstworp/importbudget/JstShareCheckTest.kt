package pl.panstworp.importbudget

import pl.panstworp.domain.PublicFinanceValue
import pl.panstworp.persistence.repositories.JstTaxShare
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JstShareCheckTest {
    // MF szeregi 4315 (plik z 2026-11-02), arkusz JST, mld zł za kwartał.
    private val pit2025 = listOf("66.723246212", "40.020115516", "40.024207781", "26.685031174")
    private val cit2025 = listOf("7.039828769", "7.038449885", "7.039717822", "7.039344449")
    private val series = jst("Podatek dochodowy od osób fizycznych", pit2025) + jst("Podatek dochodowy od osób prawnych", cit2025)

    @Test
    fun `JST shares paid out by the state budget in 2025 match what local governments received to within 0,1 bln zl`() {
        // Rb-27, grudzień 2025: rozdziały 75621, 75622, 75623, 75640 (PIT 79,59 + 21,46 + 6,77 + 65,63 mld zł).
        val budget = listOf(share("pit", "-173452600683"), share("cit", "-28157340925"))

        assertEquals(emptyList(), jstShareMismatches(series, budget))
    }

    @Test
    fun `a share chapter missing from the budget mapping shows as a mismatch, a period without all quarters is skipped`() {
        // bez 75640 (miasta na prawach powiatu, od 2025) PIT wychodzi o 65,6 mld zł za mały
        val budget = listOf(share("pit", "-107820000000"), JstTaxShare(2026, 3, "pit", BigDecimal("-74300000000")))

        val mismatch = jstShareMismatches(series, budget)!!.single()

        assertEquals(2025 to "pit", mismatch.year to mismatch.tax)
        assertEquals(BigDecimal("107820000000"), mismatch.stateBudget)
        assertEquals(0, BigDecimal("173452600683.000000000").compareTo(mismatch.series))
    }

    @Test
    fun `without PIT and CIT rows in the JST sheet the check is skipped`() {
        assertNull(jstShareMismatches(series.filter { it.item.endsWith("fizycznych") }, listOf(share("pit", "-1"))))
    }

    private fun jst(item: String, quarters: List<String>) = quarters.mapIndexed { i, v ->
        PublicFinanceValue("JST", "jednostki samorządu terytorialnego", item, "mld zł", 5, 2025, i + 1, BigDecimal(v))
    }

    private fun share(tax: String, executed: String) = JstTaxShare(2025, 12, tax, BigDecimal(executed))
}
