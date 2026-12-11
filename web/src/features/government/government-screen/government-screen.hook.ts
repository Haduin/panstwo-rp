import { useQuery } from '@tanstack/react-query';
import { Configuration, GovernmentApi } from '../../../api/generated';

const governmentApi = new GovernmentApi(new Configuration({ basePath: '' }));

export function useGovernmentScreen() {
  return useQuery({ queryKey: ['ministers'], queryFn: () => governmentApi.listMinisterRoles() });
}
