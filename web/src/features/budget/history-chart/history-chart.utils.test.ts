import { expect, test } from 'vitest';
import { planNote, resultInWords } from './history-chart.utils';

test('tooltip plan note says the planned result in words and is empty without a plan', () => {
  expect(planNote(-50e9, resultInWords)).toBe(' (plan: deficyt 50,0)');
  expect(planNote(3.1e9, resultInWords)).toBe(' (plan: nadwyżka 3,1)');
  expect(planNote(undefined, resultInWords)).toBe('');
});
