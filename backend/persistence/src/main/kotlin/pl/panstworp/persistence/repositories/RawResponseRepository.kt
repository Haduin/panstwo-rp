package pl.panstworp.persistence.repositories

import java.time.Instant

/** Surowa odpowiedź źródła: JSON trafia do `body_json`, pliki do `body_bytes` (ADR-0001). */
class RawResponse(
    val source: String,
    val resource: String,
    val url: String,
    val fetchedAt: Instant,
    val status: Int,
    val contentType: String?,
    val bodyJson: String?,
    val bodyBytes: ByteArray?,
)

data class StoredJson(val id: Long, val resource: String, val fetchedAt: Instant, val body: String)

/** Surowa odpowiedź zapisana jako bajty (DOCX, PDF). */
class StoredFile(val id: Long, val resource: String, val body: ByteArray)
class StoredBytes(val id: Long, val fetchedAt: Instant, val body: ByteArray)

/** Surowe kopie odpowiedzi źródeł; z nich wyprowadzamy dane domenowe (ADR-0001). */
interface RawResponseRepository {
    suspend fun save(runId: Long?, r: RawResponse): Long

    /** Najnowsza udana odpowiedź JSON dla każdego zasobu zaczynającego się od [resourcePrefix]. */
    suspend fun latestJson(source: String, resourcePrefix: String): List<StoredJson>

    /** Najnowsza udana odpowiedź z bajtami (plik) dla każdego zasobu zaczynającego się od [resourcePrefix]. */
    suspend fun latestFiles(source: String, resourcePrefix: String): List<StoredFile>

    /** Id najnowszej udanej odpowiedzi JSON każdego zasobu z prefiksem, bez treści: do sprawdzenia, czego brakuje albo co się zmieniło. */
    suspend fun latestJsonIds(source: String, resourcePrefix: String): Map<String, Long>

    /** Czas ostatniej udanej odpowiedzi każdego źródła (sejm, eli, trezor): kiedy ostatnio pobraliśmy z niego dane. */
    suspend fun lastFetched(): Map<String, Instant>

    /** Najnowsza udana odpowiedź z plikiem (PDF, DOCX) dla zasobu [resource]. */
    suspend fun latestBytes(source: String, resource: String): StoredBytes?
}
