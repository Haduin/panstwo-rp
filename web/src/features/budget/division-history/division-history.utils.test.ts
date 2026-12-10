import { expect, test } from 'vitest';
import type { BudgetLine, BudgetYear } from '../../../api/generated';
import { divisionRows, referenceYear } from './division-history.utils';

const line = (code: string, executed: number): BudgetLine => ({ code, name: `Dział ${code}`, amounts: { planAfterChanges: 0, executed } });
const year = (y: number, month: number, expenditure: number, divisions: BudgetLine[]): BudgetYear => {
  const amounts = { planAfterChanges: 0, executed: expenditure };
  return { year: y, month, totals: { month, revenue: amounts, expenditure: amounts, deficit: amounts }, revenueBySource: [], expenditureByDivision: divisions };
};

// 17 działów w 2025 (15 pokazanych + 2 w „pozostałych”); w 2017 dział 855 jeszcze bez wydatków
const divisions2025 = Array.from({ length: 17 }, (_, i) => line(String(800 + i), (20 - i) * 1e9));
const years = [
  year(2017, 12, 50e9, [line('800', 30e9), line('999', 20e9)]),
  year(2025, 12, divisions2025.reduce((s, l) => s + l.amounts.executed, 0), divisions2025),
  year(2026, 9, 10e9, [line('800', 10e9)]),
];

test('picks divisions by the last closed year, not the year in progress', () => {
  expect(referenceYear(years)?.year).toBe(2025);
  expect(referenceYear([years[2]])?.year).toBe(2026);
});

test('shows the 15 largest divisions, a dash where a division has no spending, and the rest as expenditure minus shown divisions', () => {
  const rows = divisionRows(years);
  expect(rows).toHaveLength(16);
  expect(rows[0]).toMatchObject({ name: '800 Dział 800', 2017: '30,0', 2025: '20,0', 2026: '10,0' });
  expect(rows[1]).toMatchObject({ name: '801 Dział 801', 2017: '–' });
  // 2025: dwa najmniejsze działy (4 i 5 mld); 2017: dział 999 spoza pierwszej piętnastki
  expect(rows[15]).toMatchObject({ id: 'rest', name: 'Pozostałe działy', 2017: '20,0', 2025: '9,0', 2026: '0,0' });
});
