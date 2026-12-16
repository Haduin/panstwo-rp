import type { TableColumn } from '@astryxdesign/core/Table';
import type { MinisterRoleDto } from '../../../api/generated';
import type { TableRow } from '../../../shared/table/table.props';
import { isNotNil } from '../../../shared/type-guards/type-guards';
import { formatDate } from '../government.utils';

/** Urzędy osoby w Radzie Ministrów, od najnowszych; sprawowany dziś bez dnia końca. */
export function personRows(roles: MinisterRoleDto[]): TableRow[] {
  return [...roles]
    .sort((a, b) => (b.startedOn ?? '').localeCompare(a.startedOn ?? '') || (b.endedOn ?? '9').localeCompare(a.endedOn ?? '9'))
    .map((r) => ({
      id: `${r.office}|${r.startedOn ?? ''}`,
      office: r.office,
      since: r.startedOn ? formatDate(r.startedOn) : 'przed 2023',
      until: r.endedOn ? formatDate(r.endedOn) : 'nadal',
    }));
}

/** Postanowienia, które urzędy osoby otwierają i zamykają. */
export const personSources = (roles: MinisterRoleDto[]) => roles.flatMap((r) => [r.source, r.endSource]).filter(isNotNil);

const DATE = { type: 'pixel', value: 104 } as const;

export const PERSON_COLUMNS: TableColumn<TableRow>[] = [
  { key: 'office', header: 'Urząd', width: { type: 'proportional', value: 3, minWidth: 200 } },
  { key: 'since', header: 'Od', width: DATE },
  { key: 'until', header: 'Do', width: DATE },
];
