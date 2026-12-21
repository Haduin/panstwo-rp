package pl.panstworp.api.models

import kotlinx.serialization.Serializable

/** Źródło danych (`sejm`, `eli`, `trezor`, `mf-series`) i czas ostatniej udanej odpowiedzi z niego (ISO 8601). */
@Serializable
data class SourceFetch(val source: String, val lastFetchedAt: String)

fun Map<String, java.time.Instant>.toSourceFetches() = toSortedMap().map { (source, at) -> SourceFetch(source, at.toString()) }
