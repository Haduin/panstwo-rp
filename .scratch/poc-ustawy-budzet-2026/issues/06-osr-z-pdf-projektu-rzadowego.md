# 06: OSR z PDF projektu rządowego

**What to build:** Szczegóły rządowego projektu ustawy pokazują tabelę OSR (punkt „Wpływ na sektor finansów publicznych”): lata, wiersze dochodów, wydatków i salda w mln zł oraz sumę „Łącznie”, a także surowy tekst sekcji. Gdy OSR nie istnieje albo nie ma tabeli, szczegóły mówią to wprost.

**Blocked by:** 03 (Etapy, status projektu i głosowanie)

**Status:** done (2026-12-05), PR do `feature/03-etapy-status-projektu-i-glosowanie`

- [x] PDF druku pobierany i zapisany jako surowa kopia (ADR-0001).
- [x] Ekstrakcja tekstu przez `pdftotext -layout` za interfejsem (wymienialna implementacja); w testach prawdziwy `pdftotext`.
- [x] Parser sekcji OSR: lata z nagłówka, wiersze dochody/wydatki/saldo ogółem oraz budżet państwa, JST, pozostałe jednostki tam, gdzie występują; kolumna „Łącznie”.
- [x] Samokontrola: suma lat równa „Łącznie” dla każdego wiersza; rozbieżność zapisana jako ostrzeżenie w przebiegu importu, a nie przerwanie.
- [x] Brak OSR albo brak tabeli → jawny stan „niedostępny” w odpowiedzi API.
- [x] Endpoint szczegółów zwraca OSR; OpenAPI i test kontraktowy zaktualizowane.
- [x] Test na seamie HTTP API: druk 3136 daje dochody ogółem +18 000 mln zł łącznie (2027–2036), druk 3137 daje dochody ogółem −284 mln zł łącznie.
