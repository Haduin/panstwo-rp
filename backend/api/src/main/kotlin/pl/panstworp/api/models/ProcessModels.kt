@file:OptIn(ExperimentalSerializationApi::class)

package pl.panstworp.api.models

import java.time.LocalDate
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.EncodeDefault.Mode.NEVER
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import pl.panstworp.domain.LegalAct
import pl.panstworp.domain.Osr
import pl.panstworp.domain.Proposer
import pl.panstworp.domain.Stage
import pl.panstworp.domain.Voting
import pl.panstworp.domain.finalVoting
import pl.panstworp.domain.lawLabel
import pl.panstworp.persistence.repositories.StoredProcess
import pl.panstworp.persistence.repositories.StoredProcessDetail

@Serializable
enum class ProposerDto {
    @SerialName("government") GOVERNMENT,
    @SerialName("deputies") DEPUTIES,
    @SerialName("senate") SENATE,
    @SerialName("president") PRESIDENT,
    @SerialName("citizens") CITIZENS,
    @SerialName("committee") COMMITTEE,
    @SerialName("other") OTHER,
}

/** Projekt ustawy (przed podpisem Prezydenta, także po wecie) albo ustawa (po podpisie). */
@Serializable
enum class ProcessKindDto { @SerialName("project") PROJECT, @SerialName("law") LAW }

@Serializable
enum class ProjectStatusDto {
    @SerialName("in_sejm") IN_SEJM,
    @SerialName("in_senate") IN_SENATE,
    @SerialName("awaiting_president") AWAITING_PRESIDENT,
    @SerialName("with_president") WITH_PRESIDENT,
    @SerialName("vetoed") VETOED,
    @SerialName("referred_to_tribunal") REFERRED_TO_TRIBUNAL,
    @SerialName("rejected") REJECTED,
}

/** Etykieta ustawy z dat wejścia w życie względem dnia zapytania. */
@Serializable
enum class LawLabelDto { @SerialName("in_force") IN_FORCE, @SerialName("awaiting_entry_into_force") AWAITING_ENTRY_INTO_FORCE }

/**
 * Rekord listy: proces legislacyjny z najważniejszymi datami (ISO 8601); `status` tylko dla projektu ustawy,
 * `lawLabel` tylko dla ustawy ogłoszonej (z ELI).
 */
@Serializable
data class ProcessSummary(
    val term: Int,
    val number: String,
    val title: String,
    val proposer: ProposerDto,
    val kind: ProcessKindDto,
    @EncodeDefault(NEVER) val status: ProjectStatusDto? = null,
    @EncodeDefault(NEVER) val lawLabel: LawLabelDto? = null,
    val receivedOn: String?,
    val passedOn: String?,
    val signedOn: String?,
    val fetchedAt: String,
)

/** Wynik głosowania: za, przeciw, wstrzymujący się. */
@Serializable
data class VotingDto(val yes: Int, val no: Int, val abstain: Int)

/** Etap procesu z datą (ISO 8601, brak dla etapu końcowego), typem z API Sejmu i etapami podrzędnymi. */
@Serializable
data class StageDto(
    val date: String?,
    val type: String?,
    val name: String,
    val decision: String?,
    val printNumber: String?,
    @EncodeDefault(NEVER) val voting: VotingDto? = null,
    val children: List<StageDto>,
    /** Klucz głosowania z głosami imiennymi: `GET /api/votings/{term}/{sitting}/{number}`. */
    @EncodeDefault(NEVER) val votingKey: VotingKeyDto? = null,
    /** Poseł sprawozdawca komisji (etap `CommitteeReport`). */
    @EncodeDefault(NEVER) val rapporteur: RapporteurDto? = null,
)

/** Posiedzenie Sejmu i numer głosowania na nim. */
@Serializable
data class VotingKeyDto(val sitting: Int, val number: Int)

/** Poseł sprawozdawca; `mpId` to ID posła z API Sejmu w kadencji procesu. */
@Serializable
data class RapporteurDto(val mpId: Int, val name: String)

