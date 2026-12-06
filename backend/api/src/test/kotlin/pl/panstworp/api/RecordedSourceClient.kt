package pl.panstworp.api

import pl.panstworp.importcore.SourceClient
import pl.panstworp.importcore.SourceResponse
import java.util.concurrent.CopyOnWriteArrayList

/** Nagrane odpowiedzi źródeł z `src/test/resources/recordings`; brak nagrania = HTTP 500, nigdy zapytanie na żywo. */
class RecordedSourceClient(private val recordings: Map<String, String>) : SourceClient {
    val requested = CopyOnWriteArrayList<String>()

    override suspend fun get(url: String): SourceResponse {
        requested += url
        val path = recordings[url] ?: return SourceResponse(url, 500, "text/plain", "brak nagrania".toByteArray())
        val body = javaClass.getResourceAsStream("/recordings/$path")?.readBytes() ?: error("brak pliku nagrania $path")
        return SourceResponse(url, 200, if (path.endsWith(".html")) "text/html" else "application/json", body)
    }

    companion object {
        private const val SEJM = "https://api.sejm.gov.pl/sejm/term10"
        private const val ELI = "https://api.sejm.gov.pl/eli/acts"

        /** Lista: 24 (zmieniony w 2024), 232 (zmieniony w 2026, etapy tylko w 2025), 3136 i 3137 (ustawy), 3245 (u Prezydenta), 611 (weto), 223 (bez nagrania: HTTP 500), 258 (HTML zamiast JSON); ELI dla obu ustaw. */
        fun sejm2026() = RecordedSourceClient(
            mapOf("$SEJM/processes?documentType=projekt%20ustawy&limit=5000" to "sejm/processes-term10.json") +
                listOf("232", "3136", "3137", "3245", "611").associate { "$SEJM/processes/$it" to "sejm/process-term10-$it.json" } +
                ("$SEJM/processes/258" to "sejm/maintenance.html") +
                // ustawy 3136 (DU/2026/1540) i 3137 (DU/2026/1585) oraz akty przez nie zmieniane
                listOf("DU/2026/1540", "DU/2026/1585", "DU/2009/11", "DU/2004/2135", "DU/1998/930", "DU/1992/86", "DU/1991/350")
                    .associate { "$ELI/$it" to "eli/act-${it.replace('/', '-')}.json" },
        )
    }
}
