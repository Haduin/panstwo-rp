import type { BudgetTransfers, BudgetYear, StateBudget } from '../../../api/generated';

export interface BudgetReportProps {
  budget: StateBudget;
  /** brak, póki się wczytują albo gdy nie ma ich za ten rok */
  transfers?: BudgetTransfers;
  transfersFailed: boolean;
  /** lata od najstarszego; brak, póki się wczytują */
  history?: BudgetYear[];
  historyFailed: boolean;
}
