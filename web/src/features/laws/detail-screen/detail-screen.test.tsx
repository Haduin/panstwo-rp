import { afterEach, expect, test, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createMemoryHistory, createRouter, RouterProvider } from '@tanstack/react-router';
import { routeTree } from '../../../app/routes';
// odpowiedzi GET /api/processes/10/{nr} z testu backendu na nagraniach API Sejmu i ELI
import law3136 from '../fixtures/process-3136.json';
import project3245 from '../fixtures/process-3245.json';
import project611 from '../fixtures/process-611.json';
// odpowiedź GET /api/votings/10/67/63 z testu backendu (głosowanie nad całością druku 3136)
import voting6763 from '../../votings/fixtures/voting-67-63.json';

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

function stubApi(respond: (url: URL) => Response | Promise<Response>) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL) => respond(new URL(String(input), 'http://localhost')));
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

function renderAt(path: string) {
  const history = createMemoryHistory({ initialEntries: [path] });
  const router = createRouter({ routeTree, history });
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
}

const section = (name: string) => within(screen.getByRole('region', { name }));

test('a published law shows its course, final vote, amended acts, OSR forecast and links', async () => {
  const fetchMock = stubApi((url) => Response.json(url.pathname === '/api/votings/10/67/63' ? voting6763 : law3136));
  renderAt('/ustawy/3136');

  expect(
    await screen.findByRole('heading', {
      level: 1,
      name: 'Ustawa z dnia 22 października 2026 r. o zmianie ustawy o podatku akcyzowym oraz ustawy o świadczeniach opieki zdrowotnej finansowanych ze środków publicznych',
    }),
  ).toBeTruthy();
  expect(String(fetchMock.mock.calls[0][0])).toContain('/api/processes/10/3136');
  expect(screen.getByText(/Czeka na wejście w życie: od 01\.01\.2027/)).toBeTruthy();
  expect(screen.getByText('Dz.U. 2026 poz. 1540, 23.11.2026')).toBeTruthy();
  const representative = screen.getByRole('link', { name: 'Andrzej Domański' });
  expect(representative.closest('p')?.textContent).toBe('Stanowisko Rządu przedstawia Minister Finansów i Gospodarki (Andrzej Domański).');
  expect(representative.getAttribute('href')).toBe('/rzad?person=Andrzej+Doma%C5%84ski');
  expect(screen.getByRole('link', { name: /Strona druku w Sejmie/ }).getAttribute('href')).toBe(
    'https://www.sejm.gov.pl/Sejm10.nsf/PrzebiegProc.xsp?nr=3136',
  );
  expect(screen.getByRole('link', { name: /Tekst w ISAP/ }).getAttribute('href')).toBe(
    'https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id=WDU20260001540',
  );

  // przebieg: lista etapów z datami, powrót do komisji, ogłoszenie jako obecny etap, wejście w życie przed nami
  const course = section('Przebieg prac');
  const steps = course.getAllByRole('listitem');
  expect(steps[0].textContent).toContain('24.09.2026');
  expect(steps[0].textContent).toContain('Projekt wpłynął do Sejmu');
  expect(course.getByText(/powrót do komisji/)).toBeTruthy();
  expect(course.getByText('Senat')).toBeTruthy();
  expect(course.getByText('Prezydent')).toBeTruthy();
  const now = course.getByText('TU JEST TERAZ').closest('li')!;
  expect(now.textContent).toContain('Ogłoszono: Dz.U. 2026 poz. 1540');
  expect(steps.at(-1)!.textContent).toMatch(/01\.01\.2027.*Wejście w życie.*przed nami/);
  expect(course.getByText('Sprawozdanie komisji: druk 3250, sprawozdawca: Dorota Marek')).toBeTruthy();

  const vote = section('Głosowanie nad całością');
  expect(vote.getByText('377')).toBeTruthy();
  expect(vote.getByText('59')).toBeTruthy();
  expect(vote.getByText(/głosowało 437 posłów/)).toBeTruthy();
  // wynik według klubów z głosowania 67/63; klub z dnia głosowania, od najliczniejszego
  const clubs = within(await vote.findByRole('table', { name: 'Głosy według klubów' }));
  expect(clubs.getAllByRole('row')[1].textContent).toBe('KO148107');
  expect(vote.getByRole('button', { name: 'Głosy imienne (460 posłów)' })).toBeTruthy();

  const amended = section('Na co wpływa: zmieniane ustawy');
  const excise = amended.getByRole('link', { name: /Ustawa z dnia 6 grudnia 2008 r\. o podatku akcyzowym/ });
  const exciseItem = within(excise.closest('li')!);
  expect(exciseItem.getByText('01.01.2027')).toBeTruthy();
  expect(exciseItem.getByText(/374 akty wykonawcze · 1 orzeczenie TK/)).toBeTruthy();
  expect(screen.queryByRole('region', { name: 'Akty przywołane' })).toBeNull();

  const osr = section('Wpływ na budżet według rządu (OSR)');
  expect(osr.getByText(/Prognoza rządu z projektu ustawy, nie wykonanie/)).toBeTruthy();
  const income = osr.getByRole('row', { name: /Dochody ogółem/ });
  expect(within(income).getAllByRole('cell').at(-1)!.textContent).toMatch(/^\+18\s000$/);

  expect(section('Co ta ustawa znaczy w praktyce').getByText(/Analiza AI · wkrótce/i)).toBeTruthy();

  // źródło przebiegu: link do procesu w API Sejmu i data pobrania rekordu, bez zapytania o /api/sources
  const name = 'Źródło danych: Procesy legislacyjne';
  fireEvent.click(section('Przebieg prac').getByRole('button', { name }));
  const source = within(await screen.findByRole('dialog', { name }));
  expect(source.getByText(/Rekord pobrany: 05\.12\.2026/)).toBeTruthy();
  expect(source.getByRole('link', { name: /API Sejmu, proces 3136/ }).getAttribute('href')).toBe(
    'https://api.sejm.gov.pl/sejm/term10/processes/3136',
  );
  expect(source.getByRole('link', { name: 'Wszystkie źródła danych' }).getAttribute('href')).toBe('/zrodla#procesy');
  expect(fetchMock.mock.calls.some(([url]) => String(url).includes('/api/sources'))).toBe(false);
});

