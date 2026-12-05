package pl.panstworp.domain

import java.math.BigDecimal

enum class OsrSection { INCOME, EXPENDITURE, BALANCE }

/** Wiersz tabeli OSR w mln zł: kwoty dla kolejnych lat i kolumna „Łącznie”; [label] jak w druku (np. „budżet państwa (CIT)”). */
data class OsrRow(val section: OsrSection, val label: String, val amounts: List<BigDecimal>, val total: BigDecimal)

/**
 * OSR projektu rządowego, pkt 6 „Wpływ na sektor finansów publicznych”: prognoza rządu, nie wykonanie.
 * [years] to lata kalendarzowe z nagłówka (puste, gdy tabela podaje tylko lata 0–10); [rows] puste, gdy OSR nie ma tabeli;
 * [rawText] to cały tekst punktu 6 (źródła finansowania, założenia) jako kontekst.
 */
data class Osr(val years: List<Int>, val rows: List<OsrRow>, val rawText: String)

/** Samokontrola: wiersze, w których suma lat różni się od kolumny „Łącznie”. */
fun Osr.totalMismatches(): List<OsrRow> = rows.filter { row -> row.amounts.fold(BigDecimal.ZERO, BigDecimal::add).compareTo(row.total) != 0 }
