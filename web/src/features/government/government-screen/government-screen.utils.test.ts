import { expect, test } from 'vitest';
import { currentRows, currentSourceLinks, historyRows } from './government-screen.utils';

const roles = [
  { office: 'Minister Zdrowia', person: 'B', startedOn: '2025-07-24', source: 'MP/2025/690' },
  { office: 'Prezes Rady Ministrów', person: 'A', startedOn: '2023-12-13', source: 'MP/2023/1382' },
  { office: 'Minister Finansów', person: 'C', endedOn: '2025-07-24', source: 'MP/2025/689' },
];

test('current offices put the prime minister first; an appointment before the data says so', () => {
  expect(currentRows(roles).map((r) => r.person)).toEqual(['A', 'B']);
  expect(historyRows(roles)).toEqual([expect.objectContaining({ person: 'C', since: 'przed 2023', until: '24.07.2025' })]);
});

test('decision links of the current cabinet are newest first, by position within a year', () => {
  const links = currentSourceLinks([...roles, { office: 'Minister Energii', person: 'D', source: 'MP/2025/56' }]);
  expect(links.map((l) => l.label)).toEqual([
    'Postanowienie Prezydenta, M.P. 2025 poz. 690',
    'Postanowienie Prezydenta, M.P. 2025 poz. 56',
    'Postanowienie Prezydenta, M.P. 2023 poz. 1382',
  ]);
});
