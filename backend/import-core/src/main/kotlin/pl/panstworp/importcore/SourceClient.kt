package pl.panstworp.importcore

import kotlinx.coroutines.delay
import kotlinx.coroutines.future.await
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import org.slf4j.LoggerFactory

/** [retryAfter]: nagłówek `Retry-After` w sekundach (429, 503), jeśli źródło go podało. */
class SourceResponse(val url: String, val status: Int, val contentType: String?, val body: ByteArray, val retryAfter: Duration? = null)

/** Silnik pobierania ze źródeł; w testach podstawiany nagranymi odpowiedziami. */
fun interface SourceClient {
    suspend fun get(url: String): SourceResponse
}

const val USER_AGENT = "panstwo-rp/0.1 (+https://github.com/Haduin/panstwo-rp)"

/**
 * Klient JDK z `User-Agent` projektu i odstępem między zapytaniami, żeby nie obciążać źródła.
 * [hostIntervals]: dłuższy odstęp dla hostów z limitem zapytań (np. Trezor) albo z zaporą (API Sejmu).
 * Ponawianie po zerwanym połączeniu i rozpoznanie blokady są w [RawFetcher], żeby działały też na nagraniach.
 */
class JdkSourceClient(
    private val minInterval: Duration = Duration.ofMillis(200),
    private val hostIntervals: Map<String, Duration> = emptyMap(),
) : SourceClient {
    private val http = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(20))
        .build()
    private val gate = Mutex()
    private var lastRequest = 0L
    private val log = LoggerFactory.getLogger(JdkSourceClient::class.java)

    override suspend fun get(url: String): SourceResponse {
        val interval = hostIntervals[URI(url).host] ?: minInterval
        gate.withLock {
            val wait = lastRequest + interval.toMillis() - System.currentTimeMillis()
            if (wait > 0) delay(wait)
            lastRequest = System.currentTimeMillis()
        }
        val request = HttpRequest.newBuilder(URI(url))
            .header("User-Agent", USER_AGENT)
            .timeout(Duration.ofMinutes(3))
            .GET()
            .build()
        val started = System.nanoTime()
        val response = http.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray()).await()
        log.debug("GET {} -> {} w {} ms, {} B", url, response.statusCode(), (System.nanoTime() - started) / 1_000_000, response.body().size)
        val retryAfter = response.headers().firstValue("Retry-After").orElse(null)?.trim()?.toLongOrNull()?.let(Duration::ofSeconds)
        return SourceResponse(url, response.statusCode(), response.headers().firstValue("Content-Type").orElse(null), response.body(), retryAfter)
    }
}
