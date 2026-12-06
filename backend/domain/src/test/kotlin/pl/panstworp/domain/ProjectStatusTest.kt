package pl.panstworp.domain

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Przebiegi skrócone z prawdziwych procesów 10. kadencji (np. 611, 1424, 2457). */
class ProjectStatusTest {
    private var day = 0L
    private fun s(type: String?, name: String, decision: String? = null, vararg children: Stage) =
        Stage(LocalDate.of(2026, 1, 1).plusDays(day++), type, name, decision, children = children.toList())

    private val received = s("Start", "Projekt wpłynął do Sejmu")
    private val firstReading = s("SejmReading", "I czytanie na posiedzeniu Sejmu")
    private val committee = s("CommitteeWork", "Praca w komisjach po I czytaniu", null, s("CommitteeReport", "Sprawozdanie komisji"))
    private val passed = s("SejmReading", "III czytanie na posiedzeniu Sejmu", "uchwalono", s("Voting", "Głosowanie"))
    private val senate = s("SenatePosition", "Stanowisko Senatu")
    private val toPresident = s("ToPresident", "Ustawę przekazano Prezydentowi do podpisu")
    private val signed = s("PresidentSignature", "Prezydent podpisał ustawę")
    private val veto = s("Veto", "Wniosek Prezydenta (weto)")
    private val passedEnd = Stage(null, "End", "Uchwalono")

    @Test
    fun `a project moves from Sejm through Senate to the President`() {
        assertEquals(ProjectStatus.IN_SEJM, projectStatus(listOf(received, firstReading, committee)))
        // API Sejmu nie ma etapu „przekazano do Senatu”: po III czytaniu ustawa od razu jest w Senacie (np. 2704, 2026-12-03).
        assertEquals(ProjectStatus.IN_SENATE, projectStatus(listOf(received, firstReading, committee, passed)))
        assertEquals(ProjectStatus.IN_SENATE, projectStatus(listOf(received, passed, passedEnd)))
        // Senat bez poprawek: Sejm nic już nie robi, ustawa czeka na przekazanie Prezydentowi (np. 3136).
        assertEquals(ProjectStatus.AWAITING_PRESIDENT, projectStatus(listOf(received, passed, senate)))
        assertEquals(ProjectStatus.WITH_PRESIDENT, projectStatus(listOf(received, passed, senate, toPresident, passedEnd)))
    }

    @Test
    fun `Senate amendments bring the project back to the Sejm until it votes on them`() {
        // Przebieg 3137 i 3281: stanowisko Senatu skierowane do komisji, sprawozdanie, rozpatrzenie na forum Sejmu.
        val amended = s("SenatePosition", "Stanowisko Senatu", null, s("Referral", "Skierowanie"))
        val committeeOnSenate = s("CommitteeWork", "Praca w komisjach nad stanowiskiem Senatu", null, s("CommitteeReport", "Sprawozdanie komisji"))
        assertEquals(ProjectStatus.IN_SEJM, projectStatus(listOf(received, passed, amended)))
        assertEquals(ProjectStatus.IN_SEJM, projectStatus(listOf(received, passed, amended, committeeOnSenate)))
        val pending = s("SenatePositionConsideration", "Rozpatrywanie na forum Sejmu stanowiska Senatu")
        assertEquals(ProjectStatus.IN_SEJM, projectStatus(listOf(received, passed, amended, committeeOnSenate, pending)))
        val considered = s("SenatePositionConsideration", "Rozpatrywanie na forum Sejmu stanowiska Senatu", "przyjęto poprawki")
        assertEquals(ProjectStatus.AWAITING_PRESIDENT, projectStatus(listOf(received, passed, amended, committeeOnSenate, considered)))
        assertEquals(ProjectStatus.WITH_PRESIDENT, projectStatus(listOf(received, passed, amended, committeeOnSenate, considered, toPresident, passedEnd)))
    }

    @Test
    fun `a signed law has no project status`() {
        assertNull(projectStatus(listOf(received, passed, senate, toPresident, signed, passedEnd)))
    }

