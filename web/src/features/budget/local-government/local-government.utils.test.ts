import { expect, test } from 'vitest';
import type { PublicFinanceEntity } from '../../../api/generated';
// arkusz JST z nagranego pliku MF (dane.gov.pl 4315, 2026-11-02), kwartały od 2014 do II kw. 2026
import jst from './fixtures/jst.json';
import { localGovernmentYears, quarterLabel, structureRow, totalsRow } from './local-government.utils';

const years = localGovernmentYears(jst as PublicFinanceEntity, 2015);

test('closed years sum four quarters and the current year is cumulative with its quarters in the label', () => {
  expect(years.map((y) => y.year)).toEqual([2015, 2016, 2017, 2018, 2019, 2020, 2021, 2022, 2023, 2024, 2025, 2026]);
  expect(years.at(-1)?.quarters).toBe(2);
  expect(quarterLabel(years.at(-1)!)).toBe('I–II kw. 2026');
  expect(quarterLabel({ year: 2026, quarters: 1 })).toBe('I kw. 2026');
  expect(quarterLabel({ year: 2026, quarters: 3 })).toBe('I–III kw. 2026');
  expect(quarterLabel(years[0])).toBe('2015');
  // I + II kw. 2026 z arkusza: 148,95 + 118,09 mld zł
  expect(totalsRow(years.at(-1)!)).toMatchObject({ year: 'I–II kw. 2026', revenue: '267,0', result: '+45,6' });
});

test('revenue parts add up to total revenue in every year', () => {
  for (const y of years) {
    const parts = (y.ownRevenue ?? 0) + (y.subsidy ?? 0) + (y.grants ?? 0);
    expect(Math.abs(parts - y.revenue!), String(y.year)).toBeLessThan(1e6);
    expect(Math.abs(y.revenue! - y.expenditure! - y.result!), String(y.year)).toBeLessThan(1e6);
  }
});

test('a missing item shows a dash instead of zero', () => {
  const onlyRevenue = { ...jst, rows: jst.rows.filter((r) => r.item === 'Dochody ogółem') } as PublicFinanceEntity;
  const row = structureRow(localGovernmentYears(onlyRevenue, 2025)[0]);
  expect(row).toMatchObject({ year: '2025', pit: '–', otherOwn: '–', grants: '–' });
});

test('an item MF has not published for every quarter of the year shows a dash, not a partial sum', () => {
  // „Dotacje celowe” bez II kw. 2026: dotacje razem obejmowałyby jeden kwartał przy dwóch kwartałach dochodów
  const late = {
    ...jst,
    rows: jst.rows.map((r) =>
      r.item === 'Dotacje celowe' ? { ...r, values: r.values.filter((v) => !(v.year === 2026 && v.quarter === 2)) } : r,
    ),
  } as PublicFinanceEntity;
  const current = localGovernmentYears(late, 2025);
  expect(structureRow(current[1])).toMatchObject({ year: 'I–II kw. 2026', revenue: '267,0', grants: '–', subsidy: '30,9' });
  expect(structureRow(current[0])).toMatchObject({ year: '2025', grants: '98,0' });
});
