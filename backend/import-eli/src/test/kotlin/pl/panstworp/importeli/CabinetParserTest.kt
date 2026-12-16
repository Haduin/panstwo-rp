package pl.panstworp.importeli

import pl.panstworp.domain.CabinetChange
import pl.panstworp.domain.CabinetDecision
import pl.panstworp.domain.PersonName
import pl.panstworp.domain.ministerRoles
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Wejście: wyjście `pdftotext -layout` wszystkich 29 postanowień Prezydenta o składzie Rady Ministrów z lat 2023–2026 (pobrane z ELI 2026-12-10). */
class CabinetParserTest {
    private fun text(eli: String) = javaClass.getResource("/cabinet/${eli.removePrefix("MP/").replace('/', '-')}.txt")!!.readText()
    private fun decision(eli: String) = parseCabinetDecision(eli, text(eli))
    private val all = javaClass.getResource("/cabinet")!!.let { java.io.File(it.toURI()) }.listFiles()!!
        .map { "MP/" + it.nameWithoutExtension.replace('-', '/') }
        .map(::decision)

    private fun composition(day: String): Map<String, Set<String>> = ministerRoles(all).filter { it.heldOn(LocalDate.parse(day)) }
        .groupBy({ it.person.firstLastName }, { it.office }).mapValues { it.value.toSet() }

    @Test
    fun `a list of appointments gives each person their offices in the nominative, split on i but not inside a ministry name`() {
        val d = decision("MP/2025/690")
        assertEquals(LocalDate.of(2025, 7, 24), d.effectiveOn)
        assertEquals(
            CabinetChange(true, PersonName("Radosław", null, "Sikorski", "Radosława Sikorskiego"), listOf("Wiceprezes Rady Ministrów", "Minister Spraw Zagranicznych")),
            d.changes.first(),
        )
        assertEquals(listOf("Minister – Członek Rady Ministrów", "Przewodniczący Komitetu do spraw Pożytku Publicznego"), d.changes.single { it.person.lastName == "Grabiec" }.offices)
    }

    @Test
    fun `dismissals in capitals with three offices joined by commas and oraz leave the cabinet`() {
        val glinski = decision("MP/2023/593").changes.single { it.person.lastName == "Gliński" }
        assertEquals(PersonName("Piotr", "Tadeusz", "Gliński", "Piotra Tadeusza Glińskiego"), glinski.person)
        assertEquals(
            listOf("Wiceprezes Rady Ministrów", "Minister Kultury i Dziedzictwa Narodowego", "Przewodniczący Komitetu do spraw Pożytku Publicznego"),
            glinski.offices,
        )
        assertEquals(true, glinski.leavesCabinet)
    }

    @Test
    fun `a dismissal from one office keeps the others, and an office named after the person is not part of the name`() {
        val change = decision("MP/2023/390").changes.single()
        assertEquals(PersonName("Mateusz", "Jakub", "Morawiecki", "Mateusza Jakuba Morawieckiego"), change.person)
        assertEquals(listOf("Minister Cyfryzacji"), change.offices)
        assertEquals(false, change.leavesCabinet)
    }

    @Test
    fun `without z dniem the change takes effect on the date of the decision`() {
        assertEquals(LocalDate.of(2026, 11, 19), decision("MP/2026/1165").effectiveOn)
        assertEquals(listOf("Wiceprezes Rady Ministrów"), decision("MP/2026/1165").changes.single().offices)
    }

    @Test
    fun `accepting the resignation and designating a prime minister do not change the composition`() {
        assertEquals(emptyList(), decision("MP/2023/1221").changes)
        assertEquals(emptyList(), decision("MP/2023/1222").changes)
    }

    @Test
    fun `an unknown wording is an error, not an empty decision`() {
        assertFailsWith<IllegalStateException> { parseCabinetDecision("MP/2026/1", "z dnia 1 lipca 2026 r. Na podstawie art. 1 nadaję order.") }
    }

