package pl.panstworp.domain

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LawLabelTest {
    private fun d(s: String) = LocalDate.parse(s)
    private val today = d("2026-12-05")

    @Test
    fun `a law whose changes all enter into force later awaits entry into force`() {
        assertEquals(LawLabel.AWAITING_ENTRY_INTO_FORCE, lawLabel(listOf(d("2027-01-01"), d("2027-01-01")), today))
    }

    @Test
    fun `a law is in force from the day of entry into force`() {
        assertEquals(LawLabel.IN_FORCE, lawLabel(listOf(d("2026-12-05")), today))
        assertEquals(LawLabel.IN_FORCE, lawLabel(listOf(d("2026-01-01")), today))
    }

    @Test
    fun `a law with one change already in force and another pending is in force`() {
        assertEquals(LawLabel.IN_FORCE, lawLabel(listOf(d("2027-07-01"), d("2026-11-01")), today))
    }

    @Test
    fun `without any entry into force date there is no label`() {
        assertNull(lawLabel(emptyList(), today))
    }
}
