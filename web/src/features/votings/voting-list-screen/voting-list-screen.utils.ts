import type { VotingSummaryDto } from '../../../api/generated';
import { isNil } from '../../../shared/type-guards/type-guards';
import { TERM } from '../../../shared/poc-term';
import { formatDay } from '../votings.utils';

export const PAGE_SIZE = 20;

// domyślne wartości (wszystkie głosowania, strona 1) nie trafiają do adresu
export type VotingListSearch = { sitting?: number; legislative?: true; q?: string; page?: number };

const positive = (value: unknown) => {
  const n = Number(value);
  return Number.isInteger(n) && n > 0 ? n : undefined;
};

export function parseVotingListSearch(raw: Record<string, unknown>): VotingListSearch {
  const q = isNil(raw.q) ? '' : String(raw.q).trim();
  const page = positive(raw.page);
  return {
    sitting: positive(raw.sitting),
    legislative: raw.legislative === true || raw.legislative === 'true' ? true : undefined,
    q: q || undefined,
    page: page && page > 1 ? page : undefined,
  };
}

export interface VotingDay {
  key: string;
  heading: string;
  items: VotingSummaryDto[];
}

/** Kolejne głosowania z tego samego dnia posiedzenia pod jednym nagłówkiem, w kolejności z API (od najnowszych). */
export function groupByDay(items: VotingSummaryDto[]): VotingDay[] {
  const days: VotingDay[] = [];
  for (const v of items) {
    const key = `${v.sitting}-${v.sittingDay}`;
    const last = days.at(-1);
    if (last?.key === key) last.items.push(v);
    else days.push({ key, heading: `Posiedzenie ${v.sitting}, dzień ${v.sittingDay} · ${formatDay(v.votedAt)}`, items: [v] });
  }
  return days;
}

export const votingsApiUrl = `https://api.sejm.gov.pl/sejm/term${TERM}/votings`;
