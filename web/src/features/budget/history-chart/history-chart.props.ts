import type { BudgetYear, Inflation } from '../../../api/generated';

export interface HistoryChartProps {
  /** lata od najstarszego; ostatni może być rokiem w toku */
  years: BudgetYear[];
  /** CPI z GUS; bez niego wykres tylko w kwotach nominalnych */
  inflation?: Inflation;
}
