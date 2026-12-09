import type { BudgetTransfers, StateBudget } from '../../../api/generated';

export interface BudgetReportProps {
  budget: StateBudget;
  /** brak, póki się wczytują albo gdy nie ma ich za ten rok */
  transfers?: BudgetTransfers;
  transfersFailed: boolean;
}