test('a project without ELI shows its status, where it is now and the cited acts as unconfirmed', async () => {
  stubApi((url) =>
    url.pathname.startsWith('/api/votings/')
      ? Response.json({ message: 'Nie ma głosowania.' }, { status: 404 })
      : Response.json(project3245),
  );
  renderAt('/ustawy/3245');

  expect(await screen.findByRole('heading', { level: 1, name: project3245.process.title })).toBeTruthy();
  expect(screen.getByText(/Status: u Prezydenta/)).toBeTruthy();
  expect(screen.queryByRole('link', { name: /Tekst w ISAP/ })).toBeNull();

  const course = section('Przebieg prac');
  const now = course.getByText('TU JEST TERAZ').closest('li')!;
  expect(now.textContent).toContain('Ustawę przekazano Prezydentowi do podpisu');
  expect(course.getAllByRole('listitem').at(-1)).toBe(now);

  expect(section('Głosowanie nad całością').getByText('437')).toBeTruthy();
  expect(await section('Głosowanie nad całością').findByText(/Głosów imiennych z tego głosowania jeszcze nie pobraliśmy/)).toBeTruthy();

  expect(screen.queryByRole('region', { name: 'Na co wpływa: zmieniane ustawy' })).toBeNull();
  const cited = section('Akty przywołane');
  expect(cited.getByText(/Niepotwierdzone/)).toBeTruthy();
  expect(cited.getByText(/Ustawa z dnia 11 marca 2004 r\. o podatku od towarów i usług/)).toBeTruthy();

  expect(section('Co ten projekt znaczy w praktyce')).toBeTruthy();
});

const votingsOf3136 = (votings: (url: URL) => Response | Promise<Response>) =>
  stubApi((url) => (url.pathname.startsWith('/api/votings/') ? votings(url) : Response.json(law3136)));

