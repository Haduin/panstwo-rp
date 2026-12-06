# 13: Ekran budżetu państwa 2026

**What to build:** Obywatel widzi budżet państwa 2026: kafle dochodów, wydatków i deficytu (plan po zmianach i wykonanie, z informacją, za jaki miesiąc są najnowsze dane), wykres wykonania narastająco miesiąc po miesiącu na tle planu, dochody według źródeł i wydatki według działów, z dokładnymi kwotami po najechaniu i tabelami danych.

**Blocked by:** 07 (Budżet państwa 2026 z Trezora), 10 (Własny motyw astryx i szkielet nawigacji)

**Status:** done (2026-12-05), PR do `feature/10-wlasny-motyw-astryx-i-szkielet-nawigacji`

- [x] Wykresy przez `@astryxdesign/charts` przypięty do dokładnej wersji canary; jeśli okaże się niestabilny, Recharts (decyzja zapisana w zgłoszeniu).
- [x] Kolory wykresów z motywu; tożsamość serii nie tylko kolorem (legenda, etykiety); tabela danych dla każdego wykresu.
- [x] Oznaczenia: „plan po zmianach”, „dane do miesiąca X”, „dane historyczne: wkrótce”.
- [x] Wygląd zgodny z wybraną propozycją z 09.
- [x] Test ekranu w Vitest (seam 4) z podstawionymi odpowiedziami.
- [x] Po każdym nowym komponencie i każdej sekcji: przegląd skillami Impeccable (`/impeccable audit`, potem `/impeccable polish` lub `adapt`) i Taste Skill (`design-taste-frontend`), poprawki do skutku (układ zgodny z `docs/design/propozycja-a/`, WCAG AA, klawiatura i fokus, responsywność od 360 px), zrzut z Playwright MCP w 1280 i 390 px.

## Decyzja: Recharts zamiast `@astryxdesign/charts`

`@astryxdesign/charts` wychodzi tylko pod tagiem `canary` (2026-12-05: kilka wersji `0.7.20-canary.*` dziennie), a każda wersja wymaga w `peerDependencies` dokładnie tej samej wersji canary `@astryxdesign/core`. Projekt stoi na stabilnym `@astryxdesign/core@0.7.19`, więc przypięcie wykresów oznaczałoby przejście całego motywu na canary. Uznane za niestabilne. Wykres miesięczny używa `recharts@3.11.3` (wersja przypięta), z kolorami z tokenów motywu (`--prp-chart-1`, `--prp-chart-2`). Dochody według źródeł i wydatki według działów to zwykłe paski HTML i CSS jak w makiecie, z kwotami wypisanymi tekstem, bez biblioteki.

## Uwagi z realizacji

- Trezor nie podaje planu po zmianach za styczeń–marzec 2026 (API zwraca 0). Ekran pokazuje wtedy „brak planu w danych” (kafle, tabele, dymek wykresu), a linia planu na wykresie zaczyna się od pierwszego miesiąca z planem.
- Tryb ciemny: `--prp-chart-1` i `--prp-chart-2` dostały ciemne kroki `#8db8f0` i `#f0b44c` (akcent i ostrzeżenie z `tokeny.css`). Walidator palety ze skilla `dataviz`: rozróżnialność przy daltonizmie i kontrast z tłem przechodzą w obu trybach. Granat w trybie jasnym wypada poza pasmo jasności walidatora, ale to kolor z propozycji A, a serie mają też znaczniki kształtu (● dochody, ■ wydatki) i podpisy linii planu.
- Playwright MCP nie działa (brak Chrome w `/opt/google/chrome`), więc zrzuty zrobiłem biblioteką Playwright z lokalnym Chromium, jak w zgłoszeniu 10. Zrzuty w `docs/design/propozycja-a/implementacja/budzet-*.png` pokazują podstawioną odpowiedź API (`web/src/screens/budget-2026.fixture.json`): wrzesień jak w przykładzie z kontraktu (dane z Trezora), wcześniejsze miesiące, źródła i działy przykładowe.