/**
 * Podpisany pod projektem poselskim, z pisma przewodniego w PDF druku. `mpId`: ID posła kadencji, null, gdy nazwiska
 * nie dopasowano; `representative`: upoważniony do reprezentowania wnioskodawców.
 */
@Serializable
data class SponsorDto(val name: String, @EncodeDefault(NEVER) val mpId: Int? = null, val representative: Boolean)

/**
 * Urząd upoważniony do przedstawiania stanowiska Rządu (z pisma przewodniego druku) i osoba, która go sprawowała w dniu wpłynięcia projektu.
 * `person` brak: urząd spoza Rady Ministrów albo kilka osób na tym urzędzie bez nazwiska w piśmie; `appointedBy`: ELI postanowienia Prezydenta o powołaniu (M.P.).
 */
@Serializable
data class GovernmentRepresentativeDto(
    val office: String,
    @EncodeDefault(NEVER) val person: String? = null,
    @EncodeDefault(NEVER) val appointedBy: String? = null,
)

/**
 * Akt prawny z ELI: adres ELI, tytuł, publikacja (np. „Dz.U. 2026 poz. 1540”), status w ELI, daty ogłoszenia i wejścia
 * w życie (ISO 8601), zasięg (liczba aktów wykonawczych i orzeczeń TK) oraz link do ISAP.
 */
@Serializable
data class LegalActDto(
    val eli: String,
    val title: String,
    val publishedIn: String?,
    val status: String?,
    val promulgatedOn: String?,
    val entryIntoForce: String?,
    val executiveActs: Int,
    val tribunalRulings: Int,
    val isapUrl: String?,
)

/** Akt zmieniany przez ustawę z dniem wejścia zmiany w życie (ISO 8601), potwierdzony w ELI. */
@Serializable
data class AmendedActDto(val act: LegalActDto, val entryIntoForce: String?)

/**
 * Dostępność OSR: `available` (jest tabela), `not_government` (projekt nierządowy, OSR z tabelą dołącza tylko rząd),
 * `no_osr` (PDF druku bez pkt 6 OSR albo niepobrany), `no_table` (pkt 6 bez tabeli skutków).
 */
@Serializable
enum class OsrStatusDto {
    @SerialName("available") AVAILABLE,
    @SerialName("not_government") NOT_GOVERNMENT,
    @SerialName("no_osr") NO_OSR,
    @SerialName("no_table") NO_TABLE,
}

@Serializable
enum class OsrSectionDto { @SerialName("income") INCOME, @SerialName("expenditure") EXPENDITURE, @SerialName("balance") BALANCE }

/** Wiersz tabeli OSR w mln zł: kwoty dla kolejnych lat i suma „Łącznie”; `label` jak w druku (np. „Dochody ogółem”, „JST”). */
@Serializable
data class OsrRowDto(val section: OsrSectionDto, val label: String, val amounts: List<Double>, val total: Double)

/**
 * OSR z projektu rządowego, pkt 6 „Wpływ na sektor finansów publicznych”: prognoza rządu z projektu, nie wykonanie.
 * `years`: lata kalendarzowe kolumn (puste, gdy druk podaje tylko lata 0–10); `rawText`: tekst całego pkt 6.
 */
@Serializable
data class OsrDto(val status: OsrStatusDto, val years: List<Int>, val rows: List<OsrRowDto>, val rawText: String?)

/**
 * Szczegóły procesu: dane z listy, drzewo etapów, wynik głosowania nad całością (III czytanie) i OSR.
 * Dla ustawy ogłoszonej: dane ogłoszenia z ELI (`publication`), etykieta (`lawLabel`) i akty zmieniane.
 * Dla projektu bez adresu ELI: akty przywołane w tekście projektu (`citedActs`), niepotwierdzone w ELI,
 * zawsze rozłączne z aktami zmienianymi. OSR z pkt 6 druku projektu rządowego (`osr`).
 * Dla projektu poselskiego: podpisani wnioskodawcy z PDF druku (`sponsors`, puste dla innych i dla skanów bez tekstu).
 * Dla projektu rządowego: przedstawiciele Rządu (`representatives`), puste dla innych projektów.
 */
