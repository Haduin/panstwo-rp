import { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useNavigate, useSearch } from '@tanstack/react-router';
import { Configuration, VotingsApi } from '../../../api/generated';
import { TERM } from '../../../shared/poc-term';
import { PAGE_SIZE, parseVotingListSearch, type VotingListSearch } from './voting-list-screen.utils';

const votingsApi = new VotingsApi(new Configuration({ basePath: '' }));

export function useVotingListScreen() {
  const search = useSearch({ from: '/glosowania' });
  const navigate = useNavigate({ from: '/glosowania' });
  const page = search.page ?? 1;
  const [query, setQuery] = useState(search.q ?? '');
  const [shownQ, setShownQ] = useState(search.q);
  // fraza z adresu (np. „wstecz” w przeglądarce) wygrywa z tym, co wpisano w pole
  if (shownQ !== search.q) {
    setShownQ(search.q);
    setQuery(search.q ?? '');
  }

  const list = useQuery({
    queryKey: ['votings', TERM, search.sitting, search.legislative, search.q, page],
    queryFn: () =>
      votingsApi.listVotings({
        term: TERM,
        sitting: search.sitting,
        legislative: search.legislative,
        q: search.q,
        page,
        pageSize: PAGE_SIZE,
      }),
    placeholderData: keepPreviousData,
  });

  const go = (next: VotingListSearch) => navigate({ search: parseVotingListSearch({ ...search, page: undefined, ...next }) });
  const hasFilters = Boolean(search.sitting || search.legislative || search.q);

  return { search, page, query, setQuery, list, go, hasFilters };
}
