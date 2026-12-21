import { useQuery } from '@tanstack/react-query';
import { Configuration, SourcesApi } from '../../../api/generated';
import { DATASETS, fetchedAtFormat, SOURCES, type SourceKey } from '../../../shared/data-sources';

const sourcesApi = new SourcesApi(new Configuration({ basePath: '' }));

export function useSourcesPage() {
  const fetches = useQuery({ queryKey: ['sources'], queryFn: () => sourcesApi.listSourceFetches() });

  const lastFetched = (key: SourceKey) => {
    if (fetches.isPending) return 'sprawdzam…';
    const at = fetches.data?.find((s) => s.source === key)?.lastFetchedAt;
    return at ? fetchedAtFormat.format(new Date(at)) : 'data niedostępna';
  };

  const sources = (Object.keys(SOURCES) as SourceKey[]).map((key) => ({
    key,
    ...SOURCES[key],
    lastFetched: lastFetched(key),
    datasets: Object.values(DATASETS).filter((d) => d.source === key),
  }));

  return { sources, isError: fetches.isError };
}
