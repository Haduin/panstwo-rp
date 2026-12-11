package pl.panstworp.persistence.repositories

import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.LikePattern
import org.jetbrains.exposed.v1.core.ResultRow
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

internal fun Instant.odt(): OffsetDateTime = atOffset(ZoneOffset.UTC)

internal fun escapeLike(s: String) = s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

/** Wzorzec „zawiera” bez względu na wielkość liter, z zabezpieczonymi `%` i `_`. */
internal fun containsPattern(query: String) = LikePattern("%" + escapeLike(query.trim().lowercase()) + "%", '\\')

internal fun prefixPattern(prefix: String) = LikePattern(escapeLike(prefix) + "%", '\\')

/** Wartość kolumny, która w tym zapytaniu nie może być pusta (warunek `isNotNull`, agregat po niepustej grupie, para kolumn zapisywana razem). */
internal fun <T : Any> ResultRow.required(column: Expression<T?>): T =
    checkNotNull(this[column]) { "Pusta kolumna $column w wierszu, w którym nie może być pusta" }
