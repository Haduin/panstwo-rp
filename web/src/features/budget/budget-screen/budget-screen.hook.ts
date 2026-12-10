import { useQuery } from '@tanstack/react-query';
import { BudgetApi, Configuration, ResponseError, type BudgetHistory, type BudgetTransfers, type StateBudget } from '../../../api/generated';

const budgetApi = new BudgetApi(new Configuration({ basePath: '' }));

// 404 z kontraktu: rok jeszcze nie zaimportowany
async function nullIfNotFound<T>(request: Promise<T>): Promise<T | null> {
  try {
    return await request;
  } catch (e) {
    if (e instanceof ResponseError && e.response.status === 404) return null;
    throw e;
  }
}

const fetchBudget = (year: number): Promise<StateBudget | null> => nullIfNotFound(budgetApi.getStateBudget({ year }));
const fetchTransfers = (year: number): Promise<BudgetTransfers | null> => nullIfNotFound(budgetApi.getBudgetTransfers({ year }));

const fetchHistory = (): Promise<BudgetHistory> => budgetApi.getBudgetHistory();

export function useBudgetScreen(year: number) {
  return {
    budget: useQuery({ queryKey: ['budget', year], queryFn: () => fetchBudget(year) }),
    transfers: useQuery({ queryKey: ['budget', year, 'transfers'], queryFn: () => fetchTransfers(year) }),
    history: useQuery({ queryKey: ['budget', 'history'], queryFn: fetchHistory }),
  };
}
