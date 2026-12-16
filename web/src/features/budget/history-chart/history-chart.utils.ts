import type { BudgetAmounts, BudgetYear } from '../../../api/generated';
import { isNil } from '../../../shared/type-guards/type-guards';
import { billions, hasPlan, MONTHS_GENITIVE } from '../budget.utils';

export type YearPoint = {
  year: number;
  /** rok w toku: dane narastająco tylko do miesiąca `month` */
  partial: boolean;
  month: number;
  /** podpis roku w dymku; bez niego z miesiąca („2026 (do września)”) */
  label?: string;
  revenue: number;
  expenditure: number;
  deficit: number;
  /** plan po zmianach w zł; brak, gdy Trezor go nie podaje */
  revenuePlan?: number;
  expenditurePlan?: number;
  deficitPlan?: number;
};

const planOf = (a: BudgetAmounts) => (hasPlan(a.planAfterChanges) ? a.planAfterChanges : undefined);

export const toYearPoint = (y: BudgetYear): YearPoint => ({
  year: y.year,
  partial: y.month < 12,
  month: y.month,
  revenue: y.totals.revenue.executed / 1e9,
  expenditure: y.totals.expenditure.executed / 1e9,
  deficit: y.totals.deficit.executed / 1e9,
  revenuePlan: planOf(y.totals.revenue),
  expenditurePlan: planOf(y.totals.expenditure),
  deficitPlan: planOf(y.totals.deficit),
});

/** Podpis roku: zamknięty to „2025”, w toku „2026 (do września)”. */
export const yearLabel = (p: { year: number; month: number }) =>
  p.month < 12 ? `${p.year} (do ${MONTHS_GENITIVE[p.month - 1]})` : String(p.year);

/** Dopisek do kwoty w dymku: „ (plan: 286,7)” albo nic, gdy planu nie ma w danych. */
export const planNote = (zl: number | undefined, format: (zl: number) => string) => (isNil(zl) ? '' : ` (plan: ${format(zl)})`);

/** Wynik słownie, bez znaku: „deficyt 50,0” albo „nadwyżka 3,1”. */
export const resultInWords = (zl: number) => `${zl > 0 ? 'nadwyżka' : 'deficyt'} ${billions(Math.abs(zl))}`;

/** Wynik roku ze znakiem typograficznym: „−42,6” to deficyt, „+3,1” nadwyżka. */
export const signedBillions = (zl: number) => `${zl < 0 ? '−' : '+'}${billions(Math.abs(zl))}`;

export const TAXES = [
  { code: 'vat', header: 'VAT' },
  { code: 'excise', header: 'Akcyza' },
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
