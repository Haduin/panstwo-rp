package pl.panstworp.persistence.repositories

import pl.panstworp.domain.PublicFinanceValue
import java.math.BigDecimal
import java.time.Instant

/** Szereg podmiotu z plikiem źródłowym, z którego pochodzi: adres i czas pobrania. */
class PublicFinanceSeries(val url: String, val fetchedAt: Instant, val values: List<PublicFinanceValue>)

/** Udziały JST w PIT albo CIT według Rb-27 budżetu państwa, narastająco do końca miesiąca (zł, ze znakiem minus jak w źródle). */
data class JstTaxShare(val year: Int, val month: Int, val tax: String, val executed: BigDecimal)

/** Szeregi czasowe MF (zbiór 4315) i dane do ich samokontroli. */
interface PublicFinanceRepository {
    /** Zastępuje wszystkie szeregi w jednej transakcji: plik MF zawsze zawiera pełną historię. */
    suspend fun replaceAll(values: List<PublicFinanceValue>, rawResponseId: Long)

    /** Szereg podmiotu (arkusza) w kolejności wierszy i kwartałów; null, gdy go nie ma. */
    suspend fun series(entity: String): PublicFinanceSeries?

    /**
     * Udziały JST w PIT (§ 001x) i CIT (§ 002x) z Rb-27 (rozdziały 75621, 75622, 75623, 75640; bez metropolii 75634, jak w szeregach MF), bez sprawozdań zbiorczych,
     * dla miesięcy kończących kwartał; tylko okresy, w których są takie pozycje.
     */
    suspend fun stateBudgetJstTaxShares(): List<JstTaxShare>
}
