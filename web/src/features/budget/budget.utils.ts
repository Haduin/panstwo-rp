import type { BudgetAmounts } from '../../api/generated';

const oneDecimal = { minimumFractionDigits: 1, maximumFractionDigits: 1 };

/** Kwota w zł jako „438,8” (mld zł). */
export const billions = (zl: number) => (zl / 1e9).toLocaleString('pl-PL', oneDecimal);

/** Kwota w zł jako „438 818,8” (mln zł), do tabel z dokładnymi kwotami. */
// 'always': polski zapis grupuje dopiero od 5 cyfr, a w kolumnie tabeli liczby mają się równać
export const millions = (zl: number) => (zl / 1e6).toLocaleString('pl-PL', { ...oneDecimal, useGrouping: 'always' });

export const NO_PLAN = 'brak planu w danych';

/** Trezor nie podaje planu za część miesięcy (2026: styczeń–marzec) i zwraca wtedy 0, a nie plan zerowy. */
export const hasPlan = (plan: number) => plan !== 0;

export const MONTHS = ['styczeń', 'luty', 'marzec', 'kwiecień', 'maj', 'czerwiec', 'lipiec', 'sierpień', 'wrzesień', 'październik', 'listopad', 'grudzień'];
export const MONTHS_GENITIVE = ['stycznia', 'lutego', 'marca', 'kwietnia', 'maja', 'czerwca', 'lipca', 'sierpnia', 'września', 'października', 'listopada', 'grudnia'];
export const MONTHS_SHORT = ['sty', 'lut', 'mar', 'kwi', 'maj', 'cze', 'lip', 'sie', 'wrz', 'paź', 'lis', 'gru'];

/** Plan po zmianach w podanym formacie albo „brak planu w danych”. */
export const plan = (a: BudgetAmounts, format: (zl: number) => string) => (hasPlan(a.planAfterChanges) ? format(a.planAfterChanges) : NO_PLAN);

export const SOURCE = 'Źródło: Ministerstwo Finansów, Trezor (sprawozdania Rb-27 i Rb-28).';
