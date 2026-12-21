package pl.panstworp.api

import pl.panstworp.api.models.*
import pl.panstworp.persistence.repositories.PlanAndExecution
import pl.panstworp.persistence.repositories.StoredBudgetLine
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals

class RevenueSourceNameTest {
    private val amounts = PlanAndExecution(BigDecimal.ONE, BigDecimal.ONE)

    @Test
    fun `a revenue source the view emits but the names lack is shown by its code instead of failing`() {
        assertEquals("Podatek akcyzowy", StoredBudgetLine("excise", null, amounts).toRevenueDto().name)
        assertEquals("gambling", StoredBudgetLine("gambling", null, amounts).toRevenueDto().name)
    }
}
