package pl.panstworp.persistence.repositories

import pl.panstworp.domain.ConsumerPriceIndex
import java.time.Instant

/** Szereg CPI z odpowiedzią źródłową, z której pochodzi: adres i czas pobrania. */
class PriceIndexSeries(val url: String, val fetchedAt: Instant, val values: List<ConsumerPriceIndex>)

/** Wskaźnik cen towarów i usług konsumpcyjnych (GUS BDL). */
interface PriceIndexRepository {
    /** Zastępuje cały szereg w jednej transakcji: odpowiedź BDL zawsze zawiera pełną historię. */
    suspend fun replaceAll(values: List<ConsumerPriceIndex>, rawResponseId: Long)

    /** Szereg od najstarszego roku, w roku najpierw średnia (kwartał 0), potem kwartały; null, gdy go jeszcze nie ma. */
    suspend fun consumerPrices(): PriceIndexSeries?
}
