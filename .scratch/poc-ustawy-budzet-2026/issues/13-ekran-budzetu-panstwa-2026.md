# 13: Ekran budżetu państwa 2026

**What to build:** Obywatel widzi budżet państwa 2026: kafle dochodów, wydatków i deficytu (plan po zmianach i wykonanie, z informacją, za jaki miesiąc są najnowsze dane), wykres wykonania narastająco miesiąc po miesiącu na tle planu, dochody według źródeł i wydatki według działów, z dokładnymi kwotami po najechaniu i tabelami danych.

**Blocked by:** 07 (Budżet państwa 2026 z Trezora), 10 (Własny motyw astryx i szkielet nawigacji)

**Status:** ready-for-agent

- [ ] Wykresy przez `@astryxdesign/charts` przypięty do dokładnej wersji canary; jeśli okaże się niestabilny, Recharts (decyzja zapisana w zgłoszeniu).
- [ ] Kolory wykresów z motywu; tożsamość serii nie tylko kolorem (legenda, etykiety); tabela danych dla każdego wykresu.
- [ ] Oznaczenia: „plan po zmianach”, „dane do miesiąca X”, „dane historyczne: wkrótce”.
- [ ] Wygląd zgodny z wybraną propozycją z 09.
- [ ] Test ekranu w Vitest (seam 4) z podstawionymi odpowiedziami.
- [ ] Po każdym nowym komponencie i każdej sekcji: przegląd skillami Impeccable (`/impeccable audit`, potem `/impeccable polish` lub `adapt`) i Taste Skill (`design-taste-frontend`), poprawki do skutku (układ zgodny z `docs/design/propozycja-a/`, WCAG AA, klawiatura i fokus, responsywność od 360 px), zrzut z Playwright MCP w 1280 i 390 px.
