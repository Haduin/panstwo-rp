package pl.panstworp.importsejm

import pl.panstworp.domain.Sponsor
import pl.panstworp.persistence.repositories.MpName
import kotlin.test.Test
import kotlin.test.assertEquals

/** Wejście: fragmenty wyjścia `pdftotext -layout` z pism przewodnich druków poselskich (526, 194, 1765). */
class SponsorParserTest {
    private val mps = listOf(
        MpName(359, "Mirosław Suchoń", "Mirosława Suchonia"),
        MpName(286, "Ryszard Petru", "Ryszarda Petru"),
        MpName(76, "Agnieszka Dziemianowicz-Bąk", "Agnieszkę Dziemianowicz-Bąk"),
        MpName(281, "Grzegorz Płaczek", "Grzegorza Płaczka"),
    )

    @Test
    fun `two representatives joined by i, a surname broken after the hyphen and a name with a middle name are matched`() {
        val text = """
                Do reprezentowania wnioskodawców w pracach nad projektem ustawy
            upoważniamy pana posła Mirosława Suchonia i pana posła Ryszarda Petru.
             (-) Mirosław Suchoń; (-) Ryszard     Petru; (-) Agnieszka Dziemianowicz-
            Bąk; (-) Grzegorz Adam Płaczek; (-) Jan Spoza Sejmu.
                                     Tłoczono  z  polecenia    Marszałka  Sejmu
            (-) Ktoś Z Uzasadnienia;
        """.trimIndent()
        assertEquals(
            listOf(
                Sponsor("Mirosław Suchoń", 359, true),
                Sponsor("Ryszard Petru", 286, true),
                Sponsor("Agnieszka Dziemianowicz-Bąk", 76, false),
                Sponsor("Grzegorz Adam Płaczek", 281, false),
                Sponsor("Jan Spoza Sejmu", null, false),
            ),
            parseSponsors(text, mps),
        )
    }

    @Test
    fun `a scanned print without a text layer gives no sponsors`() {
        assertEquals(emptyList(), parseSponsors("\u000c\u000c", mps))
    }
}
