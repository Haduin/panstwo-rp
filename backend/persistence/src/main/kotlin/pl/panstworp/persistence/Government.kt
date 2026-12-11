package pl.panstworp.persistence

import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.*
import org.jetbrains.exposed.v1.core.statements.UpdateBuilder
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import pl.panstworp.domain.MinisterRole
import pl.panstworp.domain.PersonName
import java.time.LocalDate

internal const val MINISTER = "minister"

/** Skład Rady Ministrów w czasie: urzędy ministrów jako role osób (kind `minister`), zastępowane przy każdym wyprowadzeniu. */
class Government(private val db: Database) {
    /**
     * Zastępuje wszystkie role ministrów; osoba zachowuje ID między przebiegami (klucz: imię i nazwisko), a osoba bez ról jest usuwana.
     * [rawIds]: ELI postanowienia → id surowej odpowiedzi (PDF), z której wyprowadzono rolę.
     */
    fun saveMinisterRoles(roles: List<MinisterRole>, rawIds: Map<String, Long>) {
        transaction(db) {
            val r = PersonRoleTable
            val p = PersonTable
            val existing = r.join(p, JoinType.INNER, r.personId, p.id).select(p.id, p.firstLastName)
                .where { r.kind eq MINISTER }.associate { it[p.firstLastName] to it[p.id] }
            r.deleteWhere { kind eq MINISTER }
            val byPerson = roles.groupBy { it.person.firstLastName }
            p.deleteWhere { id inList (existing - byPerson.keys).values }
            for ((name, personRoles) in byPerson) {
                // pełniejsza forma: postanowienia raz podają drugie imię, raz nie
                val person = personRoles.map { it.person }.maxBy { it.secondName != null }
                val personId = existing[name]?.also { id -> p.update({ p.id eq id }) { it.person(person) } }
                    ?: (p.insert { it.person(person) } get p.id)
                r.batchInsert(personRoles) { role ->
                    this[r.personId] = personId
                    this[r.kind] = MINISTER
                    this[r.term] = null
                    this[r.sourceId] = role.source
                    this[r.active] = role.endedOn == null
                    this[r.startedOn] = role.startedOn
                    this[r.endedOn] = role.endedOn
                    this[r.office] = role.office
                    this[r.rawResponseId] = rawIds.getValue(role.source)
                }
            }
        }
    }

    /** Urzędy w Radzie Ministrów: najpierw sprawowane dziś, potem od ostatnio zakończonych; osoba jako imię i nazwisko. */
    fun ministerRoles(): List<StoredMinisterRole> = transaction(db) {
        val r = PersonRoleTable
        val p = PersonTable
        r.join(p, JoinType.INNER, r.personId, p.id).select(p.firstLastName, r.office, r.startedOn, r.endedOn, r.sourceId)
            .where { r.kind eq MINISTER }
            .map { StoredMinisterRole(it[r.office]!!, it[p.firstLastName], it[r.startedOn], it[r.endedOn], it[r.sourceId]) }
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

/** Urząd osoby w Radzie Ministrów, jak zapisany; [source]: ELI postanowienia, które rolę otwiera (albo zamyka, gdy powołanie jest sprzed zakresu danych). */
data class StoredMinisterRole(val office: String, val person: String, val startedOn: LocalDate?, val endedOn: LocalDate?, val source: String)
