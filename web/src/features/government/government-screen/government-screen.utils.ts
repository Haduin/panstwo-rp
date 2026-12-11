import type { MinisterRoleDto } from '../../../api/generated';
import type { TableColumn } from '@astryxdesign/core/Table';
import type { SourceLink } from '../../../shared/source-info/source-info.props';
import type { TableRow } from '../../../shared/table/table.props';
import { decisionLabel } from '../../laws/government-representatives/government-representatives.utils';
import { formatDate } from '../../laws/laws.utils';

/** urzędów wcześniejszych na stronę tabeli */
export const HISTORY_PAGE_SIZE = 25;

const PRIME_MINISTER = 'Prezes Rady Ministrów';
const DEPUTY_PRIME_MINISTER = 'Wiceprezes Rady Ministrów';
/** powołanie sprzed zakresu danych: postanowienia pobieramy od 2023 r. */
const BEFORE_DATA = 'przed 2023';

const rank = (office: string) => (office === PRIME_MINISTER ? 0 : office === DEPUTY_PRIME_MINISTER ? 1 : 2);
const since = (role: MinisterRoleDto) => (role.startedOn ? formatDate(role.startedOn) : BEFORE_DATA);
const rowId = (role: MinisterRoleDto) => `${role.office}|${role.person}|${role.startedOn ?? ''}|${role.endedOn ?? ''}`;

// data w całości (dd.mm.rrrr); na wąskim ekranie tabela przewija się w bok zamiast ją ucinać
const DATE = { type: 'pixel', value: 104 } as const;

export const CURRENT_COLUMNS: TableColumn<TableRow>[] = [
  { key: 'office', header: 'Urząd', width: { type: 'proportional', value: 3, minWidth: 200 } },
  { key: 'person', header: 'Osoba', width: { type: 'proportional', value: 2, minWidth: 150 } },
  { key: 'since', header: 'Od', width: DATE },
];

export const HISTORY_COLUMNS: TableColumn<TableRow>[] = [...CURRENT_COLUMNS, { key: 'until', header: 'Do', width: DATE }];

/** Urzędy sprawowane dziś jak w składzie rządu: premier, wicepremierzy, potem pozostałe urzędy alfabetycznie. Osoba może mieć kilka wierszy. */
export const currentRows = (roles: MinisterRoleDto[]): TableRow[] =>
  roles
    .filter((r) => !r.endedOn)
    .sort((a, b) => rank(a.office) - rank(b.office) || a.office.localeCompare(b.office, 'pl') || a.person.localeCompare(b.person, 'pl'))
    .map((r) => ({ id: rowId(r), office: r.office, person: r.person, since: since(r) }));

/** Urzędy zakończone, w kolejności z API (od ostatnio zakończonych). */
export const historyRows = (roles: MinisterRoleDto[]): TableRow[] =>
  roles
    .filter((r) => r.endedOn)
    .map((r) => ({ id: rowId(r), office: r.office, person: r.person, since: since(r), until: formatDate(r.endedOn!) }));

/** Postanowienia Prezydenta, z których pochodzi dzisiejszy skład, od najnowszego. */
export const currentSourceLinks = (roles: MinisterRoleDto[]): SourceLink[] =>
  [...new Set(roles.filter((r) => !r.endedOn).map((r) => r.source))]
    .sort((a, b) => b.localeCompare(a, 'pl', { numeric: true }))
    .map((eli) => ({ label: `Postanowienie Prezydenta, ${decisionLabel(eli)}`, href: `https://api.sejm.gov.pl/eli/acts/${eli}/text.pdf` }));
