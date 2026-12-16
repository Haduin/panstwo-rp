import { isNil } from '../../../shared/type-guards/type-guards';

// dzień składu i osoba w adresie; puste nie trafiają do adresu
export type GovernmentSearch = { day?: string; person?: string };

const ISO_DAY = /^\d{4}-\d{2}-\d{2}$/;

export function parseGovernmentSearch(raw: Record<string, unknown>): GovernmentSearch {
  const day = isNil(raw.day) ? '' : String(raw.day);
  const person = isNil(raw.person) ? '' : String(raw.person).trim();
  return { day: ISO_DAY.test(day) && !Number.isNaN(Date.parse(day)) ? day : undefined, person: person || undefined };
}

/** Dzisiejsza data w strefie przeglądarki (ISO); szwedzki zapis daty to RRRR-MM-DD. */
export const today = () => new Date().toLocaleDateString('sv-SE');
