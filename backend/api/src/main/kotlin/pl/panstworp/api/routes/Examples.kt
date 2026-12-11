package pl.panstworp.api.routes

import pl.panstworp.api.models.*

// Przykłady odpowiedzi w kontrakcie OpenAPI (prawdziwe dane: druk 3136, akcyza na alkohol).

internal val EXAMPLE_PROCESS = ProcessSummary(
    term = 10,
    number = "3136",
    title = "Rządowy projekt ustawy o zmianie ustawy o podatku akcyzowym oraz ustawy o świadczeniach opieki zdrowotnej finansowanych ze środków publicznych",
    proposer = ProposerDto.GOVERNMENT,
    kind = ProcessKindDto.LAW,
    status = null,
    lawLabel = LawLabelDto.AWAITING_ENTRY_INTO_FORCE,
    receivedOn = "2026-09-24",
    passedOn = "2026-10-22",
    signedOn = "2026-11-18",
    fetchedAt = "2026-12-05T03:12:00Z",
)

internal val EXAMPLE_DETAIL = ProcessDetail(
    process = EXAMPLE_PROCESS,
    finalVoting = VotingDto(377, 59, 1),
    stages = listOf(
        StageDto("2026-09-24", "Start", "Projekt wpłynął do Sejmu", null, "3136", null, emptyList()),
        StageDto("2026-10-21", "CommitteeWork", "Praca w komisjach po I czytaniu", null, null, null,
            listOf(StageDto("2026-10-21", "CommitteeReport", "Sprawozdanie komisji", null, "3250", null, emptyList(), rapporteur = RapporteurDto(233, "Dorota Marek")))),
        StageDto("2026-10-22", "SejmReading", "III czytanie na posiedzeniu Sejmu", "uchwalono", null, null,
            listOf(StageDto("2026-10-22", "Voting", "Głosowanie", null, null, VotingDto(377, 59, 1), emptyList(), VotingKeyDto(67, 63)))),
        StageDto("2026-11-18", "PresidentSignature", "Prezydent podpisał ustawę", null, null, null, emptyList()),
        StageDto(null, "End", "Uchwalono", null, null, null, emptyList()),
    ),
    publication = LegalActDto(
        "DU/2026/1540",
        "Ustawa z dnia 22 października 2026 r. o zmianie ustawy o podatku akcyzowym oraz ustawy o świadczeniach opieki zdrowotnej finansowanych ze środków publicznych",
        "Dz.U. 2026 poz. 1540", "obowiązujący", "2026-11-23", "2027-01-01", 0, 0,
        "https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id=WDU20260001540",
    ),
    lawLabel = LawLabelDto.AWAITING_ENTRY_INTO_FORCE,
    amendedActs = listOf(
        AmendedActDto(
            LegalActDto(
                "DU/2009/11", "Ustawa z dnia 6 grudnia 2008 r. o podatku akcyzowym", "Dz.U. 2009 nr 3 poz. 11",
                "akt posiada tekst jednolity", "2009-01-12", "2009-03-01", 374, 1,
                "https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id=WDU20090030011",
            ),
            "2027-01-01",
        ),
    ),
    citedActs = emptyList(),
    osr = OsrDto(
        status = OsrStatusDto.AVAILABLE,
        years = (2027..2036).toList(),
        rows = listOf(
            OsrRowDto(OsrSectionDto.INCOME, "Dochody ogółem", List(10) { 1800.0 }, 18000.0),
            OsrRowDto(OsrSectionDto.INCOME, "budżet państwa", List(10) { 400.0 }, 4000.0),
            OsrRowDto(OsrSectionDto.BALANCE, "Saldo ogółem", List(10) { 1800.0 }, 18000.0),
        ),
        rawText = "6. Wpływ na sektor finansów publicznych\n…\nŹródła finansowania  Środki w szacunkowej wysokości 1,4 mld zł…",
    ),
    sponsors = emptyList(),
    representatives = listOf(GovernmentRepresentativeDto("Minister Finansów i Gospodarki", "Andrzej Domański", "MP/2025/690")),
)

internal val EXAMPLE_VOTING = VotingDetail(
    term = 10,
    sitting = 67,
    number = 63,
    sittingDay = 3,
    votedAt = "2026-10-22T15:55:12Z",
    kind = VotingKindDto.ELECTRONIC,
    title = "Pkt. 21 Sprawozdanie Komisji o rządowym projekcie ustawy o zmianie ustawy o podatku akcyzowym oraz ustawy o świadczeniach opieki zdrowotnej finansowanych ze środków publicznych (druki nr 3136, 3250 i 3250-A)",
    topic = "głosowanie nad całością projektu.",
    result = VotingDto(377, 59, 1),
    notParticipating = 23,
    totalVoted = 437,
    majority = VotingMajorityDto.SIMPLE_MAJORITY,
    majorityVotes = 60,
    options = emptyList(),
    legislative = true,
    processes = listOf(VotingProcessDto("3136", EXAMPLE_PROCESS.title)),
    clubs = listOf(ClubResultDto("KO", 148, 1, 0, 7, 0)),
    offClub = listOf(OffClubVoteDto(70, "Robert Dowhan", "KO", VoteDto.NO, VoteDto.YES)),
    votes = listOf(MpVoteDto(1, "Andrzej Adamczyk", "PiS", VoteDto.YES), MpVoteDto(233, "Dorota Marek", "KO", VoteDto.YES)),
)

internal val EXAMPLE_VOTING_SUMMARY = VotingSummaryDto(
    term = 10, sitting = 67, number = 63, sittingDay = 3, votedAt = EXAMPLE_VOTING.votedAt, kind = VotingKindDto.ELECTRONIC,
    title = EXAMPLE_VOTING.title, topic = EXAMPLE_VOTING.topic, result = EXAMPLE_VOTING.result, notParticipating = 23, legislative = true,
)

internal val EXAMPLE_RUN = ImportRun(
    id = 1,
    source = "sejm",
    mode = "manual",
    startedAt = "2026-12-05T03:00:00Z",
    finishedAt = "2026-12-05T03:12:00Z",
    recordCount = 412,
    errors = listOf(ImportError("druk 223", "HTTP 500 dla https://api.sejm.gov.pl/sejm/term10/processes/223")),
)
