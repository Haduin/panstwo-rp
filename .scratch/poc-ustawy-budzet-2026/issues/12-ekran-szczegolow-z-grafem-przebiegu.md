# 12: Ekran szczegółów z grafem przebiegu procesu

**What to build:** Obywatel otwiera rekord i widzi wizualny graf przebiegu procesu legislacyjnego (etapy z datami, z powrotami i rozgałęzieniami, z zaznaczonym miejscem, w którym projekt jest teraz), wynik głosowania nad całością, akty zmieniane z dniem wejścia w życie i zasięgiem, akty przywołane oznaczone jako niepotwierdzone, tabelę OSR z dopiskiem, że to prognoza rządu, sekcję „Analiza AI: wkrótce” oraz linki do Sejmu i ISAP.

**Blocked by:** 04 (Ustawa i akty zmieniane z ELI), 05 (Akty przywołane w tekście projektu), 06 (OSR z PDF projektu rządowego), 11 (Ekran listy)

**Status:** done (2026-12-05), PR do `feature/11-ekran-listy`

- [x] Graf przebiegu jako komponent wizualny (nie kolorowe etykiety), korzystający ze zmiennych motywu; czytelny także jako lista dla czytników ekranu.
- [x] Sekcje: głosowanie, akty zmieniane, akty przywołane, OSR (lub „niedostępny”), analiza AI („wkrótce”), czas ostatniego pobrania danych.
- [x] Wygląd zgodny z wybraną propozycją z 09.
- [x] Test ekranu w Vitest (seam 4) dla ustawy (druk 3136) i dla projektu bez ELI.
- [x] Po każdym nowym komponencie i każdej sekcji: przegląd skillami Impeccable (`/impeccable audit`, potem `/impeccable polish` lub `adapt`) i Taste Skill (`design-taste-frontend`), poprawki do skutku (układ zgodny z `docs/design/propozycja-a/`, WCAG AA, klawiatura i fokus, responsywność od 360 px), zrzut z Playwright MCP w 1280 i 390 px.

Uwagi z realizacji:
- Zrzuty z biblioteki Playwright z lokalnym Chromium (Playwright MCP nie startuje bez Chrome), z odpowiedziami API z testu backendu na nagraniach: `docs/design/propozycja-a/implementacja/szczegoly-*.png`, `ciemny-szczegoly-390.png`. Sprawdzone też 360 px: bez przewijania w bok.
- Lista dostała etykietę ustawy (`lawLabel` w `GET /api/processes`), więc zniknął `shortcut:` z ekranu listy.
- Tabela OSR mieści się w 1280 px obok spisu „Na tej stronie”; na telefonie przewija się w bok z napisem „przewiń ją w bok” i przyklejoną kolumną nazw wierszy.
- Paleta głosowania z tokenów propozycji A (za / przeciw kreskowane / wstrzymało się) nie przechodzi walidatora palet `dataviz` (jasność, szary bez nasycenia); zostaje z decyzji projektowej, bo liczby i legenda są podpisane tekstem, a „przeciw” ma teksturę.
- Kadencja w adresie rekordu to na razie stała 10 (`shortcut:` w `DetailScreen.tsx`).
