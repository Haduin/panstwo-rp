import type { BudgetLine } from '../../../api/generated';

export interface BreakdownProps {
  id: string;
  title: string;
  note: string;
  lines: BudgetLine[];
  tableLines?: BudgetLine[];
  tableLabel: string;
  withCode: boolean;
  /** nagłówek kolumny z nazwą; domyślnie „Nazwa” przy kodzie działu, „Źródło” bez niego */
  nameHeader?: string;
}
