@file:OptIn(ExperimentalSerializationApi::class)

package pl.panstworp.api

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.EncodeDefault.Mode.NEVER
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import pl.panstworp.persistence.ImportRunRecord
import pl.panstworp.domain.LegalAct
import pl.panstworp.domain.Osr
import pl.panstworp.domain.Proposer
import pl.panstworp.domain.Stage
import pl.panstworp.domain.lawLabel
import pl.panstworp.domain.Voting
import pl.panstworp.domain.byClub
import pl.panstworp.domain.offClubVotes
import pl.panstworp.domain.VotingRecord
import pl.panstworp.domain.Vote
import pl.panstworp.persistence.VotingSummary
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import pl.panstworp.domain.finalVoting
import pl.panstworp.persistence.StoredVoting
import pl.panstworp.persistence.MonthlyTotal
import pl.panstworp.persistence.PlanAndExecution
import pl.panstworp.persistence.StoredBudgetLine
import pl.panstworp.persistence.StoredProcess
import pl.panstworp.persistence.StoredProcessDetail
import java.time.LocalDate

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
 * Urząd osoby w Radzie Ministrów z postanowień Prezydenta. `startedOn` brak: powołanie sprzed zakresu danych (od 2023 r.);
 * `endedOn` brak: urząd sprawowany dziś, inaczej dzień odwołania (tego dnia urząd sprawuje już następca). `source`: ELI postanowienia (M.P.).
 */
@Serializable
data class MinisterRoleDto(
    val office: String,
    val person: String,
    @EncodeDefault(NEVER) val startedOn: String? = null,
    @EncodeDefault(NEVER) val endedOn: String? = null,
    val source: String,
)

/** Rodzaj głosowania: elektroniczne, tradycyjne (kartkami) albo na listę (wybór spośród kandydatów, np. Marszałka). */
@Serializable
enum class VotingKindDto { @SerialName("electronic") ELECTRONIC, @SerialName("traditional") TRADITIONAL, @SerialName("on_list") ON_LIST, @SerialName("other") OTHER }

/** Głos posła; `on_list`: głos oddany w głosowaniu na listę (wybory kandydatów są poza tym kontraktem). */
@Serializable
enum class VoteDto {
    @SerialName("yes") YES, @SerialName("no") NO, @SerialName("abstain") ABSTAIN, @SerialName("absent") ABSENT,
    @SerialName("on_list") ON_LIST, @SerialName("other") OTHER,
}

/** Głosy klubu w chwili głosowania; `club` null: poseł bez oznaczenia klubu. `onList`: głosy oddane w głosowaniu na listę. */
@Serializable
data class ClubResultDto(
    @EncodeDefault(NEVER) val club: String? = null,
    val yes: Int,
    val no: Int,
    val abstain: Int,
    val absent: Int,
    val onList: Int,
)

/** Głos imienny: poseł (ID i imię z nazwiskiem z API Sejmu), klub w chwili głosowania i głos. */
@Serializable
data class MpVoteDto(val mpId: Int, val name: String, @EncodeDefault(NEVER) val club: String? = null, val vote: VoteDto)

/**
 * Wymagana większość z API Sejmu: zwykła, bezwzględna, większość ustawowej liczby posłów, bezwzględna większość
 * ustawowej liczby posłów, 3/5 głosów; `other`: rodzaj spoza tej listy.
 */
@Serializable
enum class VotingMajorityDto {
    @SerialName("simple") SIMPLE_MAJORITY, @SerialName("absolute") ABSOLUTE_MAJORITY, @SerialName("statutory") STATUTORY_MAJORITY,
    @SerialName("absolute_statutory") ABSOLUTE_STATUTORY_MAJORITY, @SerialName("three_fifths") MAJORITY_THREE_FIFTHS, @SerialName("other") OTHER,
}

/** Opcja głosowania na listę (np. kandydat na Marszałka) z liczbą głosów za nią. */
@Serializable
data class VotingOptionDto(val index: Int, val option: String, val votes: Int)

/** Głos posła inny niż głos większości obecnych członków jego klubu (`clubVote`) w tym głosowaniu. */
@Serializable
data class OffClubVoteDto(val mpId: Int, val name: String, val club: String, val vote: VoteDto, val clubVote: VoteDto)

/** Proces legislacyjny, do którego etapu prowadzi głosowanie. */
@Serializable
data class VotingProcessDto(val number: String, val title: String)

/**
 * Głosowanie Sejmu z głosami imiennymi. `legislative`: głosowanie należy do procesu legislacyjnego (jest w etapach
 * któregoś z `processes`); pozostałe to m.in. uchwały, wybory i wnioski formalne. `votedAt` w ISO 8601 (UTC).
 */
