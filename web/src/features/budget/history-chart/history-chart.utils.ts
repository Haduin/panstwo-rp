import type { BudgetYear } from '../../../api/generated';
import { billions, MONTHS_GENITIVE } from '../budget.utils';

export type YearPoint = {
  year: number;
  /** rok w toku: dane narastająco tylko do miesiąca `month` */
  partial: boolean;
  month: number;
  revenue: number;
  expenditure: number;
  deficit: number;
};

export const toYearPoint = (y: BudgetYear): YearPoint => ({
  year: y.year,
  partial: y.month < 12,
  month: y.month,
  revenue: y.totals.revenue.executed / 1e9,
  expenditure: y.totals.expenditure.executed / 1e9,
  deficit: y.totals.deficit.executed / 1e9,
});

/** Podpis roku: zamknięty to „2025”, w toku „2026 (do września)”. */
export const yearLabel = (p: { year: number; month: number }) =>
  p.month < 12 ? `${p.year} (do ${MONTHS_GENITIVE[p.month - 1]})` : String(p.year);

/** Wynik roku ze znakiem typograficznym: „−42,6” to deficyt, „+3,1” nadwyżka. */
export const signedBillions = (zl: number) => `${zl < 0 ? '−' : '+'}${billions(Math.abs(zl))}`;

export const TAXES = [
  { code: 'vat', header: 'VAT' },
  { code: 'excise', header: 'Akcyza' },
  { code: 'cit', header: 'CIT' },
  { code: 'pit', header: 'PIT' },
] as const;

/** Wykonanie podatku w mld zł albo „–”, gdy w danym roku nie ma go osobno. */
export function taxCell(y: BudgetYear, code: string): string {
  const line = y.revenueBySource.find((l) => l.code === code);
  return line ? billions(line.amounts.executed) : '–';
}

/** Zakres lat jako „2015–2025”; sam rok, gdy jest jeden. */
export function yearRange(years: BudgetYear[]): string {
  const first = years[0]?.year;
  const last = years[years.length - 1]?.year;
  return first === last ? String(first) : `${first}–${last}`;
}
