import { useQuery } from '@tanstack/react-query';
import { useParams } from '@tanstack/react-router';
import { Configuration, ProcessesApi } from '../../../api/generated';
import { TERM } from '../laws.utils';
import { isNotFound } from './detail-screen.utils';

const processesApi = new ProcessesApi(new Configuration({ basePath: '' }));

export function useDetailScreen() {
  const { printNumber } = useParams({ from: '/ustawy/$printNumber' });
  const detail = useQuery({
    queryKey: ['process', TERM, printNumber],
    queryFn: () => processesApi.getProcess({ term: TERM, number: printNumber }),
  });
  const notFound = isNotFound(detail.error);
  return { printNumber, detail, notFound };
}
