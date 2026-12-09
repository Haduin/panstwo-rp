import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Configuration, SourcesApi } from '../../api/generated';
import { DATASETS, fetchedAtFormat, type DatasetKey } from '../data-sources';
import { isNil, isNotNil } from '../type-guards/type-guards';

const sourcesApi = new SourcesApi(new Configuration({ basePath: '' }));

export function useSourceInfo(dataset: DatasetKey, fetchedAt?: string) {
  const [isOpen, setOpen] = useState(false);
  const { source } = DATASETS[dataset];
  // pytamy dopiero po otwarciu: większość czytelników nie zajrzy w źródło
  const sources = useQuery({
    queryKey: ['sources'],
    queryFn: () => sourcesApi.listSourceFetches(),
    enabled: isOpen && isNil(fetchedAt),
  });
  const at = fetchedAt ?? sources.data?.find((s) => s.source === source)?.lastFetchedAt;

  let fetched: string;
  if (isNotNil(at)) fetched = fetchedAtFormat.format(new Date(at));
  else if (sources.isError || sources.isSuccess) fetched = 'data niedostępna';
  else fetched = 'sprawdzam…';

  return { setOpen, fetched, label: fetchedAt ? 'Rekord pobrany' : 'Ostatnie pobranie ze źródła' };
}
