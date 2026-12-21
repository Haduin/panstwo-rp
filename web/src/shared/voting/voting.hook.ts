import { useQuery } from '@tanstack/react-query';
import { Configuration, ResponseError, VotingsApi, type VotingDetail, type VotingKeyDto } from '../../api/generated';
import { TERM } from '../poc-term';

const votingsApi = new VotingsApi(new Configuration({ basePath: '' }));

// 404 z kontraktu: import posłów jeszcze nie pobrał tego głosowania
async function fetchVoting({ sitting, number }: VotingKeyDto): Promise<VotingDetail | null> {
  try {
    return await votingsApi.getVoting({ term: TERM, sitting, number });
  } catch (e) {
    if (e instanceof ResponseError && e.response.status === 404) return null;
    throw e;
  }
}

/** Głosowanie z głosami imiennymi; `data` null: nie ma go w bazie (404). Wspólne dla widoku ustawy i strony głosowania. */
export function useVoting(votingKey: VotingKeyDto) {
  return useQuery({
    queryKey: ['voting', TERM, votingKey.sitting, votingKey.number],
    queryFn: () => fetchVoting(votingKey),
  });
}
