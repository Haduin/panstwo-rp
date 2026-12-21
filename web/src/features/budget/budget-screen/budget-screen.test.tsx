import { afterEach, expect, test, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { BudgetScreen } from './budget-screen';
// odpowiedź w kształcie z openapi/openapi.json: wrzesień z przykładu kontraktu, wcześniejsze miesiące dopisane; PIT, CIT i udziały samorządów z Trezora (Rb-27 I–IX 2026)
import budget2026 from './fixtures/budget-2026.json';
// transfery z Trezora za I–IX 2026 (część odbiorców)
import transfers2026 from './fixtures/transfers-2026.json';
// przykład z kontraktu GET /api/budget/history: 2015 (cały rok) i 2026 do września
import history from './fixtures/history.json';
// arkusz JST szeregów MF (dane.gov.pl 4315, plik z 2026-11-02), od 2014 do II kw. 2026
import jst from '../local-government/fixtures/jst.json';

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

/** Odpowiedzi według adresu; domyślnie budżet, transfery, lata i samorządy z fixtures. */
function renderScreen(
  budget: () => Response,
  transfers: () => Response = () => Response.json(transfers2026),
  years: () => Response = () => Response.json(history),
  localGovernment: () => Response = () => Response.json(jst),
) {
  const fetchMock = vi.fn(async (url: unknown) => {
    const path = String(url);
    if (path.endsWith('/transfers')) return transfers();
    if (path.endsWith('/public-finance/entities/JST')) return localGovernment();
    return path.endsWith('/history') ? years() : budget();
  });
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
  const fetchMock = renderScreen(() => Response.json(budget2026));

  expect(await screen.findByText(/Wykonanie częściowe: dane do końca września 2026/)).toBeTruthy();
  expect(String((fetchMock.mock.calls[0] as unknown[])[0])).toBe('/api/budget/2026');

  expect(tile('Dochody').getByText('438,8')).toBeTruthy();
  expect(tile('Dochody').getByText('z 647,2 mld zł planu po zmianach')).toBeTruthy();
  expect(tile('Dochody').getByText('68% planu · dane do końca września')).toBeTruthy();
  expect(tile('Wydatki').getByText('611,0')).toBeTruthy();
  expect(tile('Wydatki').getByText('z 918,9 mld zł planu po zmianach')).toBeTruthy();
  expect(tile('Deficyt').getByText('172,2')).toBeTruthy();
  expect(tile('Deficyt').getByText('z 271,7 mld zł planu po zmianach')).toBeTruthy();

});

test('every chart has a data table and months without a plan say so instead of showing zero', async () => {
  renderScreen(() => Response.json(budget2026));

  const toggles = await screen.findAllByRole('button', { name: 'Pokaż dane w tabeli' });
  expect(toggles).toHaveLength(6);
  toggles.forEach((t) => fireEvent.click(t));

  const monthly = within(screen.getByRole('table', { name: /wykonanie narastająco/i }));
  const january = within(monthly.getByRole('row', { name: /styczeń/ }));
  expect(january.getByText('52 100,0')).toBeTruthy();
  expect(january.getAllByText('brak planu w danych')).toHaveLength(2);
  const april = within(monthly.getByRole('row', { name: /kwiecień/ }));
  expect(april.getByText('647 200,0')).toBeTruthy();

  const sources = within(screen.getByRole('table', { name: /dochody według tytułów/i }));
  expect(sources.getByRole('row', { name: named('Podatek od towarów i usług (VAT) 244 086,5 341 500,0') })).toBeTruthy();
  expect(sources.getByRole('row', { name: named('Pozostałe dochody 399,3 brak planu w danych') })).toBeTruthy();

  const divisions = within(screen.getByRole('table', { name: /wydatki według działów, mln zł/i }));
  expect(divisions.getAllByRole('row')).toHaveLength(1 + 17);
  expect(divisions.getByRole('row', { name: named('753 Obowiązkowe ubezpieczenia społeczne 131 873,5 190 971,7') })).toBeTruthy();
});

