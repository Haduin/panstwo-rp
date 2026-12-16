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
  vi.useRealTimers();
});

function renderAt(respond: () => Response, url = '/rzad') {
  vi.useFakeTimers({ toFake: ['Date'] });
  vi.setSystemTime(new Date('2026-12-16T12:00:00'));
  const fetchMock = vi.fn(async () => respond());
  vi.stubGlobal('fetch', fetchMock);
  const router = createRouter({ routeTree, history: createMemoryHistory({ initialEntries: [url] }) });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
  return fetchMock;
}

const section = async (name: string) => within(await screen.findByRole('region', { name }));

const rowsOf = (table: HTMLElement) => within(table).getAllByRole('row').slice(1).map((r) => r.textContent);

test('the cabinet today lists each person once from the prime minister, and changes are paged from the latest with their decisions', async () => {
  const fetchMock = renderAt(() => Response.json(ministers));

  expect(await screen.findByRole('heading', { level: 1, name: 'Rada Ministrów' })).toBeTruthy();
  expect(String((fetchMock.mock.calls[0] as unknown[])[0])).toBe('/api/government/ministers');

  const today = await section('Skład dziś');
  const rows = rowsOf(today.getByRole('table', { name: 'Skład Rady Ministrów w dniu 16.12.2026' }));
  expect(rows).toHaveLength(21);
  expect(rows.slice(0, 2)).toEqual([
    'Donald TuskPrezes Rady Ministrów od 13.12.2023',
    'Andrzej DomańskiWiceprezes Rady Ministrów od 19.11.2026Minister Finansów i Gospodarki od 24.07.2025',
  ]);
  expect(today.getByRole('link', { name: 'Donald Tusk' }).getAttribute('href')).toBe('/rzad?person=Donald+Tusk');

  const changes = await section('Zmiany w składzie');
  const table = changes.getByRole('table', { name: 'Zmiany w składzie Rady Ministrów' });
  expect(rowsOf(table)).toHaveLength(25);
  expect(rowsOf(table)[0]).toBe('20.11.2026PowołanieAgnieszka Bartol-SaurelMinister Funduszy i Polityki RegionalnejM.P. 2026 poz. 1168');
  expect(within(table).getAllByRole('link', { name: 'M.P. 2026 poz. 1168' })[0].getAttribute('href')).toBe(
    'https://api.sejm.gov.pl/eli/acts/MP/2026/1168/text.pdf',
  );
  fireEvent.click(changes.getByRole('button', { name: 'Przejdź do strony 2' }));
  expect(rowsOf(changes.getByRole('table'))).toHaveLength(25);
});

test('a day from the address shows the cabinet on that day; the day a new prime minister is appointed belongs to the new cabinet', async () => {
  renderAt(() => Response.json(ministers), '/rzad?day=2023-12-12');
  const before = await section('Skład w dniu 12.12.2023');
  expect(rowsOf(await before.findByRole('table'))[0]).toBe('Mateusz MorawieckiPrezes Rady Ministrów od 27.11.2023');
  cleanup();

  renderAt(() => Response.json(ministers), '/rzad?day=2023-12-13');
  expect(rowsOf(await (await section('Skład w dniu 13.12.2023')).findByRole('table'))[0]).toBe('Donald TuskPrezes Rady Ministrów od 13.12.2023');
});

test('a person from the address shows their offices over time first', async () => {
  renderAt(() => Response.json(ministers), '/rzad?person=Andrzej%20Doma%C5%84ski');
  const person = within(await screen.findByRole('region', { name: 'Andrzej Domański' }));
  expect(rowsOf(person.getByRole('table'))).toEqual([
    'Wiceprezes Rady Ministrów19.11.2026nadal',
    'Minister Finansów i Gospodarki24.07.2025nadal',
    'Minister Finansów13.12.202324.07.2025',
  ]);
});

test('a failed load offers a retry; no decisions yet says so', async () => {
  let calls = 0;
  renderAt(() => (++calls === 1 ? new Response(null, { status: 500 }) : Response.json([])));
  fireEvent.click(await screen.findByRole('button', { name: 'Spróbuj ponownie' }));
  expect(await screen.findByText('Nie pobraliśmy jeszcze postanowień o składzie rządu.')).toBeTruthy();
});
