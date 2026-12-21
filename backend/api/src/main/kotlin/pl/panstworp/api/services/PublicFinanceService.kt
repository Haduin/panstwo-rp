package pl.panstworp.api.services

import pl.panstworp.api.models.PublicFinanceEntity
import pl.panstworp.api.models.toDto
import pl.panstworp.persistence.repositories.PublicFinanceRepository

/** Sektor finansów publicznych poza budżetem państwa: szeregi czasowe MF; null, gdy podmiotu nie ma. */
class PublicFinanceService(private val repository: PublicFinanceRepository) {
    suspend fun entity(entity: String): PublicFinanceEntity? = repository.series(entity)?.toDto(entity)
}
