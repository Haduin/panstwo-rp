import type { BudgetYear } from '../../../api/generated';

export interface TaxSplitHistoryProps {
  /** lata od najstarszego, jak w `GET /api/budget/history` */
  years: BudgetYear[];
}
