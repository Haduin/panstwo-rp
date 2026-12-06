package pl.panstworp.domain

import java.time.LocalDate

/**
 * Akt prawny z ELI. [executiveActs] i [tribunalRulings] to zasięg aktu: liczba aktów wykonawczych i orzeczeń TK.
 * [publishedIn] to adres publikacji („Dz.U. 2026 poz. 1540”), [isapId] identyfikator strony w ISAP.
 */
data class LegalAct(
    val eli: String,
    val title: String,
    val publishedIn: String?,
    val status: String?,
    val promulgatedOn: LocalDate?,
    val entryIntoForce: LocalDate?,
    val executiveActs: Int,
    val tribunalRulings: Int,
    val isapId: String?,
)

/** Akt zmieniany przez ustawę z dniem wejścia zmiany w życie. */
data class Amendment(val act: LegalAct, val entryIntoForce: LocalDate?)

/** Etykieta ustawy wyliczana z dat wejścia w życie względem bieżącej daty. */
enum class LawLabel { IN_FORCE, AWAITING_ENTRY_INTO_FORCE }

/** Ustawa obowiązuje od pierwszego dnia wejścia w życie którejkolwiek zmiany; null, gdy dat brak. */
fun lawLabel(entryIntoForce: List<LocalDate>, today: LocalDate): LawLabel? =
    entryIntoForce.minOrNull()?.let { if (it <= today) LawLabel.IN_FORCE else LawLabel.AWAITING_ENTRY_INTO_FORCE }
