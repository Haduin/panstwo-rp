package pl.panstworp.persistence.repositories

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import pl.panstworp.domain.PublicFinanceValue
import pl.panstworp.persistence.database.dbQuery
import pl.panstworp.persistence.tables.*

class ExposedPublicFinanceRepository(private val db: Database) : PublicFinanceRepository {
    override suspend fun replaceAll(values: List<PublicFinanceValue>, rawResponseId: Long) {
        db.dbQuery {
            val t = PublicFinanceSeriesTable
            t.deleteAll()
            t.batchInsert(values, shouldReturnGeneratedValues = false) { v ->
                this[t.entity] = v.entity
                this[t.position] = v.position
                this[t.subject] = v.subject
                this[t.item] = v.item
                this[t.unit] = v.unit
                this[t.year] = v.year
                this[t.quarter] = v.quarter
                this[t.value] = v.value
                this[t.rawResponseId] = rawResponseId
            }
        }
    }

    override suspend fun series(entity: String): PublicFinanceSeries? = db.dbQuery {
        val t = PublicFinanceSeriesTable
        val r = RawResponseTable
        val rows = t.join(r, JoinType.INNER, t.rawResponseId, r.id).select(t.columns + r.url + r.fetchedAt)
            .where { t.entity eq entity }
            .orderBy(t.position to SortOrder.ASC, t.year to SortOrder.ASC, t.quarter to SortOrder.ASC)
            .toList()
        rows.firstOrNull()?.let { first ->
            PublicFinanceSeries(
                url = first[r.url],
                fetchedAt = first[r.fetchedAt].toInstant(),
                values = rows.map {
                    PublicFinanceValue(it[t.entity], it[t.subject], it[t.item], it[t.unit], it[t.position], it[t.year], it[t.quarter], it[t.value])
                },
            )
        }
    }

    override suspend fun stateBudgetJstTaxShares(): List<JstTaxShare> = db.dbQuery {
        val v = BudgetJstTaxShareView
        val sum = v.executed.sum()
        v.select(v.year, v.month, v.tax, sum)
            // bez metropolii (75634), której MF nie liczy do JST w szeregach: różnica PIT 2018–2025 to dokładnie jej udział (np. 2025: 0,615 mld zł)
            .where { (v.month inList listOf(3, 6, 9, 12)) and (v.level neq "metropolitan_union") }
            .groupBy(v.year, v.month, v.tax)
            .orderBy(v.year to SortOrder.ASC, v.month to SortOrder.ASC, v.tax to SortOrder.ASC)
            .map { JstTaxShare(it[v.year], it[v.month], it[v.tax], it.required(sum)) }
    }
}
