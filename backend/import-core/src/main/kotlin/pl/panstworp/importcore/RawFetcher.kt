package pl.panstworp.importcore

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.coroutines.delay
import org.slf4j.LoggerFactory
import pl.panstworp.persistence.repositories.RawResponse
import pl.panstworp.persistence.repositories.RawResponseRepository
import java.io.IOException
import java.net.URI
import java.net.http.HttpTimeoutException
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap

class SourceException(message: String) : Exception(message)

/** Źródło odrzuca zapytania (zapora, limit): przerywa cały przebieg, bo kolejne zapytania tylko przedłużają blokadę. */
class SourceBlockedException(message: String) : Exception(message)

/**
 * Pobiera zasób i zawsze zapisuje surową odpowiedź (także nieudaną), zanim ktokolwiek ją przetworzy (ADR-0001).
 * Zerwane połączenie ([IOException]) ponawia po przerwach [RETRY_DELAYS]. Blokada (strona zapory „Request Rejected”, 429, 503)
 * kończy się [SourceBlockedException], a do hosta nie idzie żadne zapytanie przez `Retry-After` albo [BLOCK_PAUSE].
 */
class RawFetcher(private val client: SourceClient, private val raw: RawResponseRepository) {
    private val blockedUntil = ConcurrentHashMap<String, Instant>()
    /** [json]: odpowiedź zapisana jako JSON (`body_json`), czyli widoczna dla kroku wyprowadzania. */
    class Fetched(val rawId: Long, val fetchedAt: Instant, val status: Int, val body: ByteArray, val json: Boolean) {
        /** Treść jako JSON; 200 z czymś innym (np. strona przerwy technicznej) to błąd rekordu, a nie cichy brak danych. */
        fun requireJson(what: String = "odpowiedź"): JsonElement {
            if (!json) throw SourceException("$what nie jest JSON-em: ${body.decodeToString().take(80)}")
            return Json.parseToJsonElement(body.decodeToString())
        }
    }

    suspend fun fetch(runId: Long?, source: String, resource: String, url: String): Fetched {
        val host = URI(url).host
        blockedUntil[host]?.takeIf { Instant.now() < it }?.let { throw SourceBlockedException(blocked(host, "wcześniej odrzucił zapytania", it)) }
        val response = getRetrying(url)
        val fetchedAt = Instant.now()
        val json = response.contentType?.contains("json", ignoreCase = true) == true && response.status == 200
        val rawId = raw.save(
            runId,
            RawResponse(
                source = source,
                resource = resource,
                url = url,
                fetchedAt = fetchedAt,
                status = response.status,
                contentType = response.contentType,
                bodyJson = if (json) response.body.decodeToString() else null,
                bodyBytes = if (json) null else response.body,
            ),
        )
        blockReason(response)?.let { reason ->
            val until = fetchedAt + (response.retryAfter ?: BLOCK_PAUSE)
            blockedUntil[host] = until
            throw SourceBlockedException(blocked(host, reason, until))
        }
        // 204 to dla Trezora „brak danych”, a nie błąd; o znaczeniu decyduje import źródła.
        if (response.status != 200 && response.status != 204) throw SourceException("HTTP ${response.status} dla $url")
        return Fetched(rawId, fetchedAt, response.status, response.body, json)
    }

    // API Sejmu zamyka część połączeń bez odpowiedzi („header parser received no bytes”); zwykle drugie podejście przechodzi
    private suspend fun getRetrying(url: String): SourceResponse {
        for (pause in RETRY_DELAYS) {
            try {
                return client.get(url)
            } catch (e: IOException) {
                // serwer, który nie odpowiada, nie odpowie i za drugim razem; ponowienie tylko potraja czekanie
                if (e is HttpTimeoutException) throw e
                log.warn("Zerwane połączenie z {}: {}; ponowienie za {} s", url, e.message, pause.toSeconds())
                delay(pause.toMillis())
            }
        }
        return client.get(url)
    }

    private fun blocked(host: String, reason: String, until: Instant) =
        "$host $reason; przebieg przerwany, kolejne zapytania do tego serwera najwcześniej o ${HOUR.format(until)}"

    private companion object {
        val RETRY_DELAYS: List<Duration> = listOf(Duration.ofSeconds(1), Duration.ofSeconds(5))
        val BLOCK_PAUSE: Duration = Duration.ofHours(1)
        val log = LoggerFactory.getLogger(RawFetcher::class.java)
        val HOUR: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.of("Europe/Warsaw"))
    }
}

/** Odpowiedź zapory albo limitu zamiast danych; zwykła strona przerwy technicznej to nadal błąd rekordu. */
private fun blockReason(response: SourceResponse): String? = when {
    response.status == 429 || response.status == 503 -> "odpowiada HTTP ${response.status}"
    response.contentType?.contains("html", ignoreCase = true) == true &&
        response.body.decodeToString().contains("Request Rejected") -> "odrzuca zapytania (strona zapory „Request Rejected” zamiast danych)"
    else -> null
}

/** Pole tekstowe obiektu JSON; null, gdy go brak albo nie jest napisem. */
fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
