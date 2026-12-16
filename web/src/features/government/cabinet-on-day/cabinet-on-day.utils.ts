import type { TableColumn } from '@astryxdesign/core/Table';
import type { MinisterRoleDto } from '../../../api/generated';
import type { TableRow } from '../../../shared/table/table.props';
import { byOffice, formatDate, newGovernmentDays } from '../government.utils';

/** Urząd sprawowany w dniu [day] (ISO); dzień odwołania należy już do następcy. */
export const heldOn = (role: MinisterRoleDto, day: string) =>
  (!role.startedOn || role.startedOn <= day) && (!role.endedOn || day < role.endedOn);

/** Pierwszy dzień z pełnym składem: najwcześniejsze powołanie premiera w pobranych postanowieniach (wcześniejszy rząd znamy tylko częściowo). */
export const firstFullDay = (roles: MinisterRoleDto[]): string | undefined => [...newGovernmentDays(roles)].sort()[0];

/** Dzień w granicach [first]..[last] (ISO). */
export const clampDay = (day: string, first: string | undefined, last: string) =>
  first && day < first ? first : day > last ? last : day;

/**
 * Skład w dniu [day]: osoba w jednym wierszu z urzędami w kolejności składu (premier, wicepremierzy, ministrowie).
 * Urzędy i daty powołania w polach `offices` i `since`, po jednym w linii.
 */
export function cabinetRows(roles: MinisterRoleDto[], day: string): TableRow[] {
  const held = roles
    .filter((r) => heldOn(r, day))
    .sort((a, b) => byOffice(a.office, b.office) || a.person.localeCompare(b.person, 'pl'));
  // kolejność osób według ich najwyższego urzędu, bo Map zachowuje kolejność pierwszego wstawienia
  const people = new Map<string, MinisterRoleDto[]>();
  held.forEach((r) => people.set(r.person, [...(people.get(r.person) ?? []), r]));
  return [...people].map(([person, offices]) => ({
    id: person,
    person,
    offices: offices.map((r) => r.office).join('\n'),
    since: offices.map((r) => (r.startedOn ? formatDate(r.startedOn) : 'przed 2023')).join('\n'),
  }));
}

/** Postanowienia, które otwierają urzędy sprawowane w dniu [day]. */
export const cabinetSources = (roles: MinisterRoleDto[], day: string) => roles.filter((r) => heldOn(r, day)).map((r) => r.source);

/** Kolumny bez `renderCell`: komponent dokłada linki i linie urzędów. */
export const CABINET_COLUMNS: TableColumn<TableRow>[] = [
  { key: 'person', header: 'Osoba', width: { type: 'proportional', value: 2, minWidth: 150 } },
  { key: 'offices', header: 'Urząd i dzień powołania', width: { type: 'proportional', value: 3, minWidth: 220 } },
];
