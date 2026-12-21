import type { MpVoteDto, VoteDto, VotingDetail } from '../../../api/generated';
import { NO_CLUB, VOTE_LABEL } from '../../../shared/voting/voting.utils';
import type { VotingSearch } from '../voting-screen/voting-screen.utils';

/** wartość „bez filtra” w polach wyboru */
export const ALL = '*';

export const clubOptions = (voting: VotingDetail) => [
  { value: ALL, label: 'wszystkie kluby' },
  ...voting.clubs.map((c) => ({ value: c.club ?? NO_CLUB, label: c.club ?? NO_CLUB })),
];

/** Tylko głosy, które wystąpiły w tym głosowaniu, w kolejności z `VOTE_LABEL`. */
export function voteOptions(voting: VotingDetail) {
  const present = new Set(voting.votes.map((v) => v.vote));
  return [
    { value: ALL, label: 'wszystkie głosy' },
    ...(Object.keys(VOTE_LABEL) as VoteDto[]).filter((v) => present.has(v)).map((v) => ({ value: v, label: VOTE_LABEL[v] })),
  ];
}

const normalize = (s: string) => s.toLocaleLowerCase('pl');

export const filterVotes = (votes: MpVoteDto[], { club, vote, name }: VotingSearch) =>
  votes.filter(
    (v) =>
      (!club || (v.club ?? NO_CLUB) === club) &&
      (!vote || v.vote === vote) &&
      (!name || normalize(v.name).includes(normalize(name))),
  );
