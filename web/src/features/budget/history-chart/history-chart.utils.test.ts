import { expect, test } from 'vitest';
import type { BudgetYear, Inflation } from '../../../api/generated';
import { baseYear, deflator, inflationPercent, planNote, resultInWords, signedPercent, toYearPoints } from './history-chart.utils';

test('tooltip plan note says the planned result in words and is empty without a plan', () => {
  expect(planNote(-50e9, resultInWords)).toBe(' (plan: deficyt 50,0)');
  expect(planNote(3.1e9, resultInWords)).toBe(' (plan: nadwyżka 3,1)');
  expect(planNote(undefined, resultInWords)).toBe('');
});

const cpi = (years: [number, number, number?][]): Inflation => ({
  sourceUrl: 'https://bdl.stat.gov.pl/api/v1/data/by-unit/000000000000',
  fetchedAt: '2026-12-16T03:10:00Z',
  years: years.map(([year, index, quarters]) => ({ year, index, quarters })),
});

test('constant prices use the latest year with a GUS yearly average as the base and chain indices both ways', () => {
  const inflation = cpi([[2023, 111.4], [2024, 103.6], [2025, 103.6], [2026, 102.65, 2]]);
  expect(baseYear(inflation)).toBe(2025);
  expect(deflator(inflation, 2025, 2025)).toBe(1);
  // 2023 → ceny 2025: wzrost cen w 2024 i 2025
  expect(deflator(inflation, 2025, 2023)).toBeCloseTo(1.036 * 1.036, 10);
  expect(deflator(inflation, 2025, 2026)).toBeCloseTo(1 / 1.0265, 10);
  // brak wskaźnika za 2022 r.: roku 2021 nie da się przeliczyć
  expect(deflator(inflation, 2025, 2021)).toBeUndefined();
});

test('real change is between closed years only and equals nominal change deflated by that year’s CPI', () => {
  const year = (y: number, month: number, revenue: number): BudgetYear => ({
    year: y,
    month,
    totals: {
      month,
      revenue: { planAfterChanges: 0, executed: revenue },
      expenditure: { planAfterChanges: 0, executed: revenue * 1.1 },
      deficit: { planAfterChanges: 0, executed: -revenue * 0.1 },
    },
    revenueBySource: [],
    expenditureByDivision: [],
  });
  const points = toYearPoints([year(2024, 12, 100e9), year(2025, 12, 110e9), year(2026, 9, 90e9)], cpi([[2024, 103.6], [2025, 103.6], [2026, 102.65, 2]]));

  expect(points[0]?.real?.revenue).toBeCloseTo(103.6, 10);
  expect(points[1]?.realChange?.revenue).toBeCloseTo(1.1 / 1.036 - 1, 10);
  expect(points[1]?.inflation).toEqual({ index: 103.6, quarters: undefined });
  expect(points[2]?.realChange).toBeUndefined();
  expect(points[2]?.real?.revenue).toBeCloseTo(90 / 1.0265, 10);
  expect(inflationPercent(114.4)).toBe('14,4%');
  expect(inflationPercent(99.1)).toBe('−0,9%');
  expect(signedPercent(0.021)).toBe('+2,1%');
  expect(signedPercent(-0.05)).toBe('−5,0%');
});
