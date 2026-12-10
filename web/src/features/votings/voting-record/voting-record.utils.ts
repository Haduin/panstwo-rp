import type { TableColumn } from '@astryxdesign/core/Table';
import type { VotingDetail } from '../../../api/generated';
import type { TableRow } from '../../../shared/table/table.props';
import { count } from '../../../shared/count';
import { VOTE_LABEL, votingApiUrl } from '../../../shared/voting/voting.utils';
import { formatDateTime, MAJORITY_LABEL } from '../votings.utils';

export const OFF_CLUB_COLUMNS: TableColumn<TableRow>[] = [
  { key: 'name', header: 'Poseł' },
  { key: 'club', header: 'Klub' },
  { key: 'vote', header: 'Głos' },
  { key: 'clubVote', header: 'Głos większości klubu' },
];

export const offClubRows = (voting: VotingDetail): TableRow[] =>
  voting.offClub.map((v) => ({
    id: String(v.mpId),
    name: v.name,
    club: v.club,
    vote: VOTE_LABEL[v.vote],
    clubVote: VOTE_LABEL[v.clubVote],
  }));

export const OPTION_COLUMNS: TableColumn<TableRow>[] = [
  { key: 'option', header: 'Opcja' },
  { key: 'votes', header: 'Głosy', align: 'end', width: { type: 'pixel', value: 96 } },
];

export const optionRows = (voting: VotingDetail): TableRow[] =>
  voting.options.map((o) => ({ id: String(o.index), option: o.option, votes: String(o.votes) }));

export const meta = (v: VotingDetail) =>
  `Posiedzenie ${v.sitting} · dzień ${v.sittingDay} · głosowanie nr ${v.number} · ${formatDateTime(v.votedAt)}`;

/**
 * „zwykła większość głosów (więcej za niż przeciw): potrzeba co najmniej 60 głosów za”.
 * `majorityVotes` z API Sejmu to najmniejsza liczba głosów za; przy zwykłej większości to „przeciw + 1”,
 * więc bez dopisku 60 przy 437 głosujących wygląda na błąd.
 */
export function majorityText(v: VotingDetail) {
  if (!v.majority) return null;
  const label = v.majority === 'simple' ? `${MAJORITY_LABEL.simple} (więcej za niż przeciw)` : MAJORITY_LABEL[v.majority];
  if (!v.majorityVotes) return label;
  const forms =
    v.kind === 'on_list'
      ? { one: 'głos', few: 'głosy', many: 'głosów' }
      : { one: 'głos za', few: 'głosy za', many: 'głosów za' };
  return `${label}: potrzeba co najmniej ${count(v.majorityVotes, forms)}`;
}

export const votingPdfUrl = (v: VotingDetail) => `${votingApiUrl(v.sitting, v.number)}/pdf`;