test('says there is no budget data yet when the API answers 404', async () => {
  renderScreen(() => Response.json({ message: 'Brak danych budżetu państwa za rok 2026.' }, { status: 404 }));

  expect(await screen.findByText('Brak danych budżetu za 2026')).toBeTruthy();
});

test('reports an error when the backend fails', async () => {
  renderScreen(() => new Response('', { status: 500 }));

  expect(await screen.findByText('Nie udało się pobrać danych budżetu')).toBeTruthy();
});

test('lists what the state budget pays to funds, NFZ and local governments', async () => {
  const fetchMock = renderScreen(() => Response.json(budget2026));

  expect(await screen.findByRole('heading', { name: 'Komu budżet przekazuje pieniądze' })).toBeTruthy();
  expect(fetchMock.mock.calls.map((c) => String((c as unknown[])[0]))).toContain('/api/budget/2026/transfers');
  expect(screen.getByText(/kasowo, wykonanie narastająco z planu po zmianach, dane do końca września/)).toBeTruthy();

  const section = within(screen.getByRole('region', { name: 'Komu budżet przekazuje pieniądze' }));
  fireEvent.click(section.getByRole('button', { name: 'Pokaż dane w tabeli' }));
  const transfers = within(screen.getByRole('table', { name: /transfery z budżetu państwa/i }));
  expect(transfers.getByRole('columnheader', { name: 'Odbiorca' })).toBeTruthy();
  expect(transfers.getByRole('row', { name: named('Narodowy Fundusz Zdrowia 27 600,0 33 600,0') })).toBeTruthy();
});

test('keeps the rest of the budget when only the transfers fail', async () => {
  renderScreen(() => Response.json(budget2026), () => new Response('', { status: 500 }));

  expect(await screen.findByText('Nie udało się pobrać transferów z budżetu')).toBeTruthy();
  expect(screen.getByRole('heading', { name: 'Wydatki według działów' })).toBeTruthy();
});

test('compares the state budget across years with plan after changes, the year in progress marked as partial', async () => {
  renderScreen(() => Response.json(budget2026));

  const section = within(await screen.findByRole('region', { name: 'Budżet państwa w latach 2015–2026' }));
  expect(section.getByText(/Rok 2026 jest w toku: kwoty narastająco do końca września/)).toBeTruthy();
  expect(section.getByText(/ile trafia do nich w każdym roku, pokazuje sekcja „PIT i CIT w latach”/)).toBeTruthy();

  fireEvent.click(section.getByRole('button', { name: 'Pokaż dane w tabeli' }));
  const table = within(screen.getByRole('table', { name: /budżet państwa w latach 2015–2026/i }));
  expect(table.getByRole('row', { name: named('2015 289,1 286,7 331,7 336,7 −42,6 −50,0 123,1 – −0,9% 452,9 519,7') })).toBeTruthy();
  expect(table.getByRole('row', { name: named('2026 (do września) 438,8 647,2 611,0 918,9 −172,2 −271,7 244,1 – 2,7% 427,5 595,3') })).toBeTruthy();

  const taxes = within(screen.getByRole('region', { name: 'PIT i CIT w latach 2015–2026' }));
  const split = within(taxes.getByRole('table', { name: /PIT i CIT w latach 2015–2026/ }));
  // PIT: wpływy, dla samorządów, budżet państwa; CIT nie ma w przykładzie z kontraktu
  expect(split.getByRole('row', { name: named('2026 (do września) 156,8 163,9 −7,1 – – –') })).toBeTruthy();
  expect(split.getByRole('row', { name: named('2015 – – – – – –') })).toBeTruthy();
});

