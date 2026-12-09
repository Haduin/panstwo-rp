import { useQuery } from '@tanstack/react-query';
import { BudgetApi, Configuration, ResponseError, type StateBudget } from '../../../api/generated';

const budgetApi = new BudgetApi(new Configuration({ basePath: '' }));

async function fetchBudget(year: number): Promise<StateBudget | null> {
  try {
    return await budgetApi.getStateBudget({ year });
  } catch (e) {
    // 404 z kontraktu: rok jeszcze nie zaimportowany
    if (e instanceof ResponseError && e.response.status === 404) return null;
    throw e;
  }
}

export function useBudgetScreen(year: number) {
  return useQuery({ queryKey: ['budget', year], queryFn: () => fetchBudget(year) });
}
