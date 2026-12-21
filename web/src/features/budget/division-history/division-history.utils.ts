import type { BudgetYear } from '../../../api/generated';
import type { TableRow } from '../../../shared/table/table.props';
import { isNil } from '../../../shared/type-guards/type-guards';
import { billions } from '../budget.utils';
import { TOP_DIVISIONS } from '../budget-report/budget-report.utils';

/** Rok, według którego wybieramy działy: ostatni zamknięty, a bez takiego ostatni w ogóle. */
export const referenceYear = (years: BudgetYear[]) => years.filter((y) => y.month === 12).at(-1) ?? years.at(-1);

/**
 * Wiersze tabeli „dział × rok” (mld zł): największe działy roku odniesienia i „Pozostałe działy”, czyli wydatki ogółem minus
 * pokazane działy. Dział bez wydatków w danym roku (klasyfikacja się zmieniała) ma „–”.
 */
export function divisionRows(years: BudgetYear[]): TableRow[] {
  // backend sortuje działy malejąco po wykonaniu
  const top = (referenceYear(years)?.expenditureByDivision ?? []).slice(0, TOP_DIVISIONS);
  const rows = top.map(({ code, name }) => ({
    id: code,
    name: `${code} ${name}`,
    ...Object.fromEntries(
      years.map((y) => {
        const line = y.expenditureByDivision.find((l) => l.code === code);
        return [y.year, isNil(line) ? '–' : billions(line.amounts.executed)];
      }),
    ),
  }));
  const codes = new Set(top.map((l) => l.code));
  const rest = Object.fromEntries(
    years.map((y) => [
      y.year,
      billions(y.totals.expenditure.executed - y.expenditureByDivision.filter((l) => codes.has(l.code)).reduce((s, l) => s + l.amounts.executed, 0)),
    ]),
  );
  return [...rows, { id: 'rest', name: 'Pozostałe działy', ...rest }];
}
