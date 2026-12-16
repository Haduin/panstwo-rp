package pl.panstworp.persistence.repositories

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import pl.panstworp.domain.ConsumerPriceIndex
import pl.panstworp.persistence.database.dbQuery
import pl.panstworp.persistence.tables.*

class ExposedPriceIndexRepository(private val db: Database) : PriceIndexRepository {
    override suspend fun replaceAll(values: List<ConsumerPriceIndex>, rawResponseId: Long) {
        db.dbQuery {
            val t = ConsumerPriceIndexTable
            t.deleteAll()
            t.batchInsert(values, shouldReturnGeneratedValues = false) { v ->
                this[t.year] = v.year
                this[t.quarter] = v.quarter
                this[t.value] = v.value
                this[t.rawResponseId] = rawResponseId
            }
        }
    }

    override suspend fun consumerPrices(): PriceIndexSeries? = db.dbQuery {
        val t = ConsumerPriceIndexTable
        val r = RawResponseTable
        val rows = t.join(r, JoinType.INNER, t.rawResponseId, r.id).select(t.columns + r.url + r.fetchedAt)
            .orderBy(t.year to SortOrder.ASC, t.quarter to SortOrder.ASC)
            .toList()
        rows.firstOrNull()?.let { first ->
            PriceIndexSeries(first[r.url], first[r.fetchedAt].toInstant(), rows.map { ConsumerPriceIndex(it[t.year], it[t.quarter], it[t.value]) })
        }
    }
}
