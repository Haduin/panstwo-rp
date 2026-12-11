package pl.panstworp.persistence.tables

import org.jetbrains.exposed.v1.core.Table

// Szeregi czasowe MF „Finanse publiczne” (dane.gov.pl, zbiór 4315).

internal object PublicFinanceSeriesTable : Table("public_finance_series") {
    val entity = text("entity")
    val position = integer("position")
    val subject = text("subject")
    val item = text("item")
    val unit = text("unit")
    val year = integer("year")
    val quarter = integer("quarter")
    val value = decimal("value", 24, 9)
    val rawResponseId = long("raw_response_id")
    override val primaryKey = PrimaryKey(entity, position, year, quarter)
}