test('switches the years chart to 2025 prices from CPI and says how the amounts are recalculated', async () => {
  renderScreen(() => Response.json(budget2026));

  const section = within(await screen.findByRole('region', { name: 'Budżet państwa w latach 2015–2026' }));
  expect(section.getByText(/wskaźnikiem cen towarów i usług konsumpcyjnych \(CPI, GUS\)/)).toBeTruthy();
  expect(section.getByText(/Dla 2026 r\. GUS nie podał jeszcze średniej rocznej: bierzemy średnią z I–II kw\./)).toBeTruthy();
  expect(section.queryByText(/Kwoty nie uwzględniają inflacji/)).toBeNull();

  const group = section.getByRole('radiogroup', { name: 'Kwoty na wykresie' });
  expect(within(group).getByRole('radio', { name: 'Nominalnie' }).getAttribute('aria-checked')).toBe('true');
  fireEvent.click(within(group).getByRole('radio', { name: 'W cenach 2025 r.' }));
  expect(within(group).getByRole('radio', { name: 'W cenach 2025 r.' }).getAttribute('aria-checked')).toBe('true');
  expect(section.getByText(/Wykonanie w całym roku, mld zł \(w cenach 2025 r\.\)\. Plan/)).toBeTruthy();
  expect(section.getByRole('button', { name: 'Źródło danych: Inflacja (CPI)' })).toBeTruthy();
});

test('without CPI the years chart stays nominal and says so', async () => {
  const { inflation: _, ...nominal } = history;
  renderScreen(() => Response.json(budget2026), undefined, () => Response.json(nominal));

  const section = within(await screen.findByRole('region', { name: 'Budżet państwa w latach 2015–2026' }));
  expect(section.getByText(/Kwoty nie uwzględniają inflacji/)).toBeTruthy();
  expect(section.queryByRole('radiogroup')).toBeNull();
  expect(section.queryByRole('button', { name: 'Źródło danych: Inflacja (CPI)' })).toBeNull();
});

test('lists spending by division across years, with the rest of expenditure in one row', async () => {
  renderScreen(() => Response.json(budget2026));

  const section = within(await screen.findByRole('region', { name: 'Wydatki według działów w latach 2015–2026' }));
  expect(section.getByText(/działów o największych wydatkach w 2015 r\./)).toBeTruthy();
  const table = within(section.getByRole('table', { name: /wydatki według działów w latach 2015–2026/i }));
  expect(section.getByText(/Rok 2026 jest w toku: kwoty narastająco do końca września/)).toBeTruthy();
  expect(table.getByRole('columnheader', { name: '2026 do wrz' })).toBeTruthy();
  expect(table.getByRole('row', { name: named('753 Obowiązkowe ubezpieczenia społeczne 82,1 131,9') })).toBeTruthy();
  expect(table.getByRole('row', { name: named('Pozostałe działy 249,7 479,2') })).toBeTruthy();
});

test('keeps the current year when only the years comparison fails', async () => {
  renderScreen(() => Response.json(budget2026), undefined, () => new Response('', { status: 500 }));

  expect(await screen.findByText('Nie udało się pobrać budżetu z poprzednich lat')).toBeTruthy();
  expect(screen.getByRole('heading', { name: 'Wydatki według działów' })).toBeTruthy();
});

test('splits PIT and CIT into receipts, the local governments’ shares and what is left for the state budget', async () => {
  renderScreen(() => Response.json(budget2026));

  const section = within(await screen.findByRole('region', { name: 'PIT i CIT: ile trafia do samorządów' }));
  expect(section.getByText(/Reszta może być w trakcie roku ujemna/)).toBeTruthy();
  const table = within(section.getByRole('table', { name: /PIT i CIT: wpływy, udziały samorządów/ }));
  expect(table.getByRole('row', { name: named('Wpływy 156,8 83,3') })).toBeTruthy();
  expect(table.getByRole('row', { name: named('Przekazane samorządom 163,9 20,6') })).toBeTruthy();
  expect(table.getByRole('row', { name: named('Zostaje w budżecie państwa −7,1 62,7') })).toBeTruthy();
  expect(table.getByRole('row', { name: named('Plan budżetu państwa 32,0 80,4') })).toBeTruthy();

  // dochody według tytułów pokazują PIT po odjęciu udziałów, bo do tej kwoty odnosi się plan
  fireEvent.click(screen.getByRole('region', { name: 'Dochody według tytułów' }).querySelector('button') as HTMLElement);
  const sources = within(screen.getByRole('table', { name: /dochody według tytułów/i }));
  expect(sources.getByRole('row', { name: named('Podatek dochodowy od osób fizycznych (PIT) −7 131,1 32 036,8') })).toBeTruthy();
  expect(sources.queryByRole('row', { name: /Udziały samorządów/ })).toBeNull();
});

