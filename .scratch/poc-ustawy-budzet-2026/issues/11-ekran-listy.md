# 11: Ekran listy

**What to build:** Obywatel widzi listę procesów legislacyjnych z aktywnością w 2026 w zakładkach *Projekty ustaw* i *Ustawy*, filtruje projekty po statusie projektu, wyszukuje po tytule i przy każdym rekordzie widzi numer druku, wnioskodawcę, najważniejsze daty oraz status (dla projektu) albo etykietę „obowiązuje / czeka na wejście w życie” (dla ustawy).

**Blocked by:** 03 (Etapy, status projektu i głosowanie), 10 (Własny motyw astryx i szkielet nawigacji)

**Status:** done (2026-12-05), PR do `feature/10-wlasny-motyw-astryx-i-szkielet-nawigacji`

- [x] Dane przez wygenerowanego klienta i TanStack Query; stany: ładowanie, pusty wynik, błąd.
- [x] Zakładki, filtr statusu i wyszukiwanie zachowują się zgodnie z API; stan filtrów w adresie strony.
- [x] Kliknięcie rekordu prowadzi do ekranu szczegółów.
- [x] Wygląd zgodny z wybraną propozycją z 09.
- [x] Test ekranu w Vitest (seam 4) z podstawionymi odpowiedziami HTTP opartymi na przykładach z OpenAPI.
- [x] Po każdym nowym komponencie i każdej sekcji: przegląd skillami Impeccable (`/impeccable audit`, potem `/impeccable polish` lub `adapt`) i Taste Skill (`design-taste-frontend`), poprawki do skutku (układ zgodny z `docs/design/propozycja-a/`, WCAG AA, klawiatura i fokus, responsywność od 360 px), zrzut z Playwright MCP w 1280 i 390 px.

Uwagi z realizacji:
- Etykieta „obowiązuje / czeka na wejście w życie” przy ustawie czeka na zgłoszenie 04 (komentarz `shortcut:` w `ListScreen.tsx`).
- Liczby przy zakładkach i statusach z makiety pominięte: API listy zwraca tylko `total` dla bieżącego zapytania.
- Zrzuty z biblioteki Playwright z lokalnym Chromium (Playwright MCP nie startuje bez Chrome), z podstawionymi odpowiedziami API: `docs/design/propozycja-a/implementacja/lista-*.png`.
