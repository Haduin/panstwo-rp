package pl.panstworp.domain

import java.math.BigDecimal

/** Sprawozdanie budżetu państwa z Trezora: Rb-27 to dochody, Rb-28 to wydatki. */
enum class BudgetReport { RB27, RB28 }

/**
 * Pozycja sprawozdania w pełnej szczegółowości klasyfikacji budżetowej.
 * [plan] to plan po zmianach, a [executed] wykonanie narastająco od początku roku (zł).
 * [aggregate]: pozycja ze sprawozdania zbiorczego dysponenta nadrzędnego, która powtarza kwoty podległych; poza sumami.
 */
data class BudgetItem(
    val report: BudgetReport,
    val year: Int,
    val month: Int,
    val disposerId: Int,
    val aggregate: Boolean,
    val part: String,
    val division: String,
    val chapter: String,
    val paragraph: String,
    val plan: BigDecimal,
    val executed: BigDecimal,
)
