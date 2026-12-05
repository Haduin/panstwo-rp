import { afterEach, expect, test, vi } from 'vitest';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { createMemoryHistory, createRouter, RouterProvider } from '@tanstack/react-router';
import { routeTree } from './routes';

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

function renderAt(path: string) {
  const router = createRouter({ routeTree, history: createMemoryHistory({ initialEntries: [path] }) });
  // lista pyta API; tu wystarczy pusta strona wyników
  vi.stubGlobal(
    'fetch',
    vi.fn(async () => Response.json({ items: [], total: 0, page: 1, pageSize: 20 })),
  );
  render(
    <QueryClientProvider client={new QueryClient()}>
      <RouterProvider router={router} />
    </QueryClientProvider>,
  );
}

const listHeading = () => screen.findByRole('heading', { level: 1, name: 'Ustawy i projekty ustaw 2026' });
const mainNav = () => within(screen.getByRole('navigation', { name: 'Główna' }));

test('main navigation switches between the list and the budget screen', async () => {
  renderAt('/');
  expect(await listHeading()).toBeTruthy();
  expect(mainNav().getByRole('link', { name: 'Ustawy' }).getAttribute('aria-current')).toBe('page');

  fireEvent.click(mainNav().getByRole('link', { name: 'Budżet 2026' }));
  expect(await screen.findByRole('heading', { level: 1, name: 'Budżet państwa 2026' })).toBeTruthy();
  expect(mainNav().getByRole('link', { name: 'Budżet 2026' }).getAttribute('aria-current')).toBe('page');

  fireEvent.click(mainNav().getByRole('link', { name: 'Ustawy' }));
  expect(await listHeading()).toBeTruthy();
});

test('details screen of a print leads back to the list through the breadcrumb', async () => {
  renderAt('/ustawy/3136');
  expect(await screen.findByRole('heading', { level: 1, name: 'Druk 3136' })).toBeTruthy();
  // szczegóły należą do sekcji „Ustawy”
  expect(mainNav().getByRole('link', { name: 'Ustawy' }).getAttribute('aria-current')).toBe('page');

  const breadcrumb = within(screen.getByRole('navigation', { name: 'Okruszki' }));
  fireEvent.click(breadcrumb.getByRole('link', { name: 'Ustawy' }));
  expect(await listHeading()).toBeTruthy();
});
