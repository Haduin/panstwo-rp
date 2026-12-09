import { afterEach, expect, test, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { BudgetScreen } from './budget-screen';
// odpowiedź w kształcie z openapi/openapi.json: wrzesień z przykładu kontraktu, wcześniejsze miesiące dopisane
import budget2026 from './fixtures/budget-2026.json';

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

function renderScreen(response: Response) {
  const fetchMock = vi.fn(async () => response);
  vi.stubGlobal('fetch', fetchMock);
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <BudgetScreen year={2026} />
    </QueryClientProvider>,
  );
  return fetchMock;
}

const tile = (name: string) => within(screen.getByRole('group', { name }));
// kwoty mają twardą spację jako separator tysięcy
const named = (text: string) => (name: string) => name.replace(/\s/g, ' ').includes(text);

test('shows revenue, expenditure and deficit with plan after changes and the latest data month', async () => {
  const fetchMock = renderScreen(Response.json(budget2026));

  expect(await screen.findByText(/Wykonanie częściowe: dane do końca września 2026/)).toBeTruthy();
  expect(String((fetchMock.mock.calls[0] as unknown[])[0])).toBe('/api/budget/2026');

  expect(tile('Dochody').getByText('438,8')).toBeTruthy();
  expect(tile('Dochody').getByText('z 647,2 mld zł planu po zmianach')).toBeTruthy();
  expect(tile('Dochody').getByText('68% planu · dane do końca września')).toBeTruthy();
  expect(tile('Wydatki').getByText('611,0')).toBeTruthy();
  expect(tile('Wydatki').getByText('z 918,9 mld zł planu po zmianach')).toBeTruthy();
  expect(tile('Deficyt').getByText('172,2')).toBeTruthy();
  expect(tile('Deficyt').getByText('z 271,7 mld zł planu po zmianach')).toBeTruthy();

  expect(screen.getByText(/dane historyczne: wkrótce/i)).toBeTruthy();
});

test('every chart has a data table and months without a plan say so instead of showing zero', async () => {
  renderScreen(Response.json(budget2026));

  const toggles = await screen.findAllByRole('button', { name: 'Pokaż dane w tabeli' });
  expect(toggles).toHaveLength(3);
  toggles.forEach((t) => fireEvent.click(t));

  const monthly = within(screen.getByRole('table', { name: /wykonanie narastająco/i }));
  const january = within(monthly.getByRole('row', { name: /styczeń/ }));
  expect(january.getByText('52 100,0')).toBeTruthy();
  expect(january.getAllByText('brak planu w danych')).toHaveLength(2);
  const april = within(monthly.getByRole('row', { name: /kwiecień/ }));
  expect(april.getByText('647 200,0')).toBeTruthy();

  const sources = within(screen.getByRole('table', { name: /dochody według źródeł/i }));
  expect(sources.getByRole('row', { name: named('Podatek od towarów i usług (VAT) 244 086,5 341 500,0') })).toBeTruthy();
  expect(sources.getByRole('row', { name: named('Pozostałe dochody 399,3 brak planu w danych') })).toBeTruthy();

  const divisions = within(screen.getByRole('table', { name: /wydatki według działów/i }));
  expect(divisions.getAllByRole('row')).toHaveLength(1 + 17);
  expect(divisions.getByRole('row', { name: named('753 Obowiązkowe ubezpieczenia społeczne 131 873,5 190 971,7') })).toBeTruthy();
});

test('says there is no budget data yet when the API answers 404', async () => {
  renderScreen(Response.json({ message: 'Brak danych budżetu państwa za rok 2026.' }, { status: 404 }));

  expect(await screen.findByText('Brak danych budżetu za 2026')).toBeTruthy();
});

test('reports an error when the backend fails', async () => {
  renderScreen(new Response('', { status: 500 }));

  expect(await screen.findByText('Nie udało się pobrać danych budżetu')).toBeTruthy();
});
