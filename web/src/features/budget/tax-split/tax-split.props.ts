import type { ReactNode } from 'react';
import type { BudgetLine } from '../../../api/generated';

export interface TaxSplitProps {
  /** źródła dochodów z API, z wierszami `pit_jst_share` i `cit_jst_share` */
  lines: BudgetLine[];
  /** dopisek o okresie, np. „dane do końca września” */
  until: string;
  /** `SourceInfo` zbioru dochodów */
  source: ReactNode;
  /** sekcja „Samorządy w latach” jest na stronie, więc tekst może do niej linkować */
  hasLocalGovernment: boolean;
}
