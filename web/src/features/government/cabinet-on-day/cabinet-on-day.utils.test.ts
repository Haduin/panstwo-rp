import { expect, test } from 'vitest';
import ministers from '../fixtures/ministers.json';
import { cabinetRows, clampDay, firstFullDay } from './cabinet-on-day.utils';

test('one row per person, the prime minister and deputies first, each office with its own appointment day', () => {
  const rows = cabinetRows(ministers, '2026-12-10');
  expect(rows).toHaveLength(21);
  expect(rows.slice(0, 3).map((r) => r.person)).toEqual(['Donald Tusk', 'Andrzej Domański', 'Krzysztof Gawkowski']);
  expect(rows[1]).toMatchObject({ offices: 'Wiceprezes Rady Ministrów\nMinister Finansów i Gospodarki', since: '19.11.2026\n24.07.2025' });
});

test('on the day of a dismissal the office already belongs to the successor; the previous government is complete from its prime minister on', () => {
  // 13.12.2023: powołanie Donalda Tuska kończy rząd Mateusza Morawieckiego
  expect(cabinetRows(ministers, '2023-12-12')[0]).toMatchObject({ person: 'Mateusz Morawiecki', offices: 'Prezes Rady Ministrów' });
  expect(cabinetRows(ministers, '2023-12-13')[0]).toMatchObject({ person: 'Donald Tusk', since: '13.12.2023' });
  expect(firstFullDay(ministers)).toBe('2023-11-27');
  expect(clampDay('2023-01-01', '2023-11-27', '2026-12-16')).toBe('2023-11-27');
  expect(clampDay('2030-01-01', '2023-11-27', '2026-12-16')).toBe('2026-12-16');
});
