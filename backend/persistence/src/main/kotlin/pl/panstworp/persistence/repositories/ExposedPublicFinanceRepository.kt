package pl.panstworp.persistence.repositories

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import pl.panstworp.domain.PublicFinanceValue
import pl.panstworp.persistence.database.dbQuery
import pl.panstworp.persistence.tables.*
import java.math.BigDecimal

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
        val b = BudgetItemTable
        val sum = b.executed.sum()
        b.select(b.year, b.month, b.paragraph, sum)
            .where {
                (b.report eq "rb27") and not(b.aggregate) and (b.month inList listOf(3, 6, 9, 12)) and
                    (b.chapter inList JST_SHARE_CHAPTERS) and ((b.paragraph like "001%") or (b.paragraph like "002%"))
            }
            .groupBy(b.year, b.month, b.paragraph)
            .groupBy({ Triple(it[b.year], it[b.month], if (it[b.paragraph].startsWith("001")) "pit" else "cit") }, { it.required(sum) })
            .map { (key, sums) -> JstTaxShare(key.first, key.second, key.third, sums.reduce(BigDecimal::add)) }
            .sortedWith(compareBy({ it.year }, { it.month }, { it.tax }))
    }

    private companion object {
        // gminy, powiaty, województwa, miasta na prawach powiatu (od 2025); bez metropolii (75634), której MF nie liczy do JST w szeregach:
        // różnica PIT 2018–2025 to dokładnie 75634 (np. 2025: 0,615 mld zł)
        val JST_SHARE_CHAPTERS = listOf("75621", "75622", "75623", "75640")
    }
}
