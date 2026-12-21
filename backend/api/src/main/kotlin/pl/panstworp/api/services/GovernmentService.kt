package pl.panstworp.api.services

import pl.panstworp.api.models.MinisterRoleDto
import pl.panstworp.api.models.toDto
import pl.panstworp.persistence.repositories.GovernmentRepository

/** Skład Rady Ministrów dla API. */
class GovernmentService(private val government: GovernmentRepository) {
    suspend fun ministerRoles(): List<MinisterRoleDto> = government.ministerRoles().map { it.toDto() }
}
