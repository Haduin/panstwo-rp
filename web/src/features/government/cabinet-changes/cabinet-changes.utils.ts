import type { TableColumn } from '@astryxdesign/core/Table';
import type { MinisterRoleDto } from '../../../api/generated';
import type { TableRow } from '../../../shared/table/table.props';
import { decisionLabel } from '../../laws/government-representatives/government-representatives.utils';
import { byOffice, decisionHref, formatDate, newGovernmentDecisions } from '../government.utils';

/** zmian na stronę tabeli */
export const CHANGES_PAGE_SIZE = 25;

export const APPOINTED = 'Powołanie';
export const DISMISSED = 'Odwołanie';
export const NEW_GOVERNMENT = 'Koniec urzędu (nowy rząd)';

type Change = { day: string; eli?: string; kind: string; person: string; offices: string[] };

// numer pozycji w M.P. rośnie w roku, więc porządkuje postanowienia z jednego dnia
const position = (eli?: string) => Number(eli?.split('/').at(-1) ?? 0);

/**
 * Zmiany w składzie z urzędów: powołanie (początek urzędu) i odwołanie (koniec). Koniec zamknięty postanowieniem o powołaniu premiera to nowy rząd, nie odwołanie.
 * Urzędy jednej osoby z jednego postanowienia w jednym wierszu; od najnowszych, w postanowieniu najpierw końce urzędów.
 */
export function changeRows(roles: MinisterRoleDto[]): TableRow[] {
  const newGovernment = newGovernmentDecisions(roles);
  const changes = new Map<string, Change>();
  const add = (change: Omit<Change, 'offices'>, office: string) => {
    const key = [change.day, change.eli, change.kind, change.person].join('|');
    const found = changes.get(key) ?? { ...change, offices: [] };
    changes.set(key, { ...found, offices: [...found.offices, office] });
  };
  for (const r of roles) {
    if (r.startedOn) add({ day: r.startedOn, eli: r.source, kind: APPOINTED, person: r.person }, r.office);
    // bez powołania w danych `source` to postanowienie, które urząd zamyka
    if (r.endedOn)
      add(
        { day: r.endedOn, eli: r.endSource ?? (r.startedOn ? undefined : r.source), kind: r.endSource && newGovernment.has(r.endSource) ? NEW_GOVERNMENT : DISMISSED, person: r.person },
        r.office,
      );
  }
  return [...changes.entries()]
    .sort(
      ([, a], [, b]) =>
        b.day.localeCompare(a.day) ||
        position(b.eli) - position(a.eli) ||
        Number(a.kind === APPOINTED) - Number(b.kind === APPOINTED) ||
        a.person.localeCompare(b.person, 'pl'),
    )
    .map(([id, c]) => ({
      id,
      day: formatDate(c.day),
      kind: c.kind,
      person: c.person,
      offices: c.offices.sort(byOffice).join(', '),
      decision: c.eli ? decisionLabel(c.eli) : 'brak w danych',
      href: c.eli ? decisionHref(c.eli) : '',
    }));
}

/** Kolumny bez `renderCell`: komponent dokłada linki do osoby i postanowienia. */
export const CHANGE_COLUMNS: TableColumn<TableRow>[] = [
  { key: 'day', header: 'Dzień', width: { type: 'pixel', value: 104 } },
  { key: 'kind', header: 'Zmiana', width: { type: 'pixel', value: 128 } },
  { key: 'person', header: 'Osoba', width: { type: 'proportional', value: 2, minWidth: 150 } },
  { key: 'offices', header: 'Urząd', width: { type: 'proportional', value: 3, minWidth: 200 } },
  { key: 'decision', header: 'Postanowienie', width: { type: 'pixel', value: 168 } },
];
