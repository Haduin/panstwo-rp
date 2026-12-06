# 10: Własny motyw astryx i szkielet nawigacji

**What to build:** Aplikacja web wygląda zgodnie z wybraną propozycją projektową: działa na własnym motywie astryx i ma układ stron oraz nawigację między trzema ekranami (lista, szczegóły, budżet), na razie bez treści.

**Blocked by:** 01 (Szkielet z pociskiem smugowym), 09 (Projekt UI: trzy propozycje i wybór)

**Status:** done (2026-12-05), PR do `main`

- [x] Własny motyw astryx utworzony oficjalną ścieżką (`@astryxdesign/cli`, `astryx docs theme`) z tokenów zapisanych w 09; żaden gotowy motyw astryx nie jest używany.
- [x] Układ stron i nawigacja zgodne ze zrzutami z 09; trasy przez TanStack Router.
- [x] Interfejs po polsku; dostępność: kontrast, obsługa klawiaturą, widoczny fokus.
- [x] Test Vitest: nawigacja między trzema ekranami działa.
- [x] Po każdym nowym komponencie i każdej sekcji: przegląd skillami Impeccable (`/impeccable audit`, potem `/impeccable polish` lub `adapt`) i Taste Skill (`design-taste-frontend`), poprawki do skutku (układ zgodny z `docs/design/propozycja-a/`, WCAG AA, klawiatura i fokus, responsywność od 360 px), zrzut z Playwright MCP w 1280 i 390 px.
