package pl.panstworp.domain

import java.time.Instant
import java.time.LocalDate

/** Wnioskodawca projektu ustawy, rozpoznany z początku tytułu procesu w API Sejmu. */
enum class Proposer {
    GOVERNMENT, DEPUTIES, SENATE, PRESIDENT, CITIZENS, COMMITTEE, OTHER;

    companion object {
        fun fromTitle(title: String): Proposer = when {
            title.startsWith("Rządowy") -> GOVERNMENT
            title.startsWith("Poselski") -> DEPUTIES
            title.startsWith("Senacki") -> SENATE
            title.startsWith("Przedstawiony przez Prezydenta") -> PRESIDENT
            title.startsWith("Obywatelski") -> CITIZENS
            title.startsWith("Komisyjny") -> COMMITTEE
            else -> OTHER
        }
    }
}

/** Wynik głosowania: za, przeciw, wstrzymujący się. */
data class Voting(val yes: Int, val no: Int, val abstain: Int)

/** Klucz głosowania Sejmu: posiedzenie i numer głosowania na nim (`/votings/{sitting}/{number}`). */
data class VotingKey(val sitting: Int, val number: Int)

/** Poseł sprawozdawca komisji; [mpId] to ID z `/MP` tej samej kadencji. */
data class Rapporteur(val mpId: Int, val name: String)

/** Etap procesu legislacyjnego; etapy tworzą drzewo (np. głosowanie wewnątrz czytania). */
data class Stage(
    val date: LocalDate?,
    val type: String?,
    val name: String,
    val decision: String? = null,
    val printNumber: String? = null,
    val voting: Voting? = null,
    val children: List<Stage> = emptyList(),
    val votingKey: VotingKey? = null,
    val rapporteur: Rapporteur? = null,
)

fun List<Stage>.flatten(): List<Stage> = flatMap { listOf(it) + it.children.flatten() }

/** Najważniejsze daty procesu: wpłynięcie, uchwalenie przez Sejm, podpis Prezydenta. */
data class KeyDates(val received: LocalDate?, val passed: LocalDate?, val signed: LocalDate?)

fun keyDates(stages: List<Stage>): KeyDates {
    val all = stages.flatten()
    return KeyDates(
        received = all.firstOrNull { it.type == "Start" }?.date,
        passed = all.firstOrNull { it.decision == "uchwalono" }?.date,
        signed = all.lastOrNull { it.type == "PresidentSignature" }?.date,
    )
}

/** Proces należy do zakresu roku, gdy co najmniej jeden jego etap ma datę w tym roku. */
fun hasActivityIn(stages: List<Stage>, year: Int): Boolean = stages.flatten().any { it.date?.year == year }

data class LegislativeProcess(
    val term: Int,
    val number: String,
    val title: String,
    val proposer: Proposer,
    val keyDates: KeyDates,
    val changedAt: Instant?,
    /** null dla ustawy (po podpisie Prezydenta). */
    val status: ProjectStatus?,
    /** Adres ELI ustawy po ogłoszeniu, np. `DU/2026/1540`. */
    val eli: String? = null,
)