@Serializable
data class VotingDetail(
    val term: Int,
    val sitting: Int,
    val number: Int,
    val sittingDay: Int,
    val votedAt: String,
    val kind: VotingKindDto,
    val title: String,
    @EncodeDefault(NEVER) val topic: String? = null,
    @EncodeDefault(NEVER) val description: String? = null,
    val result: VotingDto,
    val notParticipating: Int,
    val totalVoted: Int,
    @EncodeDefault(NEVER) val majority: VotingMajorityDto? = null,
    /** próg z API Sejmu (`majorityVotes`): liczba głosów wymagana przy tej większości */
    @EncodeDefault(NEVER) val majorityVotes: Int? = null,
    /** wyniki opcji głosowania na listę; puste dla zwykłego głosowania */
    val options: List<VotingOptionDto>,
    val legislative: Boolean,
    val processes: List<VotingProcessDto>,
    val clubs: List<ClubResultDto>,
    /** głosy inne niż większość klubu, alfabetycznie; reguła w `VotingRecord.offClubVotes` */
    val offClub: List<OffClubVoteDto>,
    val votes: List<MpVoteDto>,
)

/** Głosowanie na liście głosowań kadencji, bez głosów imiennych. */
@Serializable
data class VotingSummaryDto(
    val term: Int,
    val sitting: Int,
    val number: Int,
    val sittingDay: Int,
    val votedAt: String,
    val kind: VotingKindDto,
    val title: String,
    @EncodeDefault(NEVER) val topic: String? = null,
    @EncodeDefault(NEVER) val description: String? = null,
    val result: VotingDto,
    val notParticipating: Int,
    val legislative: Boolean,
)

/** Strona listy głosowań; `sittings`: numery wszystkich posiedzeń kadencji z głosowaniami, od najnowszego (do filtra). */
@Serializable
data class VotingPage(val items: List<VotingSummaryDto>, val total: Long, val page: Int, val pageSize: Int, val sittings: List<Int>)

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

@Serializable
data class ImportError(val key: String, val message: String)

