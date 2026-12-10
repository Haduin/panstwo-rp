import type { TableColumn } from '@astryxdesign/core/Table';
import type { VoteDto, VotingDetail } from '../../../api/generated';
import type { TableRow } from '../../../shared/table/table.props';
import { TERM } from '../laws.utils';

export const VOTE_LABEL: Record<VoteDto, string> = {
  yes: 'za',
  no: 'przeciw',
  abstain: 'wstrzymał się',
  absent: 'nieobecny',
  on_list: 'głos na liście',
  other: 'inny',
};

const NO_CLUB = 'bez klubu';

export const CLUB_COLUMNS: TableColumn<TableRow>[] = [
  { key: 'club', header: 'Klub' },
  { key: 'yes', header: 'Za', align: 'end' },
  { key: 'no', header: 'Przeciw', align: 'end' },
  { key: 'abstain', header: 'Wstrzymało się', align: 'end' },
  { key: 'absent', header: 'Nieobecni', align: 'end' },
];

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
  }));

export const voteRows = (voting: VotingDetail): TableRow[] =>
  voting.votes.map((v) => ({ id: String(v.mpId), name: v.name, club: v.club ?? NO_CLUB, vote: VOTE_LABEL[v.vote] }));

export const votingApiUrl = (sitting: number, number: number) =>
  `https://api.sejm.gov.pl/sejm/term${TERM}/votings/${sitting}/${number}`;
