package pl.panstworp.importcore

import java.nio.file.Files
import kotlin.io.path.deleteIfExists
import kotlin.io.path.writeBytes

/** Tekst z PDF z zachowanym układem kolumn (tabele OSR); implementację da się wymienić. */
fun interface PdfText {
    fun extract(pdf: ByteArray): String
}

fun ByteArray.isPdf() = size > 4 && decodeToString(0, 5) == "%PDF-"

/** Zewnętrzne `pdftotext -layout` (poppler-utils); brak programu w systemie kończy się wyjątkiem. */
object PdftotextLayout : PdfText {
    override fun extract(pdf: ByteArray): String {
        val file = Files.createTempFile("druk", ".pdf")
        try {
            file.writeBytes(pdf)
            val process = ProcessBuilder("pdftotext", "-layout", "-enc", "UTF-8", file.toString(), "-").start()
            val text = process.inputStream.bufferedReader().readText()
            if (process.waitFor() != 0) {
                throw SourceException("pdftotext: ${process.errorStream.bufferedReader().readText().take(200)}")
            }
            return text
        } finally {
            file.deleteIfExists()
        }
    }
}
