import type { TableColumn } from '@astryxdesign/core/Table';
import type { VoteDto, VotingDetail } from '../../api/generated';
import type { TableRow } from '../table/table.props';
import { TERM } from '../poc-term';

export const VOTE_LABEL: Record<VoteDto, string> = {
  yes: 'za',
  no: 'przeciw',
  abstain: 'wstrzymał się',
  absent: 'nieobecny',
  on_list: 'głos na liście',
  other: 'inny',
};

export const NO_CLUB = 'bez klubu';

const COUNT = { type: 'pixel', value: 96 } as const;

export const CLUB_COLUMNS: TableColumn<TableRow>[] = [
  // skróty klubów z API (np. „Konfederacja_KP”) nie łamią się; węższa kolumna ucinała je na telefonie
  { key: 'club', header: 'Klub', width: { type: 'pixel', value: 150 } },
  { key: 'yes', header: 'Za', align: 'end', width: COUNT },
  { key: 'no', header: 'Przeciw', align: 'end', width: COUNT },
  { key: 'abstain', header: 'Wstrzymało się', align: 'end', width: COUNT },
  { key: 'absent', header: 'Nieobecni', align: 'end', width: COUNT },
];

/** Kolumny klubów dla głosowania na liście: liczy się tylko, kto oddał głos. */
export const ON_LIST_CLUB_COLUMNS: TableColumn<TableRow>[] = [
  { key: 'club', header: 'Klub', width: { type: 'pixel', value: 150 } },
  { key: 'onList', header: 'Głosowało', align: 'end', width: COUNT },
  { key: 'absent', header: 'Nieobecni', align: 'end', width: COUNT },
];

/** głosów imiennych na stronę tabeli (Sejm ma 460 posłów) */
export const VOTES_PAGE_SIZE = 25;

export const VOTE_COLUMNS: TableColumn<TableRow>[] = [
  { key: 'name', header: 'Poseł' },
  { key: 'club', header: 'Klub' },
  { key: 'vote', header: 'Głos' },
];

/** Kluby od najliczniejszego, jak w odpowiedzi API; klub z dnia głosowania. */
export const clubRows = (voting: VotingDetail): TableRow[] =>
  voting.clubs.map((c) => ({
    id: c.club ?? NO_CLUB,
    club: c.club ?? NO_CLUB,
    yes: String(c.yes),
    no: String(c.no),
    abstain: String(c.abstain),
    absent: String(c.absent),
    onList: String(c.onList),
  }));

export const voteRows = (voting: VotingDetail): TableRow[] =>
  voting.votes.map((v) => ({ id: String(v.mpId), name: v.name, club: v.club ?? NO_CLUB, vote: VOTE_LABEL[v.vote] }));

export const votingApiUrl = (sitting: number, number: number) =>
  `https://api.sejm.gov.pl/sejm/term${TERM}/votings/${sitting}/${number}`;

/** Strona głosowania w serwisie. */
export const votingPath = (sitting: number, number: number) => `/glosowania/${sitting}/${number}`;
