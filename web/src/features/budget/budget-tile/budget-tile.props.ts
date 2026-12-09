import type { BudgetAmounts } from '../../../api/generated';

export interface BudgetTileProps {
  label: string;
  amounts: BudgetAmounts;
  /** „dane do końca …”, dopisywane pod procentem planu */
  until: string;
}
