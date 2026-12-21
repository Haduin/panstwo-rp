import { afterEach, expect, test, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createMemoryHistory, createRouter, RouterProvider } from '@tanstack/react-router';
import { routeTree } from '../../../app/routes';
// odpowiedzi GET /api/votings/10/{posiedzenie}/{nr} z działającego backendu (III czytanie druku 3136; wybór Marszałka)
import voting6763 from '../fixtures/voting-67-63.json';
import voting11 from '../fixtures/voting-1-1.json';

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

function renderAt(path: string, respond: (url: URL) => Response) {
  vi.stubGlobal('fetch', vi.fn(async (input: RequestInfo | URL) => respond(new URL(String(input), 'http://localhost'))));
  const router = createRouter({ routeTree, history: createMemoryHistory({ initialEntries: [path] }) });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
  return router;
}

const section = (name: string) => within(screen.getByRole('region', { name }));

test('a voting shows what it was about, the result, the hall, clubs and votes other than the club majority', async () => {
  renderAt('/glosowania/67/63', () => Response.json(voting6763));

  expect(await screen.findByRole('heading', { level: 1, name: 'Głosowanie nad całością projektu' })).toBeTruthy();
  expect(screen.getByText('Posiedzenie 67 · dzień 3 · głosowanie nr 63 · 22.10.2026, 17:55')).toBeTruthy();
  expect(screen.getByText('zwykła większość głosów (więcej za niż przeciw): potrzeba co najmniej 60 głosów za')).toBeTruthy();
  expect(document.title).toBe('Głosowanie nad całością projektu · głosowanie 63, posiedzenie 67 · Państwo RP');
  expect(screen.getByRole('link', { name: /Rządowy projekt ustawy o zmianie ustawy o podatku akcyzowym/ }).getAttribute('href')).toBe('/ustawy/3136');

  expect(section('Wynik').getByText('377')).toBeTruthy();
  expect(section('Układ sali').getByRole('img', { name: /Układ umowny: 460 posłów/ })).toBeTruthy();
  expect(section('Według klubów').getByRole('row', { name: 'KO 148 1 0 7' })).toBeTruthy();

  const off = within(section('Inaczej niż większość klubu').getByRole('table'));
  expect(off.getAllByRole('row').slice(1).map((r) => r.textContent)).toEqual([
    'Janusz CieszyńskiRozwojPluszaprzeciw',
    'Mariusz KałużnyPiSwstrzymał sięza',
    'Robert DowhanKOprzeciwza',
  ]);
});

test('nominal votes are filtered by club, vote and name from the address and the filters can be cleared', async () => {
  const router = renderAt('/glosowania/67/63?club=RozwojPlus&vote=yes', () => Response.json(voting6763));

  const nominal = within(await screen.findByRole('region', { name: 'Głosy imienne' }));
  expect(await nominal.findByText('Pokazano 1 z 460 posłów')).toBeTruthy();
  expect(nominal.getByRole('row', { name: 'Janusz Cieszyński RozwojPlus za' })).toBeTruthy();

  fireEvent.change(nominal.getByRole('searchbox', { name: 'Poseł' }), { target: { value: 'nikt taki' } });
  expect(await nominal.findByText('Żaden poseł nie pasuje do tych filtrów.')).toBeTruthy();
  expect(router.state.location.search).toEqual({ club: 'RozwojPlus', vote: 'yes', name: 'nikt taki' });

  fireEvent.click(nominal.getByRole('button', { name: 'Wyczyść filtry' }));
  expect(await nominal.findByText('Pokazano 460 z 460 posłów')).toBeTruthy();
});

test('a voting on a list shows options instead of yes and no, and skips the club majority', async () => {
  renderAt('/glosowania/1/1', () => Response.json(voting11));

  expect(await screen.findByRole('heading', { level: 1, name: 'Wybór Marszałka Sejmu RP' })).toBeTruthy();
  const options = within(section('Wynik').getByRole('table', { name: 'Głosy według opcji' }));
  expect(options.getByRole('row', { name: 'HOŁOWNIA SZYMON 265' })).toBeTruthy();
  expect(screen.getByText('bezwzględna większość głosów: potrzeba co najmniej 230 głosów')).toBeTruthy();
  expect(section('Inaczej niż większość klubu').getByText('Nie dotyczy głosowania na liście.')).toBeTruthy();
  expect(screen.getByText('Nie należy do etapu procesu legislacyjnego ustawy.')).toBeTruthy();
});

test('an unknown voting says so and leads back to the list; a server error offers a retry', async () => {
  renderAt('/glosowania/67/999', () => Response.json({ message: 'Nie ma.' }, { status: 404 }));
  expect(await screen.findByRole('heading', { level: 1, name: 'Nie ma głosowania 999 z posiedzenia 67' })).toBeTruthy();
  expect(screen.getByRole('link', { name: 'Wróć do listy głosowań' }).getAttribute('href')).toBe('/glosowania');
  cleanup();

  let calls = 0;
  renderAt('/glosowania/67/63', () => (++calls === 1 ? new Response(null, { status: 500 }) : Response.json(voting6763)));
  fireEvent.click(await screen.findByRole('button', { name: 'Spróbuj ponownie' }));
  expect(await screen.findByRole('heading', { level: 1, name: 'Głosowanie nad całością projektu' })).toBeTruthy();
});
