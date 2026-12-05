package pl.panstworp.domain

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LegislativeProcessTest {
    private fun d(s: String) = LocalDate.parse(s)

    private val stages = listOf(
        Stage(d("2025-12-10"), "Start", "Projekt wpłynął do Sejmu"),
        Stage(d("2026-01-15"), "SejmReading", "III czytanie na posiedzeniu Sejmu", "uchwalono",
            children = listOf(Stage(d("2026-01-15"), "Voting", "Głosowanie"))),
        Stage(d("2026-02-03"), "PresidentSignature", "Prezydent podpisał ustawę"),
        Stage(null, "End", "Uchwalono"),
    )

    @Test
    fun `key dates come from stage types and the passing decision, including nested stages`() {
        assertEquals(KeyDates(d("2025-12-10"), d("2026-01-15"), d("2026-02-03")), keyDates(stages))
    }

    @Test
    fun `a process from 2025 with a stage in 2026 belongs to 2026`() {
        assertTrue(hasActivityIn(stages, 2026))
        assertTrue(hasActivityIn(stages, 2025))
        assertFalse(hasActivityIn(stages, 2024))
    }

    @Test
    fun `proposer is recognised from the title`() {
        assertEquals(Proposer.GOVERNMENT, Proposer.fromTitle("Rządowy projekt ustawy o zmianie ustawy o VAT"))
        assertEquals(Proposer.PRESIDENT, Proposer.fromTitle("Przedstawiony przez Prezydenta Rzeczypospolitej Polskiej projekt ustawy"))
        assertEquals(Proposer.COMMITTEE, Proposer.fromTitle("Komisyjny projekt ustawy"))
        assertEquals(Proposer.OTHER, Proposer.fromTitle("Projekt ustawy"))
    }
}
