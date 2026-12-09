import type { BudgetMonth } from '../../../api/generated';
import { hasPlan, MONTHS } from '../budget.utils';

export type Point = { month: number; revenue: number; expenditure: number; revenuePlan: number | null; expenditurePlan: number | null };

export const SERIES = {
  revenue: { name: 'Dochody', color: 'var(--prp-chart-1)' },
  expenditure: { name: 'Wydatki', color: 'var(--prp-chart-2)' },
} as const;

export const toPoint = (m: BudgetMonth): Point => ({
  month: m.month,
  revenue: m.revenue.executed / 1e9,
  expenditure: m.expenditure.executed / 1e9,
  // brak planu w danych to przerwa w linii, a nie plan zerowy
  revenuePlan: hasPlan(m.revenue.planAfterChanges) ? m.revenue.planAfterChanges / 1e9 : null,
  expenditurePlan: hasPlan(m.expenditure.planAfterChanges) ? m.expenditure.planAfterChanges / 1e9 : null,
});

/** Miesiące bez planu w danych jako „styczeń–marzec” (albo jeden miesiąc); undefined, gdy plan jest wszędzie. */
export function noPlanRange(months: BudgetMonth[]): string | undefined {
  const noPlan = months.filter((m) => !hasPlan(m.revenue.planAfterChanges) || !hasPlan(m.expenditure.planAfterChanges)).map((m) => MONTHS[m.month - 1]);
  return noPlan.length > 1 ? `${noPlan[0]}–${noPlan[noPlan.length - 1]}` : noPlan[0];
}
