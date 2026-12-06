package pl.panstworp.importcore

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import pl.panstworp.persistence.RawResponse
import pl.panstworp.persistence.RawResponses
import java.time.Instant

class SourceException(message: String) : Exception(message)

/** Pobiera zasób i zawsze zapisuje surową odpowiedź (także nieudaną), zanim ktokolwiek ją przetworzy (ADR-0001). */
class RawFetcher(private val client: SourceClient, private val raw: RawResponses) {
    /** [json]: odpowiedź zapisana jako JSON (`body_json`), czyli widoczna dla kroku wyprowadzania. */
    class Fetched(val rawId: Long, val fetchedAt: Instant, val status: Int, val body: ByteArray, val json: Boolean) {
        /** Treść jako JSON; 200 z czymś innym (np. strona przerwy technicznej) to błąd rekordu, a nie cichy brak danych. */
        fun requireJson(what: String = "odpowiedź"): JsonElement {
            if (!json) throw SourceException("$what nie jest JSON-em: ${body.decodeToString().take(80)}")
            return Json.parseToJsonElement(body.decodeToString())
        }
    }

    suspend fun fetch(runId: Long?, source: String, resource: String, url: String): Fetched {
        val response = client.get(url)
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
        // 204 to dla Trezora „brak danych”, a nie błąd; o znaczeniu decyduje import źródła.
        if (response.status != 200 && response.status != 204) throw SourceException("HTTP ${response.status} dla $url")
        return Fetched(rawId, fetchedAt, response.status, response.body, json)
    }
}

/** Pole tekstowe obiektu JSON; null, gdy go brak albo nie jest napisem. */
fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