    @Test
    fun `names in the accusative become nominative, including a moving e and vel`() {
        assertEquals("Jacek Sasin", personName("Pana Jacka Roberta SASINA – na urząd").firstLastName)
        assertEquals("Jan Grabiec", personName("Pana Jana Grabca – na urząd").firstLastName)
        assertEquals("Szymon Szynkowski vel Sęk", personName("Pana Szymona Szynkowskiego vel Sęka – z urzędu").firstLastName)
        assertEquals("Marzena Okła-Drewnowicz", personName("Panią Marzenę Okłę-Drewnowicz – z urzędu").firstLastName)
        assertEquals("Władysław Kosiniak-Kamysz", personName("Pana Władysława Kosiniaka-Kamysza – na urzędy").firstLastName)
    }

    @Test
    fun `the new government on 13 December 2023 ends the previous one and the composition after 24 July 2025 matches the reshuffle`() {
        assertEquals(setOf("Prezes Rady Ministrów"), composition("2023-12-12")["Mateusz Morawiecki"])
        assertEquals(null, composition("2023-12-13")["Mateusz Morawiecki"])
        // the role closed by the new prime minister points at that appointment; a dismissal points at its own decision
        val roles = ministerRoles(all)
        val tusk = roles.single { it.person.firstLastName == "Donald Tusk" && it.office == "Prezes Rady Ministrów" }
        assertEquals(tusk.source, roles.single { it.person.firstLastName == "Mateusz Morawiecki" && it.endedOn == tusk.startedOn }.endSource)
        assertEquals(null, tusk.endSource)
        assertEquals(true, roles.filter { it.endedOn != null }.all { it.endSource != null })
        val after = composition("2025-07-24")
        assertEquals(setOf("Minister Finansów i Gospodarki"), after["Andrzej Domański"])
        assertEquals(setOf("Minister do spraw Nadzoru nad Wdrażaniem Polityki Rządu"), after["Maciej Berek"])
        assertEquals(null, after["Adam Bodnar"])
        assertEquals(setOf("Minister Sprawiedliwości"), after["Waldemar Żurek"])
    }

    @Test
    fun `the composition today matches the list on gov_pl from 2026-12-10`() {
        val vicePm = "Wiceprezes Rady Ministrów"
        val member = "Minister – Członek Rady Ministrów"
        assertEquals(
            mapOf(
                "Donald Tusk" to setOf("Prezes Rady Ministrów"),
                "Władysław Kosiniak-Kamysz" to setOf(vicePm, "Minister Obrony Narodowej"),
                "Radosław Sikorski" to setOf(vicePm, "Minister Spraw Zagranicznych"),
                "Krzysztof Gawkowski" to setOf(vicePm, "Minister Cyfryzacji"),
                "Andrzej Domański" to setOf(vicePm, "Minister Finansów i Gospodarki"),
                "Wojciech Balczun" to setOf("Minister Aktywów Państwowych"),
                "Agnieszka Bartol-Saurel" to setOf("Minister Funduszy i Polityki Regionalnej"),
                "Marta Cienkowska" to setOf("Minister Kultury i Dziedzictwa Narodowego"),
                "Agnieszka Dziemianowicz-Bąk" to setOf("Minister Rodziny, Pracy i Polityki Społecznej"),
                "Jan Grabiec" to setOf(member, "Przewodniczący Komitetu do spraw Pożytku Publicznego"),
                "Paulina Hennig-Kloska" to setOf("Minister Klimatu i Środowiska"),
                "Marcin Kierwiński" to setOf("Minister Spraw Wewnętrznych i Administracji"),
                "Dariusz Klimczak" to setOf("Minister Infrastruktury"),
                "Marcin Kulasek" to setOf("Minister Nauki i Szkolnictwa Wyższego"),
                "Stefan Krajewski" to setOf("Minister Rolnictwa i Rozwoju Wsi"),
                "Miłosz Motyka" to setOf("Minister Energii"),
                "Barbara Nowacka" to setOf("Minister Edukacji"),
                "Jakub Rutnicki" to setOf("Minister Sportu i Turystyki"),
                "Tomasz Siemoniak" to setOf(member),
                "Jolanta Sobierańska-Grenda" to setOf("Minister Zdrowia"),
                "Waldemar Żurek" to setOf("Minister Sprawiedliwości"),
            ),
            composition("2026-12-10"),
        )
    }
}
