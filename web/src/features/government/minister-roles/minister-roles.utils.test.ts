import { expect, test } from 'vitest';
import ministers from '../fixtures/ministers.json';
import { personRows, personSources } from './minister-roles.utils';

test('offices of one person from the latest, the current one without an end day', () => {
  const roles = ministers.filter((r) => r.person === 'Andrzej Domański');
  expect(personRows(roles).map((r) => [r.office, r.since, r.until])).toEqual([
    ['Wiceprezes Rady Ministrów', '19.11.2026', 'nadal'],
    ['Minister Finansów i Gospodarki', '24.07.2025', 'nadal'],
    ['Minister Finansów', '13.12.2023', '24.07.2025'],
  ]);
  expect(new Set(personSources(roles))).toEqual(new Set(['MP/2026/1165', 'MP/2025/690', 'MP/2023/1383', 'MP/2025/689']));
});
