package pl.panstworp.api

import pl.panstworp.importcore.SourceClient
import pl.panstworp.importcore.SourceResponse
import java.io.IOException
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Nagrane odpowiedzi źródeł z `src/test/resources/recordings`; brak nagrania = HTTP 500, nigdy zapytanie na żywo.
 * [noContent]: adresy, na które źródło odpowiada 204 bez treści.
 */
class RecordedSourceClient(recordings: Map<String, String>, private val noContent: Set<String> = emptySet()) : SourceClient {
    val requested = CopyOnWriteArrayList<String>()
    private val recordings = ConcurrentHashMap(recordings)

    /** Podmienia nagranie adresu, np. listę ze zmienionym `changeDate` przed kolejnym importem. */
    fun record(url: String, path: String) {
        recordings[url] = path
    }

    private val drops = ConcurrentHashMap<String, Pair<Int, IOException>>()
    private val statuses = ConcurrentHashMap<String, Pair<Int, Duration?>>()

    /**
     * Serwer zamyka połączenie bez odpowiedzi przy [times] kolejnych zapytaniach o adres, potem odpowiada nagraniem.
     * [error]: wyjątek klienta, np. `HttpTimeoutException`, gdy serwer nie odpowiada w limicie czasu.
     */
    fun dropConnection(url: String, times: Int = 1, error: IOException = IOException("HTTP/1.1 header parser received no bytes")) {
        drops[url] = times to error
    }

    /** Adres odpowiada pustą treścią ze statusem [status] (np. 503) i nagłówkiem `Retry-After` [retryAfter]. */
    fun respond(url: String, status: Int, retryAfter: Duration? = null) {
        statuses[url] = status to retryAfter
    }

    /** Usuwa nagranie adresu: odtąd źródło odpowiada na nie HTTP 500. */
    fun forget(url: String) {
        recordings.remove(url)
    }

    override suspend fun get(url: String): SourceResponse {
        requested += url
        drops.computeIfPresent(url) { _, (n, error) -> (n - 1 to error).takeIf { n > 0 } }?.let { throw it.second }
        statuses[url]?.let { (status, retryAfter) -> return SourceResponse(url, status, "text/html", ByteArray(0), retryAfter) }
        if (url in noContent) return SourceResponse(url, 204, "application/json; charset=utf-8", ByteArray(0))
        val path = recordings[url] ?: return SourceResponse(url, 500, "text/plain", "brak nagrania".toByteArray())
        val body = javaClass.getResourceAsStream("/recordings/$path")?.readBytes() ?: error("brak pliku nagrania $path")
        val type = when {
            path.endsWith(".html") -> "text/html"
            path.endsWith(".pdf") -> "application/pdf"
            path.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            path.endsWith(".xlsx") -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            else -> "application/json"
        }
        return SourceResponse(url, 200, type, body)
    }

