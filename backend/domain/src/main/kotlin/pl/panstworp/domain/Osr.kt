package pl.panstworp.domain

import java.math.BigDecimal

enum class OsrSection { INCOME, EXPENDITURE, BALANCE }

/** Wiersz tabeli OSR w mln zł: kwoty dla kolejnych lat i kolumna „Łącznie” (suma lat, gdy druk jej nie podaje); [label] jak w druku (np. „budżet państwa (CIT)”). */
data class OsrRow(val section: OsrSection, val label: String, val amounts: List<BigDecimal>, val total: BigDecimal)

/**
 * OSR projektu rządowego, pkt 6 „Wpływ na sektor finansów publicznych”: prognoza rządu, nie wykonanie.
 * [years] to lata kalendarzowe z nagłówka (puste, gdy tabela podaje tylko lata 0–10); [rows] puste, gdy OSR nie ma tabeli;
 * [rawText] to cały tekst punktu 6 (źródła finansowania, założenia) jako kontekst.
 */
data class Osr(val years: List<Int>, val rows: List<OsrRow>, val rawText: String)

/** Samokontrola: wiersze, w których suma lat różni się od kolumny „Łącznie”. */
fun Osr.totalMismatches(): List<OsrRow> = rows.filter { row -> row.amounts.fold(BigDecimal.ZERO, BigDecimal::add).compareTo(row.total) != 0 }

/**
 * Samokontrola: wiersze salda, w których w którymś roku saldo ≠ dochody − wydatki. Wiersze łączone po odbiorcy
 * („ogółem”, „budżet państwa”, „JST”…, bez dopisku w nawiasie); odbiorca bez kompletu trzech wierszy jest pomijany.
 */
fun Osr.balanceMismatches(): List<OsrRow> {
    fun key(row: OsrRow) = row.label.substringBefore(" (").removePrefix("Dochody ").removePrefix("Wydatki ").removePrefix("Saldo ")
    fun rows(section: OsrSection) = rows.filter { it.section == section }.associateBy(::key)
    val income = rows(OsrSection.INCOME)
    val expenditure = rows(OsrSection.EXPENDITURE)
    return rows.filter { it.section == OsrSection.BALANCE }.filter { balance ->
        val inc = income[key(balance)] ?: return@filter false
        val exp = expenditure[key(balance)] ?: return@filter false
        balance.amounts.indices.any { i ->
            val expected = inc.amounts.getOrNull(i)?.let { a -> exp.amounts.getOrNull(i)?.let { a - it } }
            expected != null && expected.compareTo(balance.amounts[i]) != 0
        }
    }
}
