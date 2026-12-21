package pl.panstworp.domain

import java.time.LocalDate

const val PRIME_MINISTER = "Prezes Rady Ministrów"

/** Osoba z postanowienia Prezydenta: imiona i nazwisko w mianowniku i [accusative], forma z aktu (biernik, jak `accusativeName` posła w API Sejmu). */
data class PersonName(val firstName: String, val secondName: String?, val lastName: String, val accusative: String) {
    val firstLastName get() = "$firstName $lastName"
}

/**
 * Powołanie ([appoint]) albo odwołanie osoby z urzędów (w mianowniku, np. „Minister Finansów”).
 * [leavesCabinet]: odwołanie ze składu Rady Ministrów, czyli ze wszystkich urzędów, nie tylko wymienionych.
 */
data class CabinetChange(val appoint: Boolean, val person: PersonName, val offices: List<String>, val leavesCabinet: Boolean = false)

/** Postanowienie Prezydenta z Monitora Polskiego ([eli], np. MP/2025/690); [changes] puste dla przyjęcia dymisji rządu i desygnowania, bo nie zmieniają składu. */
data class CabinetDecision(val eli: String, val effectiveOn: LocalDate, val changes: List<CabinetChange>)

/**
 * Urząd osoby w Radzie Ministrów. [endedOn]: dzień odwołania, w którym osoba już urzędu nie sprawuje (tego dnia sprawuje go następca).
 * [startedOn] null: powołanie sprzed zakresu danych, znamy tylko odwołanie. [source]: ELI postanowienia, które rolę otwiera (albo zamyka, gdy nie znamy powołania).
 * [endSource]: ELI postanowienia, które rolę zamyka (odwołanie albo powołanie nowego Prezesa Rady Ministrów).
 */
data class MinisterRole(
    val person: PersonName,
    val office: String,
    val startedOn: LocalDate?,
    val endedOn: LocalDate?,
    val source: String,
    val endSource: String? = null,
) {
    fun heldOn(day: LocalDate) = (startedOn == null || startedOn <= day) && (endedOn == null || day < endedOn)
}

/**
 * Urzędy w Radzie Ministrów odtworzone z postanowień w kolejności wejścia w życie (tego samego dnia według pozycji w M.P., więc odwołanie przed powołaniem).
 * Powołanie Prezesa Rady Ministrów to nowy rząd: wszystkie dotychczasowe urzędy kończą się tego dnia (rząd po dymisji działa do powołania następcy, art. 162 ust. 3 Konstytucji).
 * shortcut: osobę rozpoznajemy po imieniu i nazwisku w mianowniku; urzędy objęte przed pierwszym pobranym postanowieniem i niczym potem nie zmienione są niewidoczne.
 */
fun ministerRoles(decisions: List<CabinetDecision>): List<MinisterRole> {
    val open = mutableListOf<MinisterRole>()
    val closed = mutableListOf<MinisterRole>()
    fun close(role: MinisterRole, by: CabinetDecision) {
        open.remove(role)
        closed += role.copy(endedOn = by.effectiveOn, endSource = by.eli)
    }
    val ordered = decisions.sortedWith(compareBy({ it.effectiveOn }, { it.eli.substringBeforeLast('/') }, { it.eli.substringAfterLast('/').toInt() }))
    for (decision in ordered) {
        for (change in decision.changes) {
            val held = open.filter { it.person.firstLastName == change.person.firstLastName }
            if (change.appoint) {
                if (PRIME_MINISTER in change.offices) open.toList().forEach { close(it, decision) }
                for (office in change.offices) {
                    // powołanie na urząd już sprawowany (np. wymieniony obok nowego) nie zmienia daty objęcia
                    if (held.none { it.office == office && it in open }) open += MinisterRole(change.person, office, decision.effectiveOn, null, decision.eli)
                }
            } else {
                val ending = if (change.leavesCabinet) held else held.filter { it.office in change.offices }
                ending.forEach { close(it, decision) }
                (change.offices - ending.map { it.office }.toSet()).forEach {
                    closed += MinisterRole(change.person, it, null, decision.effectiveOn, decision.eli, decision.eli)
                }
            }
        }
    }
    return closed + open
}

/** Urząd upoważniony w piśmie przewodnim projektu rządowego do przedstawiania stanowiska Rządu; [mention]: cały fragment pisma, czasem z nazwiskiem. */
data class AuthorizedOffice(val office: String, val mention: String)

/**
 * Przedstawiciel Rządu przy projekcie: urząd i osoba, która go sprawowała w dniu wpłynięcia projektu.
 * [person] null: nikt z pobranego składu rządu (urząd spoza Rady Ministrów, np. pełnomocnik, albo kilka osób na tym urzędzie bez nazwiska w piśmie).
 * [appointedBy]: ELI postanowienia, które otwiera rolę tej osoby.
 */
data class GovernmentRepresentative(val office: String, val person: String? = null, val appointedBy: String? = null)
