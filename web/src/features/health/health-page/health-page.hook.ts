import { useQuery } from '@tanstack/react-query';
import { Configuration, HealthApi, HealthFromJSON, ResponseError, type Health } from '../../../api/generated';

// basePath '' = ten sam host; w dev Vite przekazuje /api do backendu
const healthApi = new HealthApi(new Configuration({ basePath: '' }));

async function fetchHealth(): Promise<Health> {
  try {
    return await healthApi.getHealth();
  } catch (e) {
    // 503 to też odpowiedź z kontraktu: aplikacja działa, baza nie
    if (e instanceof ResponseError && e.response.status === 503) return HealthFromJSON(await e.response.json());
    throw e;
  }
}

export function useHealthPage() {
  return useQuery({ queryKey: ['health'], queryFn: fetchHealth });
}
