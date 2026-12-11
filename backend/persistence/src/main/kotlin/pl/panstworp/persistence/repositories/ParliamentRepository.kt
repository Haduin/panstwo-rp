package pl.panstworp.persistence.repositories

import pl.panstworp.domain.Club
import pl.panstworp.domain.Committee
import pl.panstworp.domain.Mp
import pl.panstworp.domain.VotingRecord

/** Poseł kadencji do dopasowania nazwisk z druków: [firstLastName] w mianowniku, [accusativeName] w bierniku. */
data class MpName(val id: Int, val firstLastName: String, val accusativeName: String?)

/** Proces, do którego etapu prowadzi głosowanie (głosowanie ustawowe). */
data class VotingProcess(val number: String, val title: String)

/** Głosowanie z nazwiskami głosujących (ID posła → imię i nazwisko) i procesami, których dotyczy (puste: głosowanie nieustawowe). */
data class StoredVoting(val record: VotingRecord, val names: Map<Int, String>, val processes: List<VotingProcess>)

/** Głosowanie z listy (bez głosów imiennych); [legislative]: należy do etapu procesu legislacyjnego. */
data class VotingSummary(val record: VotingRecord, val legislative: Boolean)

/** Posłowie, kluby, komisje i głosowania Sejmu; dane kadencji zastępowane przy każdym wyprowadzeniu. */
interface ParliamentRepository {
    /**
     * Zapisuje posłów kadencji jako osoby z rolą `mp`; mandat (kadencja, ID z `/MP`) zachowuje swoją osobę między przebiegami.
     * shortcut: osoba tworzona dla każdego mandatu osobno, łączenie tej samej osoby między kadencjami i źródłami w #66.
     */
    suspend fun saveMps(term: Int, mps: List<Mp>, rawResponseId: Long)
    suspend fun mpNames(term: Int): List<MpName>
    suspend fun saveClubs(term: Int, clubs: List<Club>)
    suspend fun saveCommittees(term: Int, committees: List<Committee>)

    /** Liczba klubów i komisji kadencji oraz członków komisji (do testów i kontroli przebiegu). */
    suspend fun counts(term: Int): Map<String, Long>

    /** Zastępuje głosowanie razem z głosami imiennymi. */
    suspend fun saveVoting(v: VotingRecord, rawResponseId: Long)

    /** Id surowych odpowiedzi, z których wyprowadzono zapisane głosowania kadencji: nowsza odpowiedź oznacza głosowanie do przeliczenia. */
    suspend fun votingRawIds(term: Int): Set<Long>

    suspend fun voting(term: Int, sitting: Int, number: Int): StoredVoting?

    /**
     * Głosowania kadencji bez głosów imiennych, od najnowszych. [query] szuka w temacie i tytule bez względu na wielkość
     * liter; [legislative] = true: tylko głosowania z etapów procesów legislacyjnych, false: tylko pozostałe.
     */
    suspend fun votings(term: Int, sitting: Int?, legislative: Boolean?, query: String?, offset: Long, limit: Int): Page<VotingSummary>

    /** Numery posiedzeń kadencji, na których są głosowania, od najnowszego. */
    suspend fun sittings(term: Int): List<Int>
}