test('shows local governments together across the same years, the current year by quarters, with revenue by source', async () => {
  renderScreen(() => Response.json(budget2026));

  const section = within(await screen.findByRole('region', { name: 'Samorządy w latach 2015–2026' }));
  expect(section.getByText(/Rok 2026 jest w toku: kwoty narastająco za I–II kw\. 2026/)).toBeTruthy();
  expect(section.getByText(/Tych kwot nie dodajemy do budżetu państwa/)).toBeTruthy();

  fireEvent.click(section.getByRole('button', { name: 'Pokaż dane w tabeli' }));
  const totals = within(section.getByRole('table', { name: /dochody, wydatki i wynik/ }));
  expect(totals.getByRole('row', { name: named('2015 199,0 196,4 157,8 38,6 +2,6') })).toBeTruthy();
  expect(totals.getByRole('row', { name: named('I–II kw. 2026 267,0 221,4 194,2 27,2 +45,6') })).toBeTruthy();

  const sources = within(section.getByRole('table', { name: /Dochody samorządów według źródeł/ }));
  expect(sources.getByRole('row', { name: named('2015 199,0 38,1 7,1 58,3 51,3 44,2') })).toBeTruthy();
  expect(sources.getByRole('row', { name: named('I–II kw. 2026 267,0 118,9 13,7 65,4 30,9 38,1') })).toBeTruthy();

  const link = within(screen.getByRole('region', { name: 'PIT i CIT w latach 2015–2026' })).getByRole('link', { name: '„Samorządy w latach”' });
  expect(link.getAttribute('href')).toBe('#budget-local-government');
});

test('keeps the state budget when local government data fail', async () => {
  renderScreen(() => Response.json(budget2026), undefined, undefined, () => new Response('', { status: 500 }));
  expect(await screen.findByText('Nie udało się pobrać finansów samorządów')).toBeTruthy();
  expect(screen.getByRole('region', { name: 'Budżet państwa w latach 2015–2026' })).toBeTruthy();
});

test('says nothing about local governments and links nowhere when their data are not imported yet', async () => {
  let answered!: () => void;
  const jstDone = new Promise<void>((resolve) => (answered = resolve));
  renderScreen(() => Response.json(budget2026), undefined, undefined, () => {
    setTimeout(answered);
    return Response.json({ message: 'Brak szeregów MF dla podmiotu JST.' }, { status: 404 });
  });
  await jstDone;

  const taxes = within(await screen.findByRole('region', { name: 'PIT i CIT w latach 2015–2026' }));
  expect(taxes.queryByRole('link', { name: '„Samorządy w latach”' })).toBeNull();
  expect(screen.queryByRole('region', { name: /Samorządy/ })).toBeNull();
  expect(screen.queryByText('Nie udało się pobrać finansów samorządów')).toBeNull();
});

test('shows local governments from their first year when the state budget years fail', async () => {
  renderScreen(() => Response.json(budget2026), undefined, () => new Response('', { status: 500 }));
  // bez historii budżetu państwa zakres to wszystkie lata arkusza (fixture od 2014)
  expect(await screen.findByRole('region', { name: 'Samorządy w latach 2014–2026' })).toBeTruthy();
});
