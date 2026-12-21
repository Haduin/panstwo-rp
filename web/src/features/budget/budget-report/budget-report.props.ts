import type { BudgetTransfers, BudgetYear, Inflation, PublicFinanceEntity, StateBudget } from '../../../api/generated';

export interface BudgetReportProps {
  budget: StateBudget;
  /** brak, póki się wczytują albo gdy nie ma ich za ten rok */
  transfers?: BudgetTransfers;
  transfersFailed: boolean;
  /** lata od najstarszego; brak, póki się wczytują */
  history?: BudgetYear[];
  historyFailed: boolean;
  /** CPI z GUS do historii; brak, gdy go nie zaimportowano */
  inflation?: Inflation;
  /** arkusz JST szeregów MF; brak, póki się wczytuje albo gdy go nie zaimportowano */
  localGovernment?: PublicFinanceEntity;
  localGovernmentFailed: boolean;
}
