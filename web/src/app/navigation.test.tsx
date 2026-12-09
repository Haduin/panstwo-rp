import { afterEach, expect, test, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createMemoryHistory, createRouter, RouterProvider } from '@tanstack/react-router';
import { routeTree } from './routes';

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
  localStorage.clear();
});

function renderAt(path: string) {
  const router = createRouter({ routeTree, history: createMemoryHistory({ initialEntries: [path] }) });
  // lista i ekran budżetu pytają API; tu wystarczy pusta strona wyników i 404 z kontraktu dla budżetu
  vi.stubGlobal(
    'fetch',
    vi.fn(async (input: RequestInfo | URL) =>
      String(input).includes('/api/budget/')
        ? Response.json({ message: 'Brak danych.' }, { status: 404 })
        : Response.json({ items: [], total: 0, page: 1, pageSize: 20 }),
    ),
  );
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
}

const listHeading = () => screen.findByRole('heading', { level: 1, name: 'Ustawy i projekty ustaw 10. kadencji Sejmu' });
const mainNav = () => within(screen.getByRole('navigation', { name: 'Główna' }));

test('main navigation switches between the list, the budget and the sources screen', async () => {
  renderAt('/');
  expect(await listHeading()).toBeTruthy();
  expect(mainNav().getByRole('link', { name: 'Ustawy' }).getAttribute('aria-current')).toBe('page');

  fireEvent.click(mainNav().getByRole('link', { name: 'Budżet 2026' }));
  expect(await screen.findByRole('heading', { level: 1, name: 'Budżet państwa 2026' })).toBeTruthy();
  expect(mainNav().getByRole('link', { name: 'Budżet 2026' }).getAttribute('aria-current')).toBe('page');

  fireEvent.click(mainNav().getByRole('link', { name: 'Skąd dane' }));
  expect(await screen.findByRole('heading', { level: 1, name: 'Skąd dane' })).toBeTruthy();
  expect(mainNav().getByRole('link', { name: 'Skąd dane' }).getAttribute('aria-current')).toBe('page');

  fireEvent.click(mainNav().getByRole('link', { name: 'Ustawy' }));
  expect(await listHeading()).toBeTruthy();
});

test('details screen of a print leads back to the list through the breadcrumb', async () => {
  renderAt('/ustawy/3136');
  expect(await screen.findByText('druk 3136')).toBeTruthy();
  // szczegóły należą do sekcji „Ustawy”
  expect(mainNav().getByRole('link', { name: 'Ustawy' }).getAttribute('aria-current')).toBe('page');

  const breadcrumb = within(screen.getByRole('navigation', { name: 'Okruszki' }));
  fireEvent.click(breadcrumb.getByRole('link', { name: 'Ustawy' }));
  expect(await listHeading()).toBeTruthy();
});

test('dark mode toggle switches the theme and remembers the choice after reload', async () => {
  renderAt('/');
  const toggle = await screen.findByRole('button', { name: 'Tryb ciemny' });
  // bez zapisanego wyboru motyw idzie za systemem (w jsdom: jasny)
  expect(toggle.getAttribute('aria-pressed')).toBe('false');

  fireEvent.click(toggle);
  expect(toggle.getAttribute('aria-pressed')).toBe('true');
  expect(localStorage.getItem('prp-color-mode')).toBe('dark');

  cleanup();
  renderAt('/');
  expect((await screen.findByRole('button', { name: 'Tryb ciemny' })).getAttribute('aria-pressed')).toBe('true');
});