    @Test
    fun `a vetoed project stays a project with status veto, also after the veto is upheld`() {
        assertEquals(ProjectStatus.VETOED, projectStatus(listOf(received, passed, toPresident, veto, s("Referral", "Skierowanie"), passedEnd)))
        val upheld = s("PresidentMotionConsideration", "Rozpatrywanie na forum Sejmu wniosku Prezydenta", "nie uchwalona ponownie", s("Voting", "Głosowanie"))
        assertEquals(ProjectStatus.VETOED, projectStatus(listOf(received, passed, toPresident, veto, upheld, Stage(null, "End", "nie uchwalona ponownie po wecie Prezydenta"))))
    }

    @Test
    fun `a project passed again after the veto goes back to the President and becomes a law when signed`() {
        val overridden = s("PresidentMotionConsideration", "Rozpatrywanie na forum Sejmu wniosku Prezydenta", "uchwalona ponownie")
        assertEquals(ProjectStatus.WITH_PRESIDENT, projectStatus(listOf(received, passed, toPresident, veto, overridden)))
        assertEquals(ProjectStatus.WITH_PRESIDENT, projectStatus(listOf(received, passed, toPresident, veto, overridden, toPresident)))
        assertNull(projectStatus(listOf(received, passed, toPresident, veto, overridden, toPresident, signed)))
    }

    @Test
    fun `a project referred by the President to the Constitutional Tribunal`() {
        val tribunal = s("PresidentToTribunal", "Prezydent skierował ustawę do Trybunału Konstytucyjnego")
        assertEquals(ProjectStatus.REFERRED_TO_TRIBUNAL, projectStatus(listOf(received, passed, toPresident, tribunal)))
    }

    @Test
    fun `a rejected or withdrawn project`() {
        val rejected = s("SejmReading", "I czytanie na posiedzeniu Sejmu", "odrzucony", s("Voting", "Głosowanie"))
        assertEquals(ProjectStatus.REJECTED, projectStatus(listOf(received, rejected, Stage(null, "End", "Odrzucono"))))
        assertEquals(ProjectStatus.REJECTED, projectStatus(listOf(received, s("End", "Wycofano"))))
    }

    @Test
    fun `a project referred again to committee is still in the Sejm`() {
        val secondReading = s("SejmReading", "II czytanie na posiedzeniu Sejmu", "skierowano ponownie do komisji w celu przedstawienia sprawozdania")
        val committeeAgain = s("CommitteeWork", "Praca w komisjach po II czytaniu")
        assertEquals(ProjectStatus.IN_SEJM, projectStatus(listOf(received, firstReading, committee, secondReading, committeeAgain)))
    }

    @Test
    fun `stage name is used only when the stage type is missing`() {
        assertEquals(ProjectStatus.VETOED, projectStatus(listOf(received, passed, s(null, "Prezydent odmówił podpisania ustawy"))))
        assertNull(projectStatus(listOf(received, passed, s(null, "Prezydent podpisał ustawę"))))
        // Typ ma pierwszeństwo przed nazwą: nazwa z „Senatu” przy innym typie nie zmienia statusu.
        assertEquals(ProjectStatus.IN_SEJM, projectStatus(listOf(received, s("CommitteeWork", "Praca w komisjach nad projektem Senatu"))))
    }

    @Test
    fun `final passage vote is the vote in the third reading, not the motion to reject in the first`() {
        val firstVote = Stage(day(), "Voting", "Głosowanie", voting = Voting(57, 380, 1))
        val thirdVote = Stage(day(), "Voting", "Głosowanie", voting = Voting(377, 59, 1))
        val stages = listOf(
            received,
            s("SejmReading", "I czytanie na posiedzeniu Sejmu", null, firstVote),
            s("SejmReading", "III czytanie na posiedzeniu Sejmu", "uchwalono", thirdVote),
            senate,
        )
        assertEquals(Voting(377, 59, 1), finalVoting(stages))
        assertNull(finalVoting(listOf(received, s("SejmReading", "I czytanie na posiedzeniu Sejmu", null, firstVote))))
    }

    private fun day() = LocalDate.of(2026, 1, 1).plusDays(day++)
}
