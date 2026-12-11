import type { BudgetAmounts, BudgetLine } from '../../api/generated';

const oneDecimal = { minimumFractionDigits: 1, maximumFractionDigits: 1 };

// polski zapis kwot ujemnych używa znaku minus (U+2212), a toLocaleString daje dywiz
const minus = (text: string) => text.replace('-', '−');

/** Kwota w zł jako „438,8” (mld zł); ujemna ze znakiem minus. */
export const billions = (zl: number) => minus((zl / 1e9).toLocaleString('pl-PL', oneDecimal));

/** Kwota w zł jako „438 818,8” (mln zł), do tabel z dokładnymi kwotami. */
// 'always': polski zapis grupuje dopiero od 5 cyfr, a w kolumnie tabeli liczby mają się równać
export const millions = (zl: number) => minus((zl / 1e6).toLocaleString('pl-PL', { ...oneDecimal, useGrouping: 'always' }));

export const NO_PLAN = 'brak planu w danych';

/** Trezor nie podaje planu za część miesięcy (2026: styczeń–marzec) i zwraca wtedy 0, a nie plan zerowy. */
export const hasPlan = (plan: number) => plan !== 0;

export const MONTHS = ['styczeń', 'luty', 'marzec', 'kwiecień', 'maj', 'czerwiec', 'lipiec', 'sierpień', 'wrzesień', 'październik', 'listopad', 'grudzień'];
export const MONTHS_GENITIVE = ['stycznia', 'lutego', 'marca', 'kwietnia', 'maja', 'czerwca', 'lipca', 'sierpnia', 'września', 'października', 'listopada', 'grudnia'];
export const MONTHS_SHORT = ['sty', 'lut', 'mar', 'kwi', 'maj', 'cze', 'lip', 'sie', 'wrz', 'paź', 'lis', 'gru'];

/** Plan po zmianach w podanym formacie albo „brak planu w danych”. */
export const plan = (a: BudgetAmounts, format: (zl: number) => string) => (hasPlan(a.planAfterChanges) ? format(a.planAfterChanges) : NO_PLAN);


export type SharedTax = 'pit' | 'cit';

/** Podatek dzielony z samorządami: wpływy brutto, przekazane samorządom (dodatnio), reszta w budżecie państwa i jej plan, w zł. */
export interface TaxSplit {
  gross: number;
  shares: number;
  net: number;
  /** plan po zmianach; MF planuje PIT i CIT po odjęciu udziałów, więc dotyczy `net` */
  plan: BudgetAmounts;
}

const share = (tax: SharedTax) => `${tax}_jst_share`;

/** PIT albo CIT z udziałami samorządów; brak, gdy w danych roku nie ma tego podatku. */
export function taxSplit(lines: BudgetLine[], tax: SharedTax): TaxSplit | undefined {
  const gross = lines.find((l) => l.code === tax);
  if (!gross) return undefined;
  const shares = -(lines.find((l) => l.code === share(tax))?.amounts.executed ?? 0);
  const net = gross.amounts.executed - shares;
  return { gross: gross.amounts.executed, shares, net, plan: { planAfterChanges: gross.amounts.planAfterChanges, executed: net } };
}

/** Źródła dochodów z PIT i CIT po odjęciu udziałów samorządów (jak plan MF), bez osobnych wierszy udziałów. */
export const netSources = (lines: BudgetLine[]): BudgetLine[] =>
  lines
    .filter((l) => !l.code.endsWith('_jst_share'))
    .map((l) => {
      const split = l.code === 'pit' || l.code === 'cit' ? taxSplit(lines, l.code) : undefined;
      return split ? { ...l, amounts: split.plan } : l;
    });
