package pl.panstworp.api

import pl.panstworp.importcore.SourceClient
import pl.panstworp.importcore.SourceResponse
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Nagrane odpowiedzi źródeł z `src/test/resources/recordings`; brak nagrania = HTTP 500, nigdy zapytanie na żywo.
 * [noContent]: adresy, na które źródło odpowiada 204 bez treści.
 */
class RecordedSourceClient(private val recordings: Map<String, String>, private val noContent: Set<String> = emptySet()) : SourceClient {
    val requested = CopyOnWriteArrayList<String>()

    override suspend fun get(url: String): SourceResponse {
        requested += url
        if (url in noContent) return SourceResponse(url, 204, "application/json; charset=utf-8", ByteArray(0))
        val path = recordings[url] ?: return SourceResponse(url, 500, "text/plain", "brak nagrania".toByteArray())
        val body = javaClass.getResourceAsStream("/recordings/$path")?.readBytes() ?: error("brak pliku nagrania $path")
        return SourceResponse(url, 200, if (path.endsWith(".html")) "text/html" else "application/json", body)
    }

    companion object {
        private const val SEJM = "https://api.sejm.gov.pl/sejm/term10"
        private const val TREZOR = "https://trezor-api.mf.gov.pl/api/v1"

        /**
         * Próbka styczeń–wrzesień 2026 (Rb-27: część 77, rozdziały 75690 i 75652, oraz część 23; Rb-28: część 23),
         * wrzesień Rb-27 na dwóch stronach; słownik dysponentów przycięty do występujących. Październik: 204.
         */
        fun trezor2026() = RecordedSourceClient(
            mapOf(
                "$TREZOR/slownik/dzialy?limit=500&page=1" to "trezor/slownik-dzialy.json",
                "$TREZOR/slownik/dysponenci?limit=500&page=1" to "trezor/slownik-dysponenci.json",
                "$TREZOR/sprawozdania-RB27?rok=2026&miesiac=9&limit=500&page=2" to "trezor/rb27-2026-09-p2.json",
            ) + listOf("RB27", "RB28").flatMap { report ->
                (1..9).map { month ->
                    "$TREZOR/sprawozdania-$report?rok=2026&miesiac=$month&limit=500&page=1" to
                        "trezor/${report.lowercase()}-2026-${"%02d".format(month)}-p1.json"
                }
            },
            noContent = setOf(
                "$TREZOR/sprawozdania-RB27?rok=2026&miesiac=10&limit=500&page=1",
                "$TREZOR/sprawozdania-RB28?rok=2026&miesiac=10&limit=500&page=1",
            ),
        )

        /** Lista: 24 (zmieniony w 2024), 232 (zmieniony w 2026, etapy tylko w 2025), 3136, 3137, 3245, 223 (bez nagrania: HTTP 500), 258 (HTML zamiast JSON). */
        fun sejm2026() = RecordedSourceClient(
            mapOf("$SEJM/processes?documentType=projekt%20ustawy&limit=5000" to "sejm/processes-term10.json") +
                listOf("232", "3136", "3137", "3245").associate { "$SEJM/processes/$it" to "sejm/process-term10-$it.json" } +
                ("$SEJM/processes/258" to "sejm/maintenance.html"),
        )
    }
}
