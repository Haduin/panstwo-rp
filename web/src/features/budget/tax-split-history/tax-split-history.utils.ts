import type { BudgetYear } from '../../../api/generated';
import type { TableRow } from '../../../shared/table/table.props';
import { billions, type SharedTax, taxSplit } from '../budget.utils';
import { yearLabel } from '../history-chart/history-chart.utils';

export const SHARED_TAXES: { code: SharedTax; name: string }[] = [
  { code: 'pit', name: 'PIT' },
  { code: 'cit', name: 'CIT' },
];

/** Wiersz roku: dla PIT i CIT wpływy, przekazane samorządom i reszta w budżecie państwa, mld zł; „–”, gdy podatku nie ma osobno. */
export const splitRow = (y: BudgetYear): TableRow => ({
  id: String(y.year),
  year: yearLabel(y),
  ...Object.fromEntries(
    SHARED_TAXES.flatMap(({ code }) => {
      const split = taxSplit(y.revenueBySource, code);
      const cell = (zl: number | undefined) => (zl === undefined ? '–' : billions(zl));
      return [
        [`${code}Gross`, cell(split?.gross)],
        [`${code}Shares`, cell(split?.shares)],
        [`${code}Net`, cell(split?.net)],
      ];
    }),
  ),
});
