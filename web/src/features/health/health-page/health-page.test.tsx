import { afterEach, expect, test, vi } from 'vitest';
import { cleanup, render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { HealthPage } from './health-page';

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <HealthPage />
    </QueryClientProvider>,
  );
}

test('shows app and database state from the health endpoint', async () => {
  // przykład z openapi/openapi.json (odpowiedź 200)
  const fetchMock = vi.fn(async () => Response.json({ status: 'ok', database: 'up' }));
  vi.stubGlobal('fetch', fetchMock);

  renderPage();

  expect(await screen.findByText('Aplikacja: działa')).toBeTruthy();
  expect(screen.getByText('Baza danych: dostępna')).toBeTruthy();
  expect(String((fetchMock.mock.calls[0] as unknown[])[0])).toBe('/api/health');
});

test('shows the database as down when the backend returns 503', async () => {
  // przykład z openapi/openapi.json (odpowiedź 503)
  vi.stubGlobal('fetch', vi.fn(async () => Response.json({ status: 'degraded', database: 'down' }, { status: 503 })));

  renderPage();

  expect(await screen.findByText('Baza danych: niedostępna')).toBeTruthy();
});
