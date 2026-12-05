# 12: Ekran szczegółów z grafem przebiegu procesu

**What to build:** Obywatel otwiera rekord i widzi wizualny graf przebiegu procesu legislacyjnego (etapy z datami, z powrotami i rozgałęzieniami, z zaznaczonym miejscem, w którym projekt jest teraz), wynik głosowania nad całością, akty zmieniane z dniem wejścia w życie i zasięgiem, akty przywołane oznaczone jako niepotwierdzone, tabelę OSR z dopiskiem, że to prognoza rządu, sekcję „Analiza AI: wkrótce” oraz linki do Sejmu i ISAP.

**Blocked by:** 04 (Ustawa i akty zmieniane z ELI), 05 (Akty przywołane w tekście projektu), 06 (OSR z PDF projektu rządowego), 11 (Ekran listy)

**Status:** ready-for-agent

- [ ] Graf przebiegu jako komponent wizualny (nie kolorowe etykiety), korzystający ze zmiennych motywu; czytelny także jako lista dla czytników ekranu.
- [ ] Sekcje: głosowanie, akty zmieniane, akty przywołane, OSR (lub „niedostępny”), analiza AI („wkrótce”), czas ostatniego pobrania danych.
- [ ] Wygląd zgodny z wybraną propozycją z 09.
- [ ] Test ekranu w Vitest (seam 4) dla ustawy (druk 3136) i dla projektu bez ELI.
- [ ] Po każdym nowym komponencie i każdej sekcji: przegląd skillami Impeccable (`/impeccable audit`, potem `/impeccable polish` lub `adapt`) i Taste Skill (`design-taste-frontend`), poprawki do skutku (układ zgodny z `docs/design/propozycja-a/`, WCAG AA, klawiatura i fokus, responsywność od 360 px), zrzut z Playwright MCP w 1280 i 390 px.
