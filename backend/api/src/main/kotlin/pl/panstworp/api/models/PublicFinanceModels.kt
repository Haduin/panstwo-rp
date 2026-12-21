package pl.panstworp.api.models

import kotlinx.serialization.Serializable
import pl.panstworp.persistence.repositories.PublicFinanceSeries

/** Wartość za jeden kwartał (nie narastająco), w jednostce wiersza. */
@Serializable
data class QuarterValue(val year: Int, val quarter: Int, val value: Double)

/** Pozycja szeregu: podmiot (w arkuszu BGK kilka funduszy), nazwa pozycji jak w źródle, jednostka („mln zł” albo „mld zł”). Kwartały „b.d.” pominięte. */
@Serializable
data class PublicFinanceRow(val subject: String, val item: String, val unit: String, val values: List<QuarterValue>)

/** Szeregi czasowe podmiotu z pliku MF (dane.gov.pl, zbiór 4315): adres pliku, czas pobrania i pozycje w kolejności arkusza. */
@Serializable
data class PublicFinanceEntity(val entity: String, val sourceUrl: String, val fetchedAt: String, val rows: List<PublicFinanceRow>)

fun PublicFinanceSeries.toDto(entity: String) = PublicFinanceEntity(
    entity = entity,
    sourceUrl = url,
    fetchedAt = fetchedAt.toString(),
    rows = values.groupBy { it.position }.values.map { row ->
        val first = row.first()
        PublicFinanceRow(first.subject, first.item, first.unit, row.map { QuarterValue(it.year, it.quarter, it.value.toDouble()) })
    },
)
