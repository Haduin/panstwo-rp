package pl.panstworp.importeli

import pl.panstworp.persistence.repositories.StoredJson
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/** Nagrania z ELI: obwieszczenie DU/2026/412 z tekstem jednolitym ustawy o podatku akcyzowym (DU/2009/11). */
class ConsolidatedTextTest {
    private fun recorded(eli: String, id: Long) = StoredJson(
        id, EliImport.actResource(eli), Instant.EPOCH,
        javaClass.getResource("/recordings/eli/act-${eli.replace('/', '-')}.json")!!.readText(),
    )
    private val announcement = recorded("DU/2026/412", 1)
    private val excise = recorded("DU/2009/11", 2)
    private val acts = listOf(announcement, excise).associateBy { it.resource.removePrefix("act/") }

    @Test
    fun `an announcement of a consolidated text resolves to the base act it consolidates`() {
        assertEquals(excise, EliImport.resolveConsolidated(announcement, acts))
    }

    @Test
    fun `cited acts are deduplicated after resolution, so the consolidated text and its base act give one act`() {
        val text = "W ustawie (Dz. U. z 2026\u00A0r. poz. 412 i 1270) oraz w ustawie (Dz. U. z 2009 r. poz. 11) i znów (Dz. U. z 2026 r. poz. 412)"
        assertEquals(listOf("DU/2026/412", "DU/2009/11"), EliImport.citedAddresses(text))
        assertEquals(listOf(excise), EliImport.resolveCited(EliImport.citedAddresses(text), acts))
    }

    @Test
    fun `a regular act resolves to itself`() {
        assertEquals(excise, EliImport.resolveConsolidated(excise, acts))
    }
}
