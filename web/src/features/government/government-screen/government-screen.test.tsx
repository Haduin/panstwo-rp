import { afterEach, expect, test, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createMemoryHistory, createRouter, RouterProvider } from '@tanstack/react-router';
import { routeTree } from '../../../app/routes';
// odpowiedź GET /api/government/ministers z lokalnej bazy po imporcie postanowień do 2026-11
import ministers from '../fixtures/ministers.json';

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

function renderAt(respond: () => Response) {
  const fetchMock = vi.fn(async () => respond());
  vi.stubGlobal('fetch', fetchMock);
  const router = createRouter({ routeTree, history: createMemoryHistory({ initialEntries: ['/rzad'] }) });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
  return fetchMock;
}

const section = (name: string) => within(screen.getByRole('region', { name }));

test('the current cabinet starts with the prime minister and deputies, earlier offices are paged from the latest', async () => {
  const fetchMock = renderAt(() => Response.json(ministers));

  expect(await screen.findByRole('heading', { level: 1, name: 'Rada Ministrów' })).toBeTruthy();
  expect(String((fetchMock.mock.calls[0] as unknown[])[0])).toBe('/api/government/ministers');

  const current = within(await screen.findByRole('table', { name: 'Skład Rady Ministrów dziś' }));
  const rows = current.getAllByRole('row').slice(1).map((r) => r.textContent);
  expect(rows).toHaveLength(26);
  expect(rows.slice(0, 5)).toEqual([
    'Prezes Rady MinistrówDonald Tusk13.12.2023',
    'Wiceprezes Rady MinistrówAndrzej Domański19.11.2026',
    'Wiceprezes Rady MinistrówKrzysztof Gawkowski13.12.2023',
    'Wiceprezes Rady MinistrówRadosław Sikorski24.07.2025',
    'Wiceprezes Rady MinistrówWładysław Kosiniak-Kamysz13.12.2023',
  ]);
  expect(current.getByRole('row', { name: 'Minister Finansów i Gospodarki Andrzej Domański 24.07.2025' })).toBeTruthy();

  const earlier = section('Wcześniej');
  expect(within(earlier.getByRole('table', { name: 'Urzędy sprawowane wcześniej' })).getAllByRole('row')).toHaveLength(26);
  fireEvent.click(earlier.getByRole('button', { name: 'Przejdź do strony 3' }));
  // 70 zakończonych urzędów: na 3. stronie 20 ostatnich
  expect(within(earlier.getByRole('table')).getAllByRole('row')).toHaveLength(21);
});

test('a failed load offers a retry; no decisions yet says so', async () => {
  let calls = 0;
  renderAt(() => (++calls === 1 ? new Response(null, { status: 500 }) : Response.json([])));
  fireEvent.click(await screen.findByRole('button', { name: 'Spróbuj ponownie' }));
  expect(await screen.findByText('Nie pobraliśmy jeszcze postanowień o składzie rządu.')).toBeTruthy();
});
