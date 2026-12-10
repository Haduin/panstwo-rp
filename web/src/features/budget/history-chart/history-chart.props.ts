import type { BudgetYear } from '../../../api/generated';

export interface HistoryChartProps {
  /** lata od najstarszego; ostatni może być rokiem w toku */
  years: BudgetYear[];
}
