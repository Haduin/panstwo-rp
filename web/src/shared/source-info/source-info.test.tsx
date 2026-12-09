import { afterEach, expect, test, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { SourceInfo } from './source-info';

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

function renderInfo(respond: () => Response) {
  const fetchMock = vi.fn(async () => respond());
  vi.stubGlobal('fetch', fetchMock);
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <SourceInfo dataset="transfers" links={[{ label: 'Trezor, Rb-28 za wrzesień 2026', href: 'https://trezor.example/rb28' }]} />
    </QueryClientProvider>,
  );
  return fetchMock;
}

const name = 'Źródło danych: Transfery z budżetu państwa';

test('asks for the last fetch only after opening and shows it with the source link and description', async () => {
  // przykład z kontraktu GET /api/sources, z dopisanym Trezorem
  const fetchMock = renderInfo(() =>
    Response.json([
      { source: 'sejm', lastFetchedAt: '2026-12-05T03:12:00Z' },
      { source: 'trezor', lastFetchedAt: '2026-12-09T02:05:00Z' },
    ]),
  );
  expect(fetchMock).not.toHaveBeenCalled();

  fireEvent.click(screen.getByRole('button', { name }));
  const info = within(await screen.findByRole('dialog', { name }));

  expect(await info.findByText('Ostatnie pobranie ze źródła: 09.12.2026, 03:05')).toBeTruthy();
  expect(String((fetchMock.mock.calls[0] as unknown[])[0])).toBe('/api/sources');
  expect(info.getByText('Ministerstwo Finansów, Trezor API')).toBeTruthy();
  expect(info.getByText(/a nie całe przychody odbiorców/)).toBeTruthy();
  expect(info.getByRole('link', { name: /Trezor, Rb-28 za wrzesień 2026/ }).getAttribute('href')).toBe('https://trezor.example/rb28');
});

test('says the date is unavailable when the backend does not answer', async () => {
  renderInfo(() => Response.json({ message: 'Błąd serwera.' }, { status: 500 }));

  fireEvent.click(screen.getByRole('button', { name }));
  const info = within(await screen.findByRole('dialog', { name }));

  expect(await info.findByText('Ostatnie pobranie ze źródła: data niedostępna')).toBeTruthy();
});