/** Źródło wyzwalacza importu; `mps`: posłowie, kluby, komisje i głosowania; `government`: skład Rady Ministrów; `all` to wszystkie po kolei w jednym przebiegu. */
@Serializable
enum class ImportSourceDto {
    @SerialName("sejm") SEJM, @SerialName("mps") MPS, @SerialName("eli") ELI, @SerialName("government") GOVERNMENT, @SerialName("budget") BUDGET, @SerialName("all") ALL,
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

/** Źródło danych (`sejm`, `eli`, `trezor`) i czas ostatniej udanej odpowiedzi z niego (ISO 8601). */
@Serializable
data class SourceFetch(val source: String, val lastFetchedAt: String)

@Serializable
data class Problem(val message: String)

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

fun StoredVoting.toDto(): VotingDetail = VotingDetail(
    term = record.term,
    sitting = record.sitting,
    number = record.number,
    sittingDay = record.sittingDay,
    votedAt = record.votedAt.toString(),
    kind = record.kindDto(),
    title = record.title,
    topic = record.topic,
    description = record.description,
    result = record.result.toDto(),
    notParticipating = record.notParticipating,
    totalVoted = record.totalVoted,
    majority = record.majorityType?.let { m -> VotingMajorityDto.entries.find { it.name == m } ?: VotingMajorityDto.OTHER },
    majorityVotes = record.majorityVotes,
    options = record.options?.let { options ->
        (Json.parseToJsonElement(options) as? JsonArray).orEmpty().map {
            val o = it.jsonObject
            VotingOptionDto(o.getValue("optionIndex").jsonPrimitive.int, o.getValue("option").jsonPrimitive.content, o.getValue("votes").jsonPrimitive.int)
        }
    }.orEmpty(),
    legislative = processes.isNotEmpty(),
    processes = processes.map { VotingProcessDto(it.number, it.title) },
    clubs = record.byClub().map { ClubResultDto(it.club, it.yes, it.no, it.abstain, it.absent, it.other) },
    offClub = record.offClubVotes().map {
        OffClubVoteDto(it.vote.mpId, name(it.vote.mpId), it.vote.club!!, voteDto(it.vote.vote), voteDto(it.clubVote))
    }.sortedBy { it.name },
    votes = record.votes.map { v -> MpVoteDto(v.mpId, name(v.mpId), v.club, voteDto(v.vote)) }.sortedBy { it.name },
)

private fun StoredVoting.name(mpId: Int) = names[mpId] ?: "poseł nr $mpId"

private fun voteDto(vote: String) = if (vote == "VOTE_VALID") VoteDto.ON_LIST else VoteDto.entries.find { it.name == vote } ?: VoteDto.OTHER

private fun VotingRecord.kindDto() = VotingKindDto.entries.find { it.name == kind } ?: VotingKindDto.OTHER

fun VotingSummary.toDto() = VotingSummaryDto(
    term = record.term,
    sitting = record.sitting,
    number = record.number,
    sittingDay = record.sittingDay,
    votedAt = record.votedAt.toString(),
    kind = record.kindDto(),
    title = record.title,
    topic = record.topic,
    description = record.description,
    result = record.result.toDto(),
    notParticipating = record.notParticipating,
    legislative = legislative,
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

/** Kwoty w zł narastająco od początku roku; `planAfterChanges` to plan po zmianach, nie plan z ustawy budżetowej. */
@Serializable
data class BudgetAmounts(val planAfterChanges: Double, val executed: Double)

/** Dochody, wydatki i deficyt (dochody − wydatki, ujemny przy deficycie) narastająco do końca miesiąca. */
@Serializable
data class BudgetMonth(val month: Int, val revenue: BudgetAmounts, val expenditure: BudgetAmounts, val deficit: BudgetAmounts)

/** Wiersz zestawienia: źródło dochodów (vat, excise, cit, pit, other), dział klasyfikacji budżetowej albo odbiorca transferu. */
@Serializable
data class BudgetLine(val code: String, val name: String, val amounts: BudgetAmounts)

/**
 * Transfery z budżetu państwa do funduszy, NFZ i JST za miesiące 1–`month` (Rb-28, kasowo, narastająco).
 * `code`: fus, fer, fep, commissioned_benefits, nfz, jst_subsidy, jst_grants.
 */
@Serializable
data class BudgetTransfers(val year: Int, val month: Int, val transfers: List<BudgetLine>)

/** Budżet państwa z Trezora: podsumowanie za najnowszy miesiąc, przebieg miesięczny i zestawienia za najnowszy miesiąc. */
@Serializable
data class StateBudget(
    val year: Int,
    val latestMonth: Int,
    val summary: BudgetMonth,
    val months: List<BudgetMonth>,
    val revenueBySource: List<BudgetLine>,
    val expenditureByDivision: List<BudgetLine>,
)

/**
 * Rok w zestawieniu wieloletnim: stan na koniec miesiąca `month` (12 = wykonanie roczne, mniej = rok w toku).
 * `revenueBySource` i `expenditureByDivision` jak w [StateBudget], za ten sam miesiąc.
 */
@Serializable
data class BudgetYear(
    val year: Int,
    val month: Int,
    val totals: BudgetMonth,
    val revenueBySource: List<BudgetLine>,
    val expenditureByDivision: List<BudgetLine>,
)

/** Budżet państwa rok po roku, od najstarszego zaimportowanego roku. */
@Serializable
data class BudgetHistory(val years: List<BudgetYear>)

private val REVENUE_SOURCE_NAMES = mapOf(
    "vat" to "Podatek od towarów i usług (VAT)",
    "excise" to "Podatek akcyzowy",
    "cit" to "Podatek dochodowy od osób prawnych (CIT)",
    "pit" to "Podatek dochodowy od osób fizycznych (PIT)",
    "other" to "Pozostałe dochody",
)

fun PlanAndExecution.toDto() = BudgetAmounts(plan.toDouble(), executed.toDouble())

fun MonthlyTotal.toDto() = BudgetMonth(month, revenue.toDto(), expenditure.toDto(), deficit.toDto())

fun StoredBudgetLine.toRevenueDto() = BudgetLine(code, REVENUE_SOURCE_NAMES[code] ?: code, amounts.toDto())

fun StoredBudgetLine.toDivisionDto() = BudgetLine(code, name ?: "Dział $code", amounts.toDto())

private val TRANSFER_RECIPIENT_NAMES = mapOf(
    "fus" to "Fundusz Ubezpieczeń Społecznych (ZUS)",
    "fer" to "Fundusz Emerytalno-Rentowy (KRUS)",
    "fep" to "Fundusz Emerytur Pomostowych",
    "commissioned_benefits" to "Świadczenia zlecone ZUS i KRUS",
    "nfz" to "Narodowy Fundusz Zdrowia",
    "jst_subsidy" to "Subwencja ogólna dla samorządów",
    "jst_grants" to "Dotacje celowe dla samorządów",
)

fun StoredBudgetLine.toTransferDto() = BudgetLine(code, TRANSFER_RECIPIENT_NAMES[code] ?: code, amounts.toDto())

fun ImportRunRecord.toDto() = ImportRun(
    id = id,
    source = source,
    mode = mode,
    startedAt = startedAt.toString(),
    finishedAt = finishedAt?.toString(),
    recordCount = recordCount,
    errors = errors.map { ImportError(it.key, it.message) },
)
