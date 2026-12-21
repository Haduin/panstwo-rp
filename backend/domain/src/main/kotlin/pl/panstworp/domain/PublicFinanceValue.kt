package pl.panstworp.domain

import java.math.BigDecimal

/**
 * Wartość szeregu czasowego MF (dane.gov.pl, zbiór 4315) za jeden kwartał, nie narastająco.
 * [entity]: arkusz (BP, JST, FUS, FER, FP, NFZ, BGK); [subject]: podmiot z kolumny „podmiot” (w arkuszu BGK kilka funduszy);
 * [position]: numer wiersza w arkuszu, czyli kolejność pozycji i klucz wiersza; [unit]: jednostka ze źródła („mln zł”, „mld zł”).
 */
data class PublicFinanceValue(
    val entity: String,
    val subject: String,
    val item: String,
    val unit: String,
    val position: Int,
    val year: Int,
    val quarter: Int,
    val value: BigDecimal,
)
