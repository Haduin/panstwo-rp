package pl.panstworp.importsejm

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import pl.panstworp.domain.LegislativeProcess
import pl.panstworp.domain.Proposer
import pl.panstworp.domain.Stage
import pl.panstworp.domain.Rapporteur
import pl.panstworp.domain.Voting
import pl.panstworp.domain.VotingKey
import pl.panstworp.domain.hasActivityIn
import pl.panstworp.domain.keyDates
import pl.panstworp.domain.projectStatus
import pl.panstworp.domain.balanceMismatches
import pl.panstworp.domain.totalMismatches
import pl.panstworp.importcore.PdfText
import pl.panstworp.importcore.PdftotextLayout
import pl.panstworp.importcore.RawFetcher
import pl.panstworp.importcore.recordOrNull
import pl.panstworp.importcore.progress
import pl.panstworp.importcore.isPdf
import pl.panstworp.importcore.SourceException
import pl.panstworp.importcore.str
import pl.panstworp.persistence.repositories.ImportRunRepository
import pl.panstworp.persistence.repositories.MpName
import pl.panstworp.persistence.repositories.ParliamentRepository
import pl.panstworp.persistence.repositories.ProcessRepository
import pl.panstworp.persistence.repositories.RawResponseRepository
import pl.panstworp.persistence.repositories.StoredJson
import java.net.URLEncoder
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.zip.ZipInputStream
import kotlin.text.Charsets.UTF_8
import org.slf4j.LoggerFactory

const val SEJM = "sejm"

/**
 * Import procesów legislacyjnych z API Sejmu w dwóch krokach (ADR-0001):
 * [fetch] zapisuje surowe odpowiedzi, [derive] wyprowadza z nich procesy i da się uruchomić ponownie bez pobierania.
 */
