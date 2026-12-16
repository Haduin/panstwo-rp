package pl.panstworp.api

import pl.panstworp.api.models.InflationYear
import pl.panstworp.api.services.inflationYears
import pl.panstworp.domain.ConsumerPriceIndex
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals

class InflationYearsTest {
    private fun cpi(year: Int, quarter: Int, value: String) = ConsumerPriceIndex(year, quarter, BigDecimal(value))

    @Test
    fun `a yearly average wins, quarters are averaged from the first one, and a year with a gap is left out`() {
        val years = inflationYears(
            listOf(
                cpi(2025, 0, "103.6"),
                cpi(2026, 1, "102.4"), cpi(2026, 2, "102.9"),
                cpi(2027, 1, "102.0"), cpi(2027, 3, "103.0"),
            ),
        )
        assertEquals(listOf(InflationYear(2025, 103.6), InflationYear(2026, 102.65, 2)), years)
    }
}
