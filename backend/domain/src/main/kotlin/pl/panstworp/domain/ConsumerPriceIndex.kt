package pl.panstworp.domain

import java.math.BigDecimal

/**
 * Wskaźnik cen towarów i usług konsumpcyjnych (CPI, GUS) rok do roku: analogiczny okres poprzedniego roku = 100.
 * [quarter] 0 to średnia roczna, 1–4 to kwartał (dla roku, którego średniej GUS jeszcze nie podał).
 */
data class ConsumerPriceIndex(val year: Int, val quarter: Int, val value: BigDecimal)
