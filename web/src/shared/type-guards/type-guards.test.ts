import { expect, test } from 'vitest';
import { isEmpty, isNil, isNotEmpty, isNotNil } from './type-guards';

test('isNil and isNotNil treat only null and undefined as missing', () => {
  expect([null, undefined, 0, '', false, []].map(isNil)).toEqual([true, true, false, false, false, false]);
  expect([null, undefined, 0, ''].map(isNotNil)).toEqual([false, false, true, true]);
});

test('isEmpty and isNotEmpty treat an empty array and a missing value as empty', () => {
  expect([[], null, undefined, [0]].map((v) => isEmpty(v))).toEqual([true, true, true, false]);
  expect([[], null, undefined, [0]].map((v) => isNotEmpty(v))).toEqual([false, false, false, true]);
});

test('isNotEmpty narrows an array so its first element is defined', () => {
  const years: number[] = [2026, 2027];
  if (isNotEmpty(years)) {
    const first: number = years[0]; // bez zawężenia typ to number | undefined przy noUncheckedIndexedAccess
    expect(first).toBe(2026);
  }
});