class SejmImport(
    private val fetcher: RawFetcher,
    private val raw: RawResponseRepository,
    private val processes: ProcessRepository,
    private val parliament: ParliamentRepository,
    private val runs: ImportRunRepository,
    private val baseUrl: String = "https://api.sejm.gov.pl",
    private val pdfText: PdfText = PdftotextLayout,
) {
    /**
     * Pobiera listę projektów ustaw kadencji i szczegóły tych, które mogły mieć etap w danym roku i zmieniły się
     * od zapisanej kopii (inny `changeDate` na liście niż w zapisanych szczegółach).
     */
    suspend fun fetch(runId: Long, term: Int, year: Int) {
        val stored = raw.latestJson(SEJM, processResource(term, "")).associate {
            it.resource.substringAfterLast('/') to Json.parseToJsonElement(it.body).jsonObject.str("changeDate")
        }
        val list = fetcher.fetch(runId, SEJM, "processes/term$term", "$baseUrl/sejm/term$term/processes?documentType=projekt%20ustawy&limit=5000")
        // Proces z etapem w roku ma changeDate co najmniej z tego roku; reszty nie pobieramy.
        val listed = list.requireJson("lista procesów").jsonArray
        val candidates = listed
            .map { it.jsonObject }
            .filter { (it.str("changeDate") ?: "") >= "$year-01-01" }
            .filter { stored[it.str("number")] != it.str("changeDate") }
            .mapNotNull { it.str("number") }
        log.info("Procesy na liście: {}, do pobrania (zmienione): {}", listed.size, candidates.size)
        for ((i, number) in candidates.withIndex()) {
            log.progress("Procesy Sejmu", i + 1, candidates.size)
            runs.recordOrNull(log, runId, "druk $number") {
                fetcher.fetch(runId, SEJM, processResource(term, number), "$baseUrl/sejm/term$term/processes/$number").requireJson()
            }
        }
        // O pobraniu PDF decyduje jego własna kopia, a nie zmiana procesu: nieudane pobranie ponawia kolejny przebieg.
        val all = raw.latestJson(SEJM, processResource(term, ""))
        for ((i, stored) in all.withIndex()) {
            log.progress("PDF-y druków (sprawdzone procesy)", i + 1, all.size, every = 200)
            val number = stored.resource.substringAfterLast('/')
            runs.recordOrNull(log, runId, "druk $number") {
                fetchPrintPdf(runId, term, year, number, Json.parseToJsonElement(stored.body).jsonObject)
            }
        }
    }

    /**
     * Pobiera tekst projektu (załącznik `{nr}-ustawa.docx` druku) dla procesów bez adresu ELI; wywoływane po [derive].
     * Druk bez takiego załącznika (część projektów poselskich) to nie błąd: projekt po prostu nie ma aktów przywołanych.
     * Zapisany druk i zapisany DOCX nie są pobierane ponownie (tekst druku się nie zmienia); brakujący DOCX jest ponawiany.
     */
    suspend fun fetchBillTexts(runId: Long, term: Int) {
        val stored = raw.latestJson(SEJM, printResource(term, "")).associate { it.resource.substringAfterLast('/') to it.body }
        val numbers = processes.numbersWithoutEli(term)
        for ((i, number) in numbers.withIndex()) {
            log.progress("Teksty projektów (sprawdzone druki)", i + 1, numbers.size)
            runs.recordOrNull(log, runId, "druk $number", prefix = "tekst projektu: ") {
                fetchBillText(runId, term, number, stored[number])
            }
        }
    }

    /** Załącznik `{nr}-ustawa.docx` druku, chyba że już zapisany albo druk go nie ma. */
    private suspend fun fetchBillText(runId: Long, term: Int, number: String, storedPrint: String?) {
        if (raw.latestBytes(SEJM, billTextResource(term, number))?.body?.isZip() == true) return
        val print = storedPrint?.let(Json::parseToJsonElement)
            ?: fetcher.fetch(runId, SEJM, printResource(term, number), "$baseUrl/sejm/term$term/prints/$number").requireJson("odpowiedź druku")
        val attachments = print.jsonObject["attachments"] as? JsonArray
        val docx = attachments.orEmpty().mapNotNull { (it as? JsonPrimitive)?.content }.firstOrNull { it.endsWith("-ustawa.docx") } ?: return
        fetcher.fetch(runId, SEJM, billTextResource(term, number), "$baseUrl/sejm/term$term/prints/$number/$docx")
    }

    /**
     * PDF druku z aktywnością w roku: projekt rządowy (OSR) albo poselski (podpisani wnioskodawcy);
     * zapisany PDF się nie zmienia, więc nie pobieramy go ponownie.
     */
    private suspend fun fetchPrintPdf(runId: Long, term: Int, year: Int, number: String, process: JsonObject) {
        if (Proposer.fromTitle(process.str("title") ?: "") !in PDF_PROPOSERS) return
        if (!hasActivityIn(parseStages(process["stages"] as? JsonArray), year)) return
        val resource = printPdfResource(term, number)
        if (raw.latestBytes(SEJM, resource)?.body?.isPdf() == true) return
        val pdf = try {
            fetcher.fetch(runId, SEJM, resource, "$baseUrl/sejm/term$term/prints/$number/$number.pdf")
        } catch (e: SourceException) {
            // druk z autopoprawką ma PDF pod inną nazwą, np. „2872 (z autopoprawką).pdf”; projekt budżetu nie ma jednego PDF
            val name = printPdfName(runId, term, number) ?: return
            if (name == "$number.pdf") throw e
            fetcher.fetch(runId, SEJM, resource, "$baseUrl/sejm/term$term/prints/$number/${URLEncoder.encode(name, UTF_8).replace("+", "%20")}")
        }
        if (!pdf.body.isPdf()) throw SourceException("PDF druku nie jest PDF-em: ${pdf.body.decodeToString().take(80)}")
    }

    /** Nazwa PDF druku z listy załączników: `{nr}.pdf` albo jedyny PDF z autopoprawką; null, gdy druk nie ma takiego PDF. */
    private suspend fun printPdfName(runId: Long, term: Int, number: String): String? {
        val print = raw.latestJson(SEJM, printResource(term, number)).singleOrNull { it.resource == printResource(term, number) }
            ?.let { Json.parseToJsonElement(it.body) }
            ?: fetcher.fetch(runId, SEJM, printResource(term, number), "$baseUrl/sejm/term$term/prints/$number").requireJson("odpowiedź druku")
        val pdfs = (print.jsonObject["attachments"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.content }.filter { it.endsWith(".pdf") }
        return pdfs.firstOrNull { it == "$number.pdf" } ?: pdfs.singleOrNull { "autopoprawk" in it }
    }

    /** Wyprowadza procesy z aktywnością w [year] z najnowszych zapisanych odpowiedzi; zwraca ich liczbę. */
    suspend fun derive(runId: Long?, term: Int, year: Int): Int {
        val mps = parliament.mpNames(term)
        val all = raw.latestJson(SEJM, processResource(term, ""))
        return all.withIndex().count { (i, stored) ->
            log.progress("Wyprowadzanie procesów", i + 1, all.size, every = 200)
            val number = stored.resource.substringAfterLast('/')
            runs.recordOrNull(log, runId, "druk $number", prefix = "wyprowadzenie: ") { deriveProcess(runId, term, year, number, stored, mps) } == true
        }
    }

    /** Proces z jednej zapisanej odpowiedzi; false, gdy nie ma aktywności w [year]. */
    private suspend fun deriveProcess(runId: Long?, term: Int, year: Int, number: String, stored: StoredJson, mps: List<MpName>): Boolean {
        val json = Json.parseToJsonElement(stored.body).jsonObject
        val stages = parseStages(json["stages"] as? JsonArray)
        if (!hasActivityIn(stages, year)) return false
        val title = json.str("title") ?: error("brak tytułu")
        processes.upsert(
            LegislativeProcess(
                term = term,
                number = number,
                title = title,
                proposer = Proposer.fromTitle(title),
                keyDates = keyDates(stages),
                changedAt = json.str("changeDate")?.let { LocalDateTime.parse(it).atZone(WARSAW).toInstant() },
                status = projectStatus(stages),
                eli = json.str("ELI"),
            ),
            stages,
            stored.id,
            stored.fetchedAt,
        )
        when (Proposer.fromTitle(title)) {
            Proposer.GOVERNMENT -> deriveOsr(runId, term, number)
            Proposer.DEPUTIES -> deriveSponsors(term, number, mps)
            else -> {}
        }
        return true
    }

    /** Podpisani pod projektem poselskim z zapisanego PDF; bez PDF albo bez posłów kadencji (import `mps` jeszcze nie przeszedł) nazwiska zostają bez ID. */
    private suspend fun deriveSponsors(term: Int, number: String, mps: List<MpName>) {
        val pdf = raw.latestBytes(SEJM, printPdfResource(term, number))?.body?.takeIf { it.isPdf() } ?: return
        processes.saveSponsors(term, number, parseSponsors(pdfText.extract(pdf), mps))
    }

    /** OSR i urzędy upoważnione do przedstawiania stanowiska Rządu z zapisanego PDF; niezgodne sumy lub saldo to ostrzeżenie w przebiegu, a OSR i tak jest zapisywany. */
    private suspend fun deriveOsr(runId: Long?, term: Int, number: String) {
        val pdf = raw.latestBytes(SEJM, printPdfResource(term, number))?.body?.takeIf { it.isPdf() }
        val text = pdf?.let { pdfText.extract(it) }
        val osr = text?.let { parseOsr(it) }
        processes.saveOsr(term, number, osr)
        processes.saveAuthorizedOffices(term, number, text?.let { parseAuthorizedOffices(it) }.orEmpty())
        if (runId == null) return
        val warnings = osr?.totalMismatches().orEmpty().map { "wiersz „${it.label}” – suma lat ${it.amounts.sumOf { a -> a }} ≠ Łącznie ${it.total}" } +
            osr?.balanceMismatches().orEmpty().map { "saldo „${it.label}” ≠ dochody − wydatki w którymś roku" }
        for (warning in warnings) {
            log.warn("druk {}: ostrzeżenie OSR: {}", number, warning)
            runs.addError(runId, "druk $number", "ostrzeżenie OSR: $warning")
        }
    }

    private fun parseStages(array: JsonArray?): List<Stage> = array.orEmpty().map { el ->
        val o = el.jsonObject
        Stage(
            date = o.str("date")?.let { LocalDate.parse(it.take(10)) },
            type = o.str("stageType"),
            name = o.str("stageName") ?: "",
            decision = o.str("decision"),
            printNumber = o.str("printNumber"),
            voting = (o["voting"] as? JsonObject)?.let { Voting(it.int("yes"), it.int("no"), it.int("abstain")) },
            children = parseStages(o["children"] as? JsonArray),
            votingKey = (o["voting"] as? JsonObject)?.let { v -> v.intOrNull("sitting")?.let { s -> v.intOrNull("votingNumber")?.let { VotingKey(s, it) } } },
            rapporteur = o.str("rapporteurID")?.toIntOrNull()?.let { Rapporteur(it, o.str("rapporteurName") ?: "") },
        )
    }

    private fun JsonObject.int(key: String): Int = intOrNull(key) ?: error("głosowanie bez pola $key")
    private fun JsonObject.intOrNull(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull

    private fun ByteArray.isZip() = size > 1 && this[0] == 'P'.code.toByte() && this[1] == 'K'.code.toByte()

    companion object {
        private val log = LoggerFactory.getLogger(SejmImport::class.java)
        private val WARSAW = ZoneId.of("Europe/Warsaw")
        private val PDF_PROPOSERS = setOf(Proposer.GOVERNMENT, Proposer.DEPUTIES)
        fun processResource(term: Int, number: String) = "process/term$term/$number"

        /** Tekst projektu (DOCX) druku; z pustym [number] to prefiks dla całej kadencji. */
        fun billTextResource(term: Int, number: String) = "bill-text/term$term/$number"

        /** Tekst z `word/document.xml` archiwum DOCX, bez znaczników; akapity oddzielone nową linią. */
        fun billText(docx: ByteArray): String {
            val zip = ZipInputStream(docx.inputStream())
            while (true) {
                val entry = zip.nextEntry ?: error("DOCX bez word/document.xml")
                if (entry.name == "word/document.xml") {
                    return zip.readBytes().decodeToString().replace("</w:p>", "\n").replace(Regex("<[^>]+>"), "")
                }
            }
        }

        /** Druk (JSON z listą załączników); z pustym [number] to prefiks dla całej kadencji. */
        fun printResource(term: Int, number: String) = "print/term$term/$number"
        fun printPdfResource(term: Int, number: String) = "print/term$term/$number/$number.pdf"
    }
}

