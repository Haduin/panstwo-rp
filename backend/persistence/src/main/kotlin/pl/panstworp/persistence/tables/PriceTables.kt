package pl.panstworp.persistence.tables

import org.jetbrains.exposed.v1.core.Table

// Wskaźnik cen towarów i usług konsumpcyjnych (GUS BDL).

internal object ConsumerPriceIndexTable : Table("consumer_price_index") {
    val year = integer("year")
    val quarter = integer("quarter")
    val value = decimal("value", 8, 3)
    val rawResponseId = long("raw_response_id")
    override val primaryKey = PrimaryKey(year, quarter)
}
