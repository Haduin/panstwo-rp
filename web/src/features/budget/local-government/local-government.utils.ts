import type { PublicFinanceEntity } from '../../../api/generated';
import type { TableRow } from '../../../shared/table/table.props';
import { isNil } from '../../../shared/type-guards/type-guards';
import { billions } from '../budget.utils';
import { signedBillions, type YearPoint } from '../history-chart/history-chart.utils';

/** Pozycje arkusza JST (MF, zbiór 4315) według nazw z arkusza; „Dotacje …” sumujemy osobno, bo MF dzieli je na kilka wierszy. */
const ITEMS = {
  'Dochody ogółem': 'revenue',
  'Dochody własne': 'ownRevenue',
  'Podatek dochodowy od osób fizycznych': 'pit',
  'Podatek dochodowy od osób prawnych': 'cit',
  'Subwencja ogólna': 'subsidy',
  'Wydatki ogółem': 'expenditure',
  'Wydatki bieżące': 'currentExpenditure',
  'Wydatki majątkowe': 'capitalExpenditure',
  Wynik: 'result',
} as const;
const GRANTS = 'Dotacje';

type Measure = (typeof ITEMS)[keyof typeof ITEMS] | 'grants';

/** kotwica sekcji, cel linków z tabel PIT i CIT */
export const LOCAL_GOVERNMENT_ID = 'budget-local-government';

const UNITS: Record<string, number> = { 'mld zł': 1e9, 'mln zł': 1e6 };

/** Rok samorządów razem, kwoty w zł; brak kwoty, gdy arkusz nie ma pozycji. Rok w toku narastająco do kwartału `quarters`. */
export type LocalGovernmentYear = { year: number; quarters: number } & Partial<Record<Measure, number>>;

/**
 * Lata z kwartałów arkusza JST: suma kwartałów roku, od `fromYear` (zakres jak w „Budżecie państwa w latach”).
 * Liczba kwartałów roku według „Dochodów ogółem”; pozycja z inną liczbą kwartałów (MF podał ją później albo „b.d.”)
 * nie ma kwoty, żeby nie udawała całego okresu.
 */
export function localGovernmentYears(entity: PublicFinanceEntity, fromYear = 0): LocalGovernmentYear[] {
  const rows = entity.rows.flatMap((row) => {
    const measure: Measure | undefined = row.item.startsWith(GRANTS) ? 'grants' : ITEMS[row.item as keyof typeof ITEMS];
    const unit = UNITS[row.unit];
    return isNil(measure) || isNil(unit) ? [] : [{ measure, unit, values: row.values.filter((v) => v.year >= fromYear) }];
  });
  const quarters = new Map<number, number>();
  for (const v of rows.find((r) => r.measure === 'revenue')?.values ?? []) quarters.set(v.year, (quarters.get(v.year) ?? 0) + 1);

  return [...quarters]
    .sort(([a], [b]) => a - b)
    .map(([year, count]) => {
      const y: LocalGovernmentYear = { year, quarters: count };
      const incomplete = new Set<Measure>();
      for (const { measure, unit, values } of rows) {
        const inYear = values.filter((v) => v.year === year);
        if (inYear.length !== count) incomplete.add(measure);
        y[measure] = (y[measure] ?? 0) + inYear.reduce((sum, v) => sum + v.value * unit, 0);
      }
      incomplete.forEach((m) => delete y[m]);
      return y;
    });
}

/** Podpis roku: zamknięty „2025”, w toku z kwartałami („I–III kw. 2026”). */
export const quarterLabel = ({ year, quarters }: LocalGovernmentYear) =>
  quarters === 4 ? String(year) : `${quarters === 1 ? 'I' : `I–${['', 'I', 'II', 'III'][quarters]}`} kw. ${year}`;

/** Punkty wykresu; rok bez kompletu dochodów, wydatków i wyniku pomija, żeby nie rysować zera. */
export const chartPoints = (years: LocalGovernmentYear[]): YearPoint[] =>
  years.flatMap(({ revenue, expenditure, result, ...y }) =>
    isNil(revenue) || isNil(expenditure) || isNil(result)
      ? []
      : [{ year: y.year, partial: y.quarters < 4, month: y.quarters * 3, label: quarterLabel(y), revenue: revenue / 1e9, expenditure: expenditure / 1e9, deficit: result / 1e9 }],
  );

const cell = (zl: number | undefined, format = billions) => (isNil(zl) ? '–' : format(zl));
const otherOwn = ({ ownRevenue, pit, cit }: LocalGovernmentYear) =>
  isNil(ownRevenue) || isNil(pit) || isNil(cit) ? undefined : ownRevenue - pit - cit;

/** Dochody, wydatki i wynik roku, mld zł. */
export const totalsRow = (y: LocalGovernmentYear): TableRow => ({
  id: String(y.year),
  year: quarterLabel(y),
  revenue: cell(y.revenue),
  expenditure: cell(y.expenditure),
  currentExpenditure: cell(y.currentExpenditure),
  capitalExpenditure: cell(y.capitalExpenditure),
  result: cell(y.result, signedBillions),
});

/** Skąd są dochody: udziały w PIT i CIT, reszta dochodów własnych, subwencja i dotacje, mld zł; razem dają dochody ogółem. */
export const structureRow = (y: LocalGovernmentYear): TableRow => ({
  id: String(y.year),
  year: quarterLabel(y),
  revenue: cell(y.revenue),
  pit: cell(y.pit),
  cit: cell(y.cit),
  otherOwn: cell(otherOwn(y)),
  subsidy: cell(y.subsidy),
  grants: cell(y.grants),
});
