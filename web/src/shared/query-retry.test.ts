import { expect, test } from 'vitest';
import { ResponseError } from '../api/generated';
import { shouldRetry } from './query-retry';

const responseError = (status: number) => new ResponseError(new Response(null, { status }));

test('client errors from the contract are not retried', () => {
  expect(shouldRetry(0, responseError(404))).toBe(false);
  expect(shouldRetry(0, responseError(400))).toBe(false);
});

test('server and network errors are retried up to three times', () => {
  expect(shouldRetry(0, responseError(500))).toBe(true);
  expect(shouldRetry(2, new TypeError('Failed to fetch'))).toBe(true);
  expect(shouldRetry(3, responseError(503))).toBe(false);
});
