package pl.panstworp.importsejm

import pl.panstworp.domain.AuthorizedOffice
import kotlin.test.Test
import kotlin.test.assertEquals

/** Wejście: fragmenty wyjścia `pdftotext -layout` z pism przewodnich druków rządowych (3136, 1129, 1639, 1059 i druk z koordynatorem służb specjalnych). */
class AuthorizedOfficeParserTest {
    private fun letter(sentence: String) = """
                 Do prezentowania stanowiska Rządu w tej sprawie w toku prac parlamentarnych
        $sentence


                                                                   Z poważaniem
                                                                   Donald Tusk
    """.trimIndent()

    @Test
    fun `one minister, with a ministry name containing i`() {
        assertEquals(
            listOf(AuthorizedOffice("Minister Finansów i Gospodarki", "Minister Finansów i Gospodarki")),
            parseAuthorizedOffices(letter("został upoważniony Minister Finansów i Gospodarki.")),
        )
    }

    @Test
    fun `do spraw is part of the office, not the end of the phrase`() {
        assertEquals(
            listOf("Minister do spraw Społeczeństwa Obywatelskiego"),
            parseAuthorizedOffices(letter("został upoważniony Minister do spraw Społeczeństwa Obywatelskiego.")).map { it.office },
        )
    }

    @Test
    fun `two ministers joined by oraz`() {
        assertEquals(
            listOf("Minister Sprawiedliwości", "Minister Spraw Zagranicznych"),
            parseAuthorizedOffices(letter("zostali upoważnieni Minister Sprawiedliwości oraz Minister Spraw Zagranicznych.")).map { it.office },
        )
    }

    @Test
    fun `a minister member of the cabinet keeps the name and the task in the mention`() {
        assertEquals(
            listOf(AuthorizedOffice("Minister – Członek Rady Ministrów", "Minister – Członek Rady Ministrów, Koordynator Służb Specjalnych Tomasz Siemoniak")),
            parseAuthorizedOffices(letter("został upoważniony Minister – Członek Rady Ministrów, Koordynator Służb\nSpecjalnych Tomasz Siemoniak.")),
        )
        assertEquals(
            listOf(AuthorizedOffice("Minister – Członek Rady Ministrów", "Minister – Członek Rady Ministrów Maciej Berek")),
            parseAuthorizedOffices(letter("został upoważniony Minister-Członek Rady Ministrów Maciej Berek.")),
        )
    }

    @Test
    fun `a print without the sentence gives no offices`() {
        assertEquals(emptyList(), parseAuthorizedOffices("Projekt ustawy o zmianie ustawy"))
    }
}
