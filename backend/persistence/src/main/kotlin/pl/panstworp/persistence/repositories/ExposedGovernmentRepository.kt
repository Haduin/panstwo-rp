package pl.panstworp.persistence.repositories

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import pl.panstworp.persistence.database.dbQuery
import pl.panstworp.persistence.tables.*
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder
import pl.panstworp.domain.MinisterRole
import pl.panstworp.domain.PersonName
import java.time.LocalDate

class ExposedGovernmentRepository(private val db: Database) : GovernmentRepository {
    override suspend fun saveMinisterRoles(roles: List<MinisterRole>, rawIds: Map<String, Long>) {
        db.dbQuery {
            val r = PersonRoleTable
            val p = PersonTable
            val existing = r.join(p, JoinType.INNER, r.personId, p.id).select(p.id, p.firstLastName)
                .where { r.kind eq MINISTER_ROLE }.associate { it[p.firstLastName] to it[p.id] }
            r.deleteWhere { kind eq MINISTER_ROLE }
            val byPerson = roles.groupBy { it.person.firstLastName }
            p.deleteWhere { id inList (existing - byPerson.keys).values }
            for ((name, personRoles) in byPerson) {
                // pełniejsza forma: postanowienia raz podają drugie imię, raz nie
                val person = personRoles.map { it.person }.maxBy { it.secondName != null }
                val personId = existing[name]?.also { id -> p.update({ p.id eq id }) { it.person(person) } }
                    ?: (p.insert { it.person(person) } get p.id)
                r.batchInsert(personRoles) { role ->
                    this[r.personId] = personId
                    this[r.kind] = MINISTER_ROLE
                    this[r.term] = null
                    this[r.sourceId] = role.source
                    this[r.active] = role.endedOn == null
                    this[r.startedOn] = role.startedOn
                    this[r.endedOn] = role.endedOn
                    this[r.endSource] = role.endSource
                    this[r.office] = role.office
                    this[r.rawResponseId] = rawIds.getValue(role.source)
                }
            }
        }
    }

    override suspend fun ministerRoles(): List<StoredMinisterRole> = db.dbQuery {
        val r = PersonRoleTable
        val p = PersonTable
        r.join(p, JoinType.INNER, r.personId, p.id).select(p.firstLastName, r.office, r.startedOn, r.endedOn, r.sourceId, r.endSource)
            .where { r.kind eq MINISTER_ROLE }
            .map { StoredMinisterRole(it.required(r.office), it[p.firstLastName], it[r.startedOn], it[r.endedOn], it[r.sourceId], it[r.endSource]) }
            .sortedWith(compareBy<StoredMinisterRole> { it.endedOn != null }.thenByDescending { it.endedOn }.thenBy { it.office }.thenBy { it.person })
    }

    private fun UpdateBuilder<*>.person(person: PersonName) {
        val p = PersonTable
        this[p.firstName] = person.firstName
        this[p.secondName] = person.secondName
        this[p.lastName] = person.lastName
        this[p.firstLastName] = person.firstLastName
        this[p.accusativeName] = person.accusative
    }
}