    companion object {
        private const val SEJM = "https://api.sejm.gov.pl/sejm/term10"
        private const val SEJM9 = "https://api.sejm.gov.pl/sejm/term9"
        private const val ELI = "https://api.sejm.gov.pl/eli/acts"
        private const val TREZOR = "https://trezor-api.mf.gov.pl/api/v1"
        const val SEJM_LIST = "$SEJM/processes?documentType=projekt%20ustawy&limit=5000"

        /** Sejm, ELI (z postanowieniami o składzie rządu), Trezor, szeregi MF i CPI razem, do pełnego importu. */
        fun all2026(): RecordedSourceClient {
            val trezor = trezor2026()
            return RecordedSourceClient(government2026().recordings + trezor.recordings + publicFinance().recordings + consumerPrices().recordings, trezor.noContent)
        }

        const val SERIES_LIST = "https://api.dane.gov.pl/1.4/datasets/4315/resources?sort=-data_date&per_page=10"
        const val SERIES_FILE = "https://api.dane.gov.pl/media/resources/20261102/Szeregi_czasowe__finanse_publiczne.xlsx"

        const val CPI_VARIABLES = "https://bdl.stat.gov.pl/api/v1/variables?subject-id=P4635&format=json&page-size=100"
        const val CPI_DATA = "https://bdl.stat.gov.pl/api/v1/data/by-unit/000000000000?var-id=217230&var-id=1753092&var-id=1753110&format=json"

        /** GUS BDL z 2026-12-16: zmienne kwartalnego CPI (I i II kw. 2026) i dane CPI dla Polski (średnie roczne 2003–2025, kwartały 2026). */
        fun consumerPrices() = RecordedSourceClient(mapOf(CPI_VARIABLES to "gus-bdl/variables-P4635.json", CPI_DATA to "gus-bdl/cpi-2026-12-16.json"))

        /** Szeregi czasowe MF (dane.gov.pl, zbiór 4315): lista zasobów przycięta do pliku z 2026-11-02 i sam plik (I kw. 2004 – II kw. 2026). */
        fun publicFinance() = RecordedSourceClient(
            mapOf(SERIES_LIST to "dane-gov/datasets-4315-resources.json", SERIES_FILE to "dane-gov/szeregi-4315-2026-11-02.xlsx"),
        )

        /**
         * Próbka styczeń–wrzesień 2026 (Rb-27: część 77, rozdziały 75690 i 75652, oraz część 23; Rb-28: część 23, we wrześniu także transfery do FUS, KRUS, NFZ i JST, z NFZ powtórzonym w sprawozdaniu zbiorczym),
         * wrzesień Rb-27 na dwóch stronach; słownik dysponentów przycięty do występujących. Październik: 204.
         * Słowniki paragrafów i rozdziałów pełne, pobrane 2026-12-09 (z kodami nowej klasyfikacji od 2027).
         */
        fun trezor2026() = RecordedSourceClient(
            mapOf(
                "$TREZOR/slownik/dzialy?limit=500&page=1" to "trezor/slownik-dzialy.json",
                "$TREZOR/slownik/dysponenci?limit=500&page=1" to "trezor/slownik-dysponenci.json",
                "$TREZOR/sprawozdania-RB27?rok=2026&miesiac=9&limit=500&page=2" to "trezor/rb27-2026-09-p2.json",
            ) + (1..3).associate { "$TREZOR/slownik/paragrafy?limit=500&page=$it" to "trezor/slownik-paragrafy-p$it.json" } +
                (1..2).associate { "$TREZOR/slownik/rozdzialy?limit=500&page=$it" to "trezor/slownik-rozdzialy-p$it.json" } +
                listOf("RB27", "RB28").flatMap { report ->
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

        /**
         * Grudzień 2015 i 2025 (zamknięte lata) razem z próbką 2026. 2025: 4 wiersze na sprawozdanie, w Rb-28 dopisane 184 000 zł
         * wydatków niewygasających. 2015 (starszy układ: Rb-27 bez `grupa`, puste `symbol`): po kilka wierszy z działów 751 i 755.
         */
        fun trezorClosedYearsAnd2026(): RecordedSourceClient {
            val trezor = trezor2026()
            return RecordedSourceClient(
                trezor.recordings + listOf(2015, 2025).flatMap { year ->
                    listOf("RB27", "RB28").map {
                        "$TREZOR/sprawozdania-$it?rok=$year&miesiac=12&limit=500&page=1" to "trezor/${it.lowercase()}-$year-12-p1.json"
                    }
                },
                trezor.noContent,
            )
        }

        /** Lista: 24 (zmieniony w 2024), 232 (zmieniony w 2026, etapy tylko w 2025), 3136 i 3137 (ustawy), 3245 (u Prezydenta), 611 (weto), 223 (bez nagrania: HTTP 500), 258 (HTML zamiast JSON); ELI dla obu ustaw.
         * Druki projektów bez ELI: 3245 z tekstem w DOCX (przywołuje obwieszczenie DU/2026/1263 z tekstem jednolitym ustawy o VAT DU/2004/535) i 611 bez `-ustawa.docx`.
         * PDF-y druków: z OSR dla projektów rządowych 3136, 3137, 3245; projekt poselski 611 (pierwsze dwie strony, z podpisami).
         * Posłowie, kluby i komisje kadencji 10 w całości; głosowania przycięte do 1/1 (na listę: wybór Marszałka) i 67/1, 67/50, 67/63
         * (głosowania nad całością 3137 i 3136), lista dni z liczbą głosowań dopasowaną do tej próbki. */
        fun sejm2026() = RecordedSourceClient(
            mapOf(SEJM_LIST to "sejm/processes-term10.json") +
                listOf("232", "3136", "3137", "3245", "611").associate { "$SEJM/processes/$it" to "sejm/process-term10-$it.json" } +
                ("$SEJM/processes/258" to "sejm/maintenance.html") +
                // ustawy 3136 (DU/2026/1540) i 3137 (DU/2026/1585) oraz akty przez nie zmieniane
                listOf("DU/2026/1540", "DU/2026/1585", "DU/2009/11", "DU/2004/2135", "DU/1998/930", "DU/1992/86", "DU/1991/350")
                    .associate { "$ELI/$it" to "eli/act-${it.replace('/', '-')}.json" } +
                listOf("3245", "611").associate { "$SEJM/prints/$it" to "sejm/print-term10-$it.json" } +
                ("$SEJM/prints/3245/3245-ustawa.docx" to "sejm/print-term10-3245-ustawa.docx") +
                listOf("DU/2026/1263", "DU/2004/535").associate { "$ELI/$it" to "eli/act-${it.replace('/', '-')}.json" } +
                listOf("3136", "3137", "3245", "611").associate { "$SEJM/prints/$it/$it.pdf" to "sejm/print-term10-$it.pdf" } +
                mps(SEJM, 10, listOf("1/1", "67/1", "67/50", "67/63")),
        )

        /** Kadencja 9: posłowie, kluby i komisje w całości, jedno głosowanie (1/1, wybór Marszałka, elektroniczne). */
        fun sejmTerm9() = RecordedSourceClient(mps(SEJM9, 9, listOf("1/1")))

        /**
         * Projekty poselskie dopisane do listy procesów kadencji 10 (pierwsze strony druków z podpisami): 3416 i 2872,
         * który ma PDF tylko pod nazwą z autopoprawką (bez nagrania `2872.pdf`).
         */
        /**
         * Sejm 2026 i postanowienia Prezydenta o składzie rządu: wyszukiwanie M.P. 2023–2026 przycięte do MP/2025/689 i MP/2025/690 (24 lipca 2025;
         * 2025 na dwóch stronach, z postanowieniem o nadaniu orderu, które odpada na filtrze tytułu) i MP/2026/1165 (2026, obok postanowienia o orderze).
         */
        fun government2026() = RecordedSourceClient(
            sejm2026().recordings +
                (2023..2026).associate { "$ELI/search?publisher=MP&year=$it&title=Postanowienie%20Prezydenta&limit=500&offset=0" to "eli/search-MP-$it-0.json" } +
                ("$ELI/search?publisher=MP&year=2025&title=Postanowienie%20Prezydenta&limit=500&offset=2" to "eli/search-MP-2025-2.json") +
                listOf("2025/689", "2025/690", "2026/1165").associate { "$ELI/MP/$it/text.pdf" to "eli/text-MP-${it.replace('/', '-')}.pdf" },
        )

        const val MP_BILLS_LIST = "sejm/processes-term10-mp-bills.json"
        val MP_BILLS = mapOf(
            "$SEJM/processes/3416" to "sejm/process-term10-3416.json",
            "$SEJM/prints/3416" to "sejm/print-term10-3416.json",
            "$SEJM/prints/3416/3416.pdf" to "sejm/print-term10-3416.pdf",
            "$SEJM/processes/2872" to "sejm/process-term10-2872.json",
            "$SEJM/prints/2872" to "sejm/print-term10-2872.json",
            "$SEJM/prints/2872/2872%20%28z%20autopoprawk%C4%85%29.pdf" to "sejm/print-term10-2872-autopoprawka.pdf",
        )

        private fun mps(api: String, term: Int, votings: List<String>): Map<String, String> =
            mapOf(
                "$api/MP" to "sejm/mps-term$term.json",
                "$api/clubs" to "sejm/clubs-term$term.json",
                "$api/committees" to "sejm/committees-term$term.json",
                "$api/votings" to "sejm/votings-term$term.json",
            ) + votings.map { it.substringBefore('/') }.distinct().associate { "$api/votings/$it" to "sejm/voting-sitting-term$term-$it.json" } +
                votings.associate { "$api/votings/$it" to "sejm/voting-term$term-${it.replace('/', '-')}.json" }
    }
}
