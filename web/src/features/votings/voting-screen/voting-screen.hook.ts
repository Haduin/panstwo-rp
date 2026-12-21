import { useNavigate, useParams, useSearch } from '@tanstack/react-router';
import { useVoting } from '../../../shared/voting/voting.hook';
import { parseVotingSearch, votingKey, type VotingSearch } from './voting-screen.utils';

const FROM = '/glosowania/$sitting/$number';

export function useVotingScreen() {
  const params = useParams({ from: FROM });
  const search = useSearch({ from: FROM });
  const navigate = useNavigate({ from: FROM });
  const key = votingKey(params.sitting, params.number);
  const voting = useVoting(key);

  // filtry zmieniają adres bez nowego wpisu w historii i bez przewijania na górę
  const setSearch = (next: VotingSearch) =>
    navigate({ search: parseVotingSearch({ ...search, ...next }), replace: true, resetScroll: false });

  return { params, key, voting, search, setSearch };
}