test('club results wait for the votes and the nominal list opens with each MP vote', async () => {
  let answer: (r: Response) => void = () => {};
  votingsOf3136(() => new Promise((resolve) => (answer = resolve)));
  renderAt('/ustawy/3136');

  const vote = within(await screen.findByRole('region', { name: 'Głosowanie nad całością' }));
  expect(await vote.findByText('Wczytuję głosy według klubów…')).toBeTruthy();
  answer(Response.json(voting6763));

  fireEvent.click(await vote.findByRole('button', { name: 'Głosy imienne (460 posłów)' }));
  const nominal = within(vote.getByRole('table', { name: 'Głosy imienne' }));
  // 25 na stronę plus nagłówek
  expect(nominal.getAllByRole('row')).toHaveLength(26);
  expect(vote.getByRole('navigation', { name: 'Strony: Głosy imienne' })).toBeTruthy();
  expect(vote.getByRole('link', { name: /^Szczegóły głosowania/ }).getAttribute('href')).toBe('/glosowania/67/63');
});

test('a failed load of votes says so and retries on request', async () => {
  let calls = 0;
  votingsOf3136(() => (++calls === 1 ? new Response(null, { status: 500 }) : Response.json(voting6763)));
  renderAt('/ustawy/3136');

  const alert = within(await screen.findByRole('alert'));
  expect(alert.getByText('Nie udało się wczytać głosów według klubów.')).toBeTruthy();
  fireEvent.click(alert.getByRole('button', { name: 'Spróbuj ponownie' }));
  expect(await screen.findByRole('table', { name: 'Głosy według klubów' })).toBeTruthy();
  expect(calls).toBe(2);
});

test('a voting not imported yet is named as missing, without a table', async () => {
  votingsOf3136(() => Response.json({ message: 'Nie ma głosowania.' }, { status: 404 }));
  renderAt('/ustawy/3136');

  const vote = within(await screen.findByRole('region', { name: 'Głosowanie nad całością' }));
  expect(await vote.findByText('Głosów imiennych z tego głosowania jeszcze nie pobraliśmy.')).toBeTruthy();
  expect(vote.queryByRole('table', { name: 'Głosy według klubów' })).toBeNull();
});

test('an MP bill lists who signed it and who represents the sponsors', async () => {
  stubApi((url) =>
    url.pathname.startsWith('/api/votings/')
      ? Response.json({ message: 'Nie ma głosowania.' }, { status: 404 })
      : Response.json(project611),
  );
  renderAt('/ustawy/611');

  expect(await screen.findByText('Projekt podpisało 110 posłów. Wnioskodawców reprezentuje: Dorota Łoboda, Anna Maria Żukowska.')).toBeTruthy();
  fireEvent.click(screen.getByRole('button', { name: 'Lista podpisanych' }));
  expect(screen.getByText('Aleksandra Karolina Wiśniewska')).toBeTruthy();
  expect(screen.queryByText(/Stanowisko Rządu/)).toBeNull();
});

test.each([
  ['not_government', /projekt nierządowy/],
  ['no_osr', /nie znaleźliśmy oceny skutków regulacji/],
  ['no_table', /bez tabeli kwot/],
])('OSR %s says why there is no table', async (status, reason) => {
  stubApi(() => Response.json({ ...project3245, osr: { status, years: [], rows: [], rawText: null } }));
  renderAt('/ustawy/3245');

  const osr = within(await screen.findByRole('region', { name: 'Wpływ na budżet według rządu (OSR)' }));
  expect(osr.getByText(/OSR niedostępny/).closest('p')!.textContent).toMatch(reason);
  expect(osr.queryByRole('table')).toBeNull();
});

test('an unknown print says it does not exist and leads back to the list', async () => {
  stubApi(() => Response.json({ message: 'Nie ma procesu nr 1 w kadencji 10.' }, { status: 404 }));
  renderAt('/ustawy/1');

  expect(await screen.findByRole('heading', { level: 1, name: 'Nie ma druku 1' })).toBeTruthy();
  expect(screen.getByRole('link', { name: 'Wróć do listy ustaw' })).toBeTruthy();
});
