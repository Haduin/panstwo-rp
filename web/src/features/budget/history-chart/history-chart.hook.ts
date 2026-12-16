import { useState } from 'react';
import type { BudgetYear, Inflation } from '../../../api/generated';
import { toYearPoints, yearRange } from './history-chart.utils';

export type HistoryView = 'nominal' | 'real';

/** Punkty wykresu z kwotami w cenach stałych i wybór widoku: nominalnie albo w cenach roku bazowego (tylko przy szeregu CPI). */
export function useHistoryChart(years: BudgetYear[], inflation?: Inflation) {
  const data = toYearPoints(years, inflation);
  const closed = years.filter((y) => y.month === 12);
  const base = data.find((p) => p.real)?.real?.base;
  const [view, setView] = useState<HistoryView>('nominal');
  return {
    data,
    range: yearRange(years),
    current: data.find((p) => p.partial),
    last: closed[closed.length - 1],
    base,
    quartersOnly: data.find((p) => p.inflation?.quarters),
    view,
    setView,
    real: view === 'real' && base !== undefined,
    pointOf: (year: number) => data.find((p) => p.year === year),
  };
}
