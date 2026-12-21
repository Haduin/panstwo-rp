import { useQuery } from '@tanstack/react-query';
import { useNavigate, useSearch } from '@tanstack/react-router';
import { Configuration, GovernmentApi } from '../../../api/generated';
import { clampDay, firstFullDay } from '../cabinet-on-day/cabinet-on-day.utils';
import { parseGovernmentSearch, today, type GovernmentSearch } from './government-screen.utils';

const governmentApi = new GovernmentApi(new Configuration({ basePath: '' }));
const FROM = '/rzad';

export function useGovernmentScreen() {
  const ministers = useQuery({ queryKey: ['ministers'], queryFn: () => governmentApi.listMinisterRoles() });
  const search = useSearch({ from: FROM });
  const navigate = useNavigate({ from: FROM });
  const lastDay = today();
  const firstDay = firstFullDay(ministers.data ?? []);
  const day = clampDay(search.day ?? lastDay, firstDay, lastDay);
  const personRoles = (ministers.data ?? []).filter((r) => r.person === search.person);

  // wybór dnia zmienia adres bez nowego wpisu w historii i bez przewijania na górę; dziś nie trafia do adresu
  const setDay = (next: string | undefined) =>
    navigate({ search: parseGovernmentSearch({ ...search, day: next === lastDay ? undefined : next } satisfies GovernmentSearch), replace: true, resetScroll: false });

  return { ministers, day, firstDay, lastDay, setDay, person: search.person, personRoles };
}
