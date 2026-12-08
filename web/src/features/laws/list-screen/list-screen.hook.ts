import { useState } from 'react';
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useNavigate, useSearch } from '@tanstack/react-router';
import { Configuration, ProcessesApi } from '../../../api/generated';
import { PAGE_SIZE, parseListSearch, type ListSearch } from './list-screen.utils';

const processesApi = new ProcessesApi(new Configuration({ basePath: '' }));

export function useListScreen() {
  const search = useSearch({ from: '/' });
  const navigate = useNavigate({ from: '/' });
  const kind = search.kind ?? 'project';
  const page = search.page ?? 1;
  const [query, setQuery] = useState(search.q ?? '');
  const [shownQ, setShownQ] = useState(search.q);
  // fraza z adresu (np. „wstecz” w przeglądarce) wygrywa z tym, co wpisano w pole
  if (shownQ !== search.q) {
    setShownQ(search.q);
    setQuery(search.q ?? '');
  }

  const list = useQuery({
    queryKey: ['processes', kind, search.status, search.q, page],
    queryFn: () => processesApi.listProcesses({ kind, status: search.status, q: search.q, page, pageSize: PAGE_SIZE }),
    placeholderData: keepPreviousData,
  });

  const go = (next: ListSearch) => navigate({ search: parseListSearch({ ...search, page: undefined, ...next }) });
  const hasFilters = Boolean(search.status || search.q);

  return { search, kind, page, query, setQuery, list, go, hasFilters };
}
