package pl.panstworp.api.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import pl.panstworp.persistence.repositories.ImportRunRecord

@Serializable
data class ImportError(val key: String, val message: String)

/** Źródło wyzwalacza importu; `mps`: posłowie, kluby, komisje i głosowania; `government`: skład Rady Ministrów; `public_finance`: szeregi czasowe MF sektora finansów publicznych; `inflation`: wskaźnik cen konsumpcyjnych z GUS BDL; `all` to wszystkie po kolei w jednym przebiegu. */
@Serializable
enum class ImportSourceDto {
    @SerialName("sejm") SEJM, @SerialName("mps") MPS, @SerialName("eli") ELI, @SerialName("government") GOVERNMENT, @SerialName("budget") BUDGET,
    @SerialName("public_finance") PUBLIC_FINANCE, @SerialName("inflation") INFLATION, @SerialName("all") ALL,
}

/**
 * Przebieg importu. `source`: sejm, eli, budget albo all;
 * `mode`: `manual` (z wyzwalacza), `nightly` (z harmonogramu) albo `rederive` (przeliczenie z surowych kopii bez zapytań).
 */
@Serializable
data class ImportRun(
    val id: Long,
    val source: String,
    val mode: String,
    val startedAt: String,
    val finishedAt: String?,
    val recordCount: Int?,
    val errors: List<ImportError>,
)

fun ImportRunRecord.toDto() = ImportRun(
    id = id,
    source = source,
    mode = mode,
    startedAt = startedAt.toString(),
    finishedAt = finishedAt?.toString(),
    recordCount = recordCount,
    errors = errors.map { ImportError(it.key, it.message) },
)
