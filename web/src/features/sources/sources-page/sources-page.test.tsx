import { afterEach, expect, test, vi } from 'vitest';
import { cleanup, render, screen, within } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { SourcesPage } from './sources-page';

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

test('lists every source with its datasets, endpoints and the last fetch', async () => {
  // przykład z kontraktu GET /api/sources: tylko Sejm był pobrany
  vi.stubGlobal('fetch', vi.fn(async () => Response.json([{ source: 'sejm', lastFetchedAt: '2026-12-05T03:12:00Z' }])));
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <SourcesPage />
    </QueryClientProvider>,
  );

  expect(screen.getByRole('heading', { level: 1, name: 'Skąd dane' })).toBeTruthy();
  const sejm = within(screen.getByRole('region', { name: 'API Sejmu' }));
  expect(await sejm.findByText('05.12.2026, 04:12')).toBeTruthy();
  const osr = within(sejm.getByRole('article', { name: 'Ocena skutków regulacji (OSR)' }));
  expect(osr.getByText('https://api.sejm.gov.pl/sejm/term{kadencja}/prints/{nr druku}/{nr druku}.pdf')).toBeTruthy();
  expect(sejm.getByRole('article', { name: 'Głosowania imienne i posłowie' }).id).toBe('glosowania');

  const trezor = within(screen.getByRole('region', { name: 'Trezor API' }));
  expect(trezor.getByText('data niedostępna')).toBeTruthy();
  expect(trezor.getByRole('article', { name: 'Transfery z budżetu państwa' }).id).toBe('transfery');
});
