import { afterEach, expect, test, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createMemoryHistory, createRouter, RouterProvider } from '@tanstack/react-router';
import { routeTree } from '../../../app/routes';
// odpowiedź GET /api/votings/10?pageSize=20 z działającego backendu: najnowsze głosowania 71. posiedzenia
import page1 from '../fixtures/votings-page-1.json';

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

function renderAt(path: string, respond: (url: URL) => Response) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL) => respond(new URL(String(input), 'http://localhost')));
  vi.stubGlobal('fetch', fetchMock);
  const router = createRouter({ routeTree, history: createMemoryHistory({ initialEntries: [path] }) });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
  return fetchMock;
}

test('votings are grouped by sitting day, newest first, with the result and a link to each voting', async () => {
  const items = page1.items.map((v, i) => (i === 1 ? { ...v, legislative: true } : v));
  renderAt('/glosowania', () => Response.json({ ...page1, items }));

  expect(await screen.findByRole('heading', { level: 3, name: 'Posiedzenie 71, dzień 1 · 04.12.2026' })).toBeTruthy();
  expect(screen.getByText('Wyniki 1–20 z 5684 · od najnowszych')).toBeTruthy();
  const rows = screen.getAllByRole('listitem').filter((li) => li.classList.contains('voting-row'));
  expect(rows).toHaveLength(20);
  const first = within(rows[0]);
  expect(first.getByText('nr 145')).toBeTruthy();
  const link = first.getByRole('link');
  expect(link.getAttribute('href')).toBe('/glosowania/71/145');
  expect(link.textContent).toMatch(/, głosowanie nr 145, posiedzenie 71$/);
  expect(first.getByText(/^za \d+ · przeciw \d+ · wstrzymało się \d+$/)).toBeTruthy();
  expect(first.queryByText('ustawowe')).toBeNull();
  expect(within(rows[1]).getByText('ustawowe')).toBeTruthy();
});

test('the legislative filter and the search go to the address and to the API', async () => {
  const fetchMock = renderAt('/glosowania?q=akcyza', () => Response.json({ ...page1, items: [], total: 0 }));

  expect(await screen.findByText(/Nie ma głosowań spełniających te warunki/)).toBeTruthy();
  fireEvent.click(screen.getByRole('checkbox', { name: /Tylko głosowania ustawowe/ }));
  await vi.waitFor(() => {
    const url = new URL(String(fetchMock.mock.calls.at(-1)![0]), 'http://localhost');
    expect(url.pathname).toBe('/api/votings/10');
    expect(Object.fromEntries(url.searchParams)).toEqual({ q: 'akcyza', legislative: 'true', page: '1', pageSize: '20' });
  });

  fireEvent.click(screen.getByRole('button', { name: 'Wyczyść filtry' }));
  await vi.waitFor(() =>
    expect(new URL(String(fetchMock.mock.calls.at(-1)![0]), 'http://localhost').search).toBe('?page=1&pageSize=20'),
  );
});

test('a failed list load offers a retry', async () => {
  let calls = 0;
  renderAt('/glosowania', () => (++calls === 1 ? new Response(null, { status: 500 }) : Response.json(page1)));

  fireEvent.click(await screen.findByRole('button', { name: 'Spróbuj ponownie' }));
  expect(await screen.findByText('Wyniki 1–20 z 5684 · od najnowszych')).toBeTruthy();
});
