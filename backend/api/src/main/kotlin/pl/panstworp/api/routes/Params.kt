package pl.panstworp.api.routes

import io.ktor.http.Parameters
import io.ktor.server.plugins.BadRequestException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import pl.panstworp.api.services.PageRequest

internal const val MAX_PAGE_SIZE = 100
private const val DEFAULT_PAGE_SIZE = 20

/** Stronicowanie z zapytania: zły albo brakujący parametr daje wartość domyślną, a nie błąd. */
internal fun Parameters.pageRequest() = PageRequest(
    page = this["page"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1,
    pageSize = this["pageSize"]?.toIntOrNull()?.coerceIn(1, MAX_PAGE_SIZE) ?: DEFAULT_PAGE_SIZE,
)

/** Wartość parametru w zapisie z kontraktu (`@SerialName`) albo null. */
internal inline fun <reified E : Enum<E>> decodeEnum(value: String): E? =
    runCatching { Json.decodeFromString<E>(JsonPrimitive(value).toString()) }.getOrNull()

/** Opcjonalny parametr-enum: brak daje null, nieznana wartość 400 z listą dozwolonych. */
internal inline fun <reified E : Enum<E>> Parameters.optionalEnum(name: String, unknown: (String) -> String): E? =
    this[name]?.let { decodeEnum<E>(it) ?: throw BadRequestException(unknown(it)) }

/** Zapis wartości enuma w kontrakcie (`@SerialName`). */
internal inline fun <reified E : Enum<E>> serialNames(): String = enumValues<E>().joinToString { Json.encodeToString(it).trim('"') }
