package pl.panstworp.persistence.repositories

import pl.panstworp.domain.MinisterRole
import java.time.LocalDate

/**
 * Urząd osoby w Radzie Ministrów, jak zapisany; [source]: ELI postanowienia, które rolę otwiera (albo zamyka, gdy powołanie jest sprzed zakresu danych),
 * [endSource]: ELI postanowienia, które rolę zamyka.
 */
data class StoredMinisterRole(val office: String, val person: String, val startedOn: LocalDate?, val endedOn: LocalDate?, val source: String, val endSource: String? = null)

/** Skład Rady Ministrów w czasie: urzędy ministrów jako role osób (kind `minister`), zastępowane przy każdym wyprowadzeniu. */
interface GovernmentRepository {
    /**
     * Zastępuje wszystkie role ministrów; osoba zachowuje ID między przebiegami (klucz: imię i nazwisko), a osoba bez ról jest usuwana.
     * [rawIds]: ELI postanowienia → id surowej odpowiedzi (PDF), z której wyprowadzono rolę.
     */
    suspend fun saveMinisterRoles(roles: List<MinisterRole>, rawIds: Map<String, Long>)

    /** Urzędy w Radzie Ministrów: najpierw sprawowane dziś, potem od ostatnio zakończonych; osoba jako imię i nazwisko. */
    suspend fun ministerRoles(): List<StoredMinisterRole>
}
