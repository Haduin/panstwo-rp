import type { BudgetAmounts, BudgetYear, Inflation } from '../../../api/generated';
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
  /** inflacja w roku: CPI (poprzedni rok = 100); `quarters`, gdy to średnia z kwartałów roku w toku */
  inflation?: { index: number; quarters?: number };
  /** kwoty w mld zł w cenach roku `base` */
  real?: { base: number; revenue: number; expenditure: number; deficit: number };
  /** realna zmiana rok do roku jako ułamek; tylko między dwoma zamkniętymi latami */
  realChange?: { revenue: number; expenditure: number };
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

/** Rok bazowy cen stałych: najnowszy rok ze średnią roczną GUS, a nie z kwartałów. */
export const baseYear = (inflation: Inflation) => inflation.years.filter((y) => isNil(y.quarters)).at(-1)?.year;

/**
 * Mnożnik do cen roku `base`: kwota roku `year` razy mnożnik to kwota w cenach roku bazowego. Przed bazą iloczyn wskaźników
 * lat year+1…base, po bazie odwrotność iloczynu base+1…year. undefined, gdy brak wskaźnika któregoś z tych lat.
 */
export function deflator(inflation: Inflation, base: number, year: number): number | undefined {
  const [from, to] = year <= base ? [year + 1, base] : [base + 1, year];
  let product = 1;
  for (let y = from; y <= to; y++) {
    const index = inflation.years.find((i) => i.year === y)?.index;
    if (isNil(index)) return undefined;
    product *= index / 100;
  }
  return year <= base ? product : 1 / product;
}

/** Punkty wykresu z inflacją, kwotami w cenach stałych i realną zmianą r/r, gdy jest szereg CPI. */
export function toYearPoints(years: BudgetYear[], inflation?: Inflation): YearPoint[] {
  const base = inflation && baseYear(inflation);
  const points = years.map((y): YearPoint => {
    const point = toYearPoint(y);
    if (!inflation || isNil(base)) return point;
    const cpi = inflation.years.find((i) => i.year === y.year);
    const factor = deflator(inflation, base, y.year);
    return {
      ...point,
      inflation: cpi && { index: cpi.index, quarters: cpi.quarters ?? undefined },
      real: isNil(factor)
        ? undefined
        : { base, revenue: point.revenue * factor, expenditure: point.expenditure * factor, deficit: point.deficit * factor },
    };
  });
  return points.map((p, i) => {
    const prev = points[i - 1];
    if (!p.real || !prev?.real || p.partial || prev.partial || prev.year !== p.year - 1) return p;
    return {
      ...p,
      realChange: { revenue: p.real.revenue / prev.real.revenue - 1, expenditure: p.real.expenditure / prev.real.expenditure - 1 },
    };
  });
}

const percentFormat = { minimumFractionDigits: 1, maximumFractionDigits: 1 };

/** Inflacja ze wskaźnika (poprzedni rok = 100): 114,4 to „14,4%”, 99,1 to „−0,9%”. */
export const inflationPercent = (index: number) =>
  `${(index - 100).toLocaleString('pl-PL', percentFormat).replace('-', '−')}%`;

/** Zmiana jako ułamek ze znakiem: 0,021 to „+2,1%”, −0,05 to „−5,0%”. */
export const signedPercent = (fraction: number) =>
  `${fraction < 0 ? '−' : '+'}${Math.abs(fraction * 100).toLocaleString('pl-PL', percentFormat)}%`;

/** Kwartały od początku roku: 1 to „I”, 3 to „I–III”. */
export const quarterRange = (quarters: number) => (quarters === 1 ? 'I' : `I–${['', 'I', 'II', 'III', 'IV'][quarters]}`);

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
