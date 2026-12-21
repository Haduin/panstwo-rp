import { expect, test } from 'vitest';
import ministers from '../fixtures/ministers.json';
import { changeRows, DISMISSED, NEW_GOVERNMENT } from './cabinet-changes.utils';

const roles = [
  { office: 'Prezes Rady Ministrów', person: 'A', startedOn: '2023-12-13', source: 'MP/2023/1382' },
  { office: 'Prezes Rady Ministrów', person: 'B', startedOn: '2023-11-27', endedOn: '2023-12-13', source: 'MP/2023/1287', endSource: 'MP/2023/1382' },
  { office: 'Minister Zdrowia', person: 'C', startedOn: '2023-12-13', endedOn: '2025-07-24', source: 'MP/2023/1383', endSource: 'MP/2025/689' },
  { office: 'Wiceprezes Rady Ministrów', person: 'C', startedOn: '2023-12-13', endedOn: '2025-07-24', source: 'MP/2023/1383', endSource: 'MP/2025/689' },
  { office: 'Minister Sportu', person: 'D', endedOn: '2023-06-21', source: 'MP/2023/600' },
];

test('an end on the day of a new prime minister is a new government, not a dismissal; offices of one decision share a row', () => {
  expect(changeRows(roles).map((r) => [r.day, r.kind, r.person, r.offices, r.decision])).toEqual([
    ['24.07.2025', DISMISSED, 'C', 'Wiceprezes Rady Ministrów, Minister Zdrowia', 'M.P. 2025 poz. 689'],
    ['13.12.2023', 'Powołanie', 'C', 'Wiceprezes Rady Ministrów, Minister Zdrowia', 'M.P. 2023 poz. 1383'],
    ['13.12.2023', NEW_GOVERNMENT, 'B', 'Prezes Rady Ministrów', 'M.P. 2023 poz. 1382'],
    ['13.12.2023', 'Powołanie', 'A', 'Prezes Rady Ministrów', 'M.P. 2023 poz. 1382'],
    ['27.11.2023', 'Powołanie', 'B', 'Prezes Rady Ministrów', 'M.P. 2023 poz. 1287'],
    // powołanie sprzed danych: znamy tylko postanowienie o odwołaniu
    ['21.06.2023', DISMISSED, 'D', 'Minister Sportu', 'M.P. 2023 poz. 600'],
  ]);
  expect(changeRows(roles)[0].href).toBe('https://api.sejm.gov.pl/eli/acts/MP/2025/689/text.pdf');
});

test('every change in the recorded data links to its decision', () => {
  expect(changeRows(ministers).filter((r) => !r.href)).toEqual([]);
});

test('a separate dismissal on the day of a new prime minister stays a dismissal', () => {
  const dismissed = { office: 'Minister Kultury', person: 'E', startedOn: '2023-11-27', endedOn: '2023-12-13', source: 'MP/2023/1288', endSource: 'MP/2023/1381' };
  expect(changeRows([...roles, dismissed]).find((r) => r.person === 'E' && r.kind !== 'Powołanie')?.kind).toBe(DISMISSED);
});
