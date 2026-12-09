import { instanceOfProjectStatusDto, type ProjectStatusDto } from '../../../api/generated';
import { isNil } from '../../../shared/type-guards/type-guards';
import { TERM } from '../laws.utils';

export const PAGE_SIZE = 20;

// domyślne wartości (zakładka projektów, strona 1) nie trafiają do adresu
export type ListSearch = { kind?: 'law'; status?: ProjectStatusDto; q?: string; page?: number };

export function parseListSearch(raw: Record<string, unknown>): ListSearch {
  const page = Number(raw.page);
  const q = isNil(raw.q) ? '' : String(raw.q).trim();
  return {
    kind: raw.kind === 'law' ? 'law' : undefined,
    status: raw.kind !== 'law' && instanceOfProjectStatusDto(raw.status) ? (raw.status as ProjectStatusDto) : undefined,
    q: q || undefined,
    page: Number.isInteger(page) && page > 1 ? page : undefined,
  };
}

export const processesApiUrl = `https://api.sejm.gov.pl/sejm/term${TERM}/processes?documentType=projekt%20ustawy`;
