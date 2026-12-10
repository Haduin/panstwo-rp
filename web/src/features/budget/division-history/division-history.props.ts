import type { BudgetYear } from '../../../api/generated';

export interface DivisionHistoryProps {
  /** lata od najstarszego; ostatni może być rokiem w toku */
  years: BudgetYear[];
}
