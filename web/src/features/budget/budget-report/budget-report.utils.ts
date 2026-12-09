import type { BudgetAmounts, BudgetLine } from '../../../api/generated';

export const TOP_DIVISIONS = 15;

/** Źródło „pozostałe” na końcu listy dochodów. */
export const sortSources = (lines: BudgetLine[]) => [...lines].sort((a, b) => Number(a.code === 'other') - Number(b.code === 'other'));

/** Pierwsze TOP_DIVISIONS działów i jeden wiersz „Pozostałe działy” z sumą reszty. */
export function foldTail(lines: BudgetLine[]): BudgetLine[] {
  // backend sortuje działy malejąco po wykonaniu
  if (lines.length <= TOP_DIVISIONS + 1) return lines;
  const tail = lines.slice(TOP_DIVISIONS);
  const sum = (key: keyof BudgetAmounts) => tail.reduce((s, l) => s + l.amounts[key], 0);
  return [
    ...lines.slice(0, TOP_DIVISIONS),
    { code: 'rest', name: `Pozostałe działy (${tail.length})`, amounts: { planAfterChanges: sum('planAfterChanges'), executed: sum('executed') } },
  ];
}