@Serializable
data class ProcessDetail(
    val process: ProcessSummary,
    @EncodeDefault(NEVER) val finalVoting: VotingDto? = null,
    val stages: List<StageDto>,
    @EncodeDefault(NEVER) val publication: LegalActDto? = null,
    @EncodeDefault(NEVER) val lawLabel: LawLabelDto? = null,
    val amendedActs: List<AmendedActDto>,
    val citedActs: List<LegalActDto>,
    val osr: OsrDto,
    val sponsors: List<SponsorDto>,
    val representatives: List<GovernmentRepresentativeDto>,
)

@Serializable
data class ProcessPage(val items: List<ProcessSummary>, val total: Long, val page: Int, val pageSize: Int)

fun StoredProcess.toDto(today: LocalDate) = ProcessSummary(
    term = process.term,
    number = process.number,
    title = process.title,
    proposer = ProposerDto.valueOf(process.proposer.name),
    kind = if (process.status == null) ProcessKindDto.LAW else ProcessKindDto.PROJECT,
    status = process.status?.let { ProjectStatusDto.valueOf(it.name) },
    lawLabel = lawLabel(entryDates, today)?.let { LawLabelDto.valueOf(it.name) },
    receivedOn = process.keyDates.received?.toString(),
    passedOn = process.keyDates.passed?.toString(),
    signedOn = process.keyDates.signed?.toString(),
    fetchedAt = fetchedAt.toString(),
)

fun Voting.toDto() = VotingDto(yes, no, abstain)

fun Stage.toDto(): StageDto = StageDto(
    date?.toString(), type, name, decision, printNumber, voting?.toDto(), children.map { it.toDto() },
    votingKey?.let { VotingKeyDto(it.sitting, it.number) }, rapporteur?.let { RapporteurDto(it.mpId, it.name) },
)

fun StoredProcessDetail.toDto(today: LocalDate): ProcessDetail {
    val process = stored.toDto(today)
    return ProcessDetail(
        process = process,
        finalVoting = finalVoting(stages)?.toDto(),
        stages = stages.map { it.toDto() },
        publication = publication?.toDto(),
        lawLabel = process.lawLabel,
        amendedActs = amendments.map { AmendedActDto(it.act.toDto(), it.entryIntoForce?.toString()) },
        citedActs = citedActs.map { it.toDto() },
        osr = osrDto(),
        sponsors = sponsors.map { SponsorDto(it.name, it.mpId, it.representative) },
        representatives = representatives.map { GovernmentRepresentativeDto(it.office, it.person, it.appointedBy) },
    )
}

fun LegalAct.toDto() = LegalActDto(
    eli, title, publishedIn, status, promulgatedOn?.toString(), entryIntoForce?.toString(), executiveActs, tribunalRulings,
    isapId?.let { "https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id=$it" },
)

private fun StoredProcessDetail.osrDto(): OsrDto {
    val osr = osr
    val status = when {
        stored.process.proposer != Proposer.GOVERNMENT -> OsrStatusDto.NOT_GOVERNMENT
        osr == null -> OsrStatusDto.NO_OSR
        osr.rows.isEmpty() -> OsrStatusDto.NO_TABLE
        else -> OsrStatusDto.AVAILABLE
    }
    return osr.toDto(status)
}

private fun Osr?.toDto(status: OsrStatusDto) = OsrDto(
    status = status,
    years = this?.years.orEmpty(),
    rows = this?.rows.orEmpty().map { OsrRowDto(OsrSectionDto.valueOf(it.section.name), it.label, it.amounts.map { a -> a.toDouble() }, it.total.toDouble()) },
    rawText = this?.rawText,
)
