package pl.panstworp.api.services

import pl.panstworp.api.models.SourceFetch
import pl.panstworp.api.models.toSourceFetches
import pl.panstworp.persistence.repositories.RawResponseRepository

/** Stan źródeł danych: kiedy ostatnio udało się z nich pobrać. */
class SourceService(private val raw: RawResponseRepository) {
    suspend fun lastFetches(): List<SourceFetch> = raw.lastFetched().toSourceFetches()
}
