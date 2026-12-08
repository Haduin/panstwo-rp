import type { OsrDto } from '../../../api/generated';
import { isNotEmpty } from '../../../shared/type-guards/type-guards';

// kwoty OSR ze znakiem i typograficznym minusem; grupy cyfr także w liczbach czterocyfrowych
const amount = new Intl.NumberFormat('pl-PL', { signDisplay: 'exceptZero', maximumFractionDigits: 1, useGrouping: 'always' });
export const formatAmount = (n: number) => amount.format(n).replace('-', '−');

export const columns = (osr: OsrDto) => osr.rows[0]?.amounts.map((_, i) => String(osr.years[i] ?? `rok ${i}`)) ?? [];

export const yearRange = (osr: OsrDto) => (isNotEmpty(osr.years) ? `w latach ${osr.years[0]}–${osr.years.at(-1)}` : 'w kolejnych latach');
