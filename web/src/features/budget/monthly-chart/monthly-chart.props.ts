import type { BudgetMonth } from '../../../api/generated';

export interface MonthlyChartProps {
  months: BudgetMonth[];
  /** ostatni miesiąc z danymi (1–12); dalsze miesiące są zakreskowane */
  latestMonth: number;
}
