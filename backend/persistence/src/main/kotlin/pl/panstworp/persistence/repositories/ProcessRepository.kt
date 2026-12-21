package pl.panstworp.persistence.repositories

import pl.panstworp.domain.Amendment
import pl.panstworp.domain.AuthorizedOffice
import pl.panstworp.domain.GovernmentRepresentative
import pl.panstworp.domain.LegalAct
import pl.panstworp.domain.LegislativeProcess
import pl.panstworp.domain.Osr
import pl.panstworp.domain.ProjectStatus
import pl.panstworp.domain.Sponsor
import pl.panstworp.domain.Stage
import java.time.Instant
import java.time.LocalDate

/** [entryDates]: dni wejścia w życie ustawy (zmian, a gdy ELI ich nie podaje, samej ustawy); puste, dopóki ustawy nie ma w ELI. */
data class StoredProcess(val process: LegislativeProcess, val fetchedAt: Instant, val entryDates: List<LocalDate> = emptyList())

/**
 * [publication]: ustawa w ELI (gdy proces ma adres ELI i import ELI ją pobrał), [amendments]: akty zmieniane,
 * [citedActs]: akty przywołane w tekście projektu bez adresu ELI (niepotwierdzone),
 * [osr]: null, gdy nie ma OSR z pkt 6 (projekt nierządowy, PDF bez OSR albo niepobrany),
 * [sponsors]: podpisani pod projektem poselskim (puste dla innych projektów i dla druku bez warstwy tekstowej),
 * [representatives]: urzędy upoważnione do przedstawiania stanowiska Rządu (projekt rządowy) z osobami w dniu wpłynięcia.
 */
data class StoredProcessDetail(
    val stored: StoredProcess,
    val stages: List<Stage>,
    val publication: LegalAct? = null,
    val amendments: List<Amendment> = emptyList(),
    val citedActs: List<LegalAct> = emptyList(),
    val osr: Osr? = null,
    val sponsors: List<Sponsor> = emptyList(),
    val representatives: List<GovernmentRepresentative> = emptyList(),
)

/** Akt prawny razem z surową odpowiedzią ELI, z której go wyprowadzono. */
data class LegalActSource(val act: LegalAct, val rawResponseId: Long)

/** Procesy legislacyjne z etapami, aktami prawnymi, OSR, wnioskodawcami i przedstawicielami Rządu. */
interface ProcessRepository {
    /** Zapisuje proces razem z drzewem etapów; poprzednie etapy procesu są zastępowane. */
    suspend fun upsert(p: LegislativeProcess, stages: List<Stage>, rawResponseId: Long, fetchedAt: Instant)

    /**
     * Lista od ostatnio zmienionych; [query] szuka w tytule bez względu na wielkość liter.
     * [law] = true: tylko ustawy (bez statusu), false: tylko projekty ustaw; [status] zawęża projekty.
     */
    suspend fun search(query: String?, law: Boolean?, status: ProjectStatus?, offset: Long, limit: Int): Page<StoredProcess>

    suspend fun get(term: Int, number: String): StoredProcessDetail?

    /** Adresy ELI procesów kadencji, które je mają: numer druku → adres. */
    suspend fun eliAddresses(term: Int): Map<String, String>

    /** Numery druków procesów kadencji bez adresu ELI (projekty ustaw i ustawy jeszcze nieogłoszone). */
    suspend fun numbersWithoutEli(term: Int): Set<String>

    /** Zapisuje akty przywołane w tekście projektu; poprzednie akty przywołane procesu są zastępowane. */
    suspend fun saveCitations(term: Int, number: String, cited: List<LegalActSource>)

    /** Zastępuje podpisanych pod projektem poselskim. Proces musi już być zapisany. */
    suspend fun saveSponsors(term: Int, number: String, sponsors: List<Sponsor>)

    /** Zastępuje urzędy upoważnione przy projekcie rządowym. Proces musi już być zapisany. */
    suspend fun saveAuthorizedOffices(term: Int, number: String, offices: List<AuthorizedOffice>)

    /** Zastępuje OSR procesu; null usuwa poprzedni. Proces musi już być zapisany. */
    suspend fun saveOsr(term: Int, number: String, osr: Osr?)

    /** Zapisuje ustawę i akty zmieniane (każdy akt raz, wspólny dla procesów); poprzednie akty zmieniane procesu są zastępowane. */
    suspend fun saveLaw(term: Int, number: String, law: LegalActSource, amended: List<Pair<LegalActSource, LocalDate?>>)
}
