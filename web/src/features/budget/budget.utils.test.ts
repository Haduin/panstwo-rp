import { expect, test } from 'vitest';
import type { BudgetLine } from '../../api/generated';
import { netSources, taxSplit } from './budget.utils';

const line = (code: string, plan: number, executed: number): BudgetLine => ({ code, name: code, amounts: { planAfterChanges: plan, executed } });

// Trezor, Rb-27 I–IX 2026 (mld zł): PIT 156,8 brutto, udziały samorządów 163,9, w budżecie państwa −7,1 przy planie 32,0
const lines = [line('vat', 341.5, 244.1), line('pit', 32.0, 156.8), line('pit_jst_share', 0, -163.9), line('other', 90.0, 70.2)];

test('PIT splits into gross receipts, the local governments’ shares and what is left for the state budget', () => {
  const pit = taxSplit(lines, 'pit');
  expect(pit?.gross).toBe(156.8);
  expect(pit?.shares).toBeCloseTo(163.9);
  expect(pit?.net).toBeCloseTo(-7.1);
  expect(pit?.plan.planAfterChanges).toBe(32.0);
  expect(taxSplit(lines, 'cit')).toBeUndefined();
});

test('net sources replace PIT with what is left after the shares and still add up to the same revenue', () => {
  const net = netSources(lines);
  expect(net.map((l) => l.code)).toEqual(['vat', 'pit', 'other']);
  expect(net[1].amounts.executed).toBeCloseTo(-7.1);
  const sum = (ls: BudgetLine[]) => ls.reduce((s, l) => s + l.amounts.executed, 0);
  expect(sum(net)).toBeCloseTo(sum(lines));
});
