import { expect, test } from 'vitest';
import { parseGovernmentSearch } from './government-screen.utils';

test('only a well-formed day and a non-empty person reach the address', () => {
  expect(parseGovernmentSearch({ day: '2025-07-24', person: ' Andrzej Domański ' })).toEqual({ day: '2025-07-24', person: 'Andrzej Domański' });
  expect(parseGovernmentSearch({ day: '24.07.2025', person: '' })).toEqual({ day: undefined, person: undefined });
  expect(parseGovernmentSearch({ day: '2025-13-45' })).toEqual({ day: undefined, person: undefined });
});
