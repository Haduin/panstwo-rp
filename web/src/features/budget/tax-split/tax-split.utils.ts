import type { BudgetLine } from '../../../api/generated';
import { billions, plan, type SharedTax, type TaxSplit, taxSplit } from '../budget.utils';

export type SplitColumn = TaxSplit & { code: SharedTax; name: string };

const TAXES: { code: SharedTax; name: string }[] = [
  { code: 'pit', name: 'PIT' },
  { code: 'cit', name: 'CIT' },
];

/** Kolumny tabeli: PIT i CIT, które są w danych. */
export const splitColumns = (lines: BudgetLine[]): SplitColumn[] =>
  TAXES.flatMap(({ code, name }) => {
    const split = taxSplit(lines, code);
    return split ? [{ code, name, ...split }] : [];
  });

// wiersze to kwoty, kolumny to podatki: długie nazwy kwot mieszczą się na wąskim ekranie
export const MEASURES: { key: string; name: string; value: (s: SplitColumn) => string }[] = [
  { key: 'gross', name: 'Wpływy', value: (s) => billions(s.gross) },
  { key: 'shares', name: 'Przekazane samorządom', value: (s) => billions(s.shares) },
  { key: 'net', name: 'Zostaje w budżecie państwa', value: (s) => billions(s.net) },
  { key: 'plan', name: 'Plan budżetu państwa', value: (s) => plan(s.plan, billions) },
];
