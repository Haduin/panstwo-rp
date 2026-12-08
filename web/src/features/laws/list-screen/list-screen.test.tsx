import { afterEach, expect, test, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createMemoryHistory, createRouter, RouterProvider } from '@tanstack/react-router';
import { routeTree } from '../../../app/routes';
import detail3136 from '../fixtures/process-3136.json';

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

// przykład „druk 3136” z openapi/openapi.json (GET /api/processes, 200)
const law3136 = {
  term: 10,
  number: '3136',
  title:
    'Rządowy projekt ustawy o zmianie ustawy o podatku akcyzowym oraz ustawy o świadczeniach opieki zdrowotnej finansowanych ze środków publicznych',
  proposer: 'government',
  kind: 'law',
  lawLabel: 'awaiting_entry_into_force',
  receivedOn: '2026-09-24',
  passedOn: '2026-10-22',
  signedOn: '2026-11-18',
  fetchedAt: '2026-12-05T03:12:00Z',
};
// ten sam kształt jako projekt ustawy ze statusem
const project3245 = {
  ...law3136,
  number: '3245',
  title: 'Rządowy projekt ustawy o zmianie ustawy o podatku od towarów i usług',
  kind: 'project',
  status: 'with_president',
  lawLabel: undefined,
  receivedOn: '2026-10-14',
  passedOn: '2026-11-20',
  signedOn: null,
};

const page = (items: object[], total = items.length, pageNo = 1) => ({ items, total, page: pageNo, pageSize: 20 });

function stubApi(respond: (url: URL) => Response) {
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
  return router;
}

const lastQuery = (fetchMock: ReturnType<typeof stubApi>) =>
  new URL(String(fetchMock.mock.calls.at(-1)![0]), 'http://localhost').searchParams;

test('projects tab lists projects with print number, proposer, dates and status', async () => {
  const fetchMock = stubApi(() => Response.json(page([project3245], 213)));
  renderAt('/');

  const link = await screen.findByRole('link', { name: project3245.title });
  const record = within(link.closest('li')!);
  expect(record.getByText('druk 3245')).toBeTruthy();
  expect(record.getByText('projekt rządowy')).toBeTruthy();
  expect(record.getByText(/wpłynął 14\.10\.2026/)).toBeTruthy();
  expect(record.getByText(/uchwalony 20\.11\.2026/)).toBeTruthy();
  expect(record.getByText('u Prezydenta')).toBeTruthy();
  expect(screen.getByText(/Wyniki 1–1 z 213/)).toBeTruthy();
  expect(lastQuery(fetchMock).get('kind')).toBe('project');
});

test('laws tab lists signed laws without a project status', async () => {
  const fetchMock = stubApi(() => Response.json(page([law3136])));
  renderAt('/');

  fireEvent.click(await screen.findByRole('tab', { name: 'Ustawy' }));

  const link = await screen.findByRole('link', { name: law3136.title });
  const record = within(link.closest('li')!);
  expect(record.getByText(/podpisana 18\.11\.2026/)).toBeTruthy();
  expect(record.getByText('◷ czeka na wejście w życie')).toBeTruthy();
  expect(record.queryByText(/Status/)).toBeNull();
  expect(lastQuery(fetchMock).get('kind')).toBe('law');
});

test('status filter and title search are sent to the API and kept in the address', async () => {
  const fetchMock = stubApi(() => Response.json(page([project3245])));
  const router = renderAt('/');
  await screen.findByRole('link', { name: project3245.title });

  fireEvent.click(screen.getByRole('radio', { name: 'weto' }));
  await vi.waitFor(() => expect(lastQuery(fetchMock).get('status')).toBe('vetoed'));

  fireEvent.change(screen.getByRole('searchbox', { name: 'Szukaj w tytułach' }), { target: { value: 'akcyza' } });
  fireEvent.submit(screen.getByRole('search'));
  await vi.waitFor(() => expect(lastQuery(fetchMock).get('q')).toBe('akcyza'));

  expect(router.state.location.search).toEqual({ status: 'vetoed', q: 'akcyza' });
});

test('filters from the address are applied on entry', async () => {
  const fetchMock = stubApi(() => Response.json(page([law3136])));
  renderAt('/?kind=law&q=akcyz&page=2');

  await screen.findByRole('link', { name: law3136.title });
  const query = lastQuery(fetchMock);
  expect([query.get('kind'), query.get('q'), query.get('page')]).toEqual(['law', 'akcyz', '2']);
  expect(screen.getByRole('tab', { name: 'Ustawy' }).getAttribute('aria-selected')).toBe('true');
});

test('clicking a record opens its details screen', async () => {
  stubApi((url) => (url.pathname === '/api/processes' ? Response.json(page([law3136])) : Response.json(detail3136)));
  renderAt('/?kind=law');

  fireEvent.click(await screen.findByRole('link', { name: law3136.title }));

  expect(await screen.findByRole('heading', { level: 1, name: detail3136.publication.title })).toBeTruthy();
});

test('empty result says what was searched and offers to clear filters', async () => {
  stubApi(() => Response.json(page([])));
  const router = renderAt('/?q=akcyzaa&status=vetoed');

  expect(await screen.findByText('Brak wyników')).toBeTruthy();
  expect(screen.getByText(/„akcyzaa”/)).toBeTruthy();

  fireEvent.click(screen.getByRole('button', { name: 'Wyczyść filtry' }));
  await vi.waitFor(() => expect(router.state.location.search).toEqual({}));
});

test('shows an error with a retry when the API fails', async () => {
  let fail = true;
  stubApi(() => (fail ? Response.json({ message: 'boom' }, { status: 500 }) : Response.json(page([project3245]))));
  renderAt('/');

  expect(await screen.findByText('Błąd pobierania')).toBeTruthy();
  fail = false;
  fireEvent.click(screen.getByRole('button', { name: 'Spróbuj ponownie' }));
  expect(await screen.findByRole('link', { name: project3245.title })).toBeTruthy();
});

test('shows a loading state while the list is fetched', async () => {
  stubApi(() => new Promise<Response>(() => {}) as unknown as Response);
  renderAt('/');

  expect(await screen.findByText('Wczytywanie listy…')).toBeTruthy();
});
