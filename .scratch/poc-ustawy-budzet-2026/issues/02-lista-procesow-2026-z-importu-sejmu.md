# 02: Lista procesów legislacyjnych 2026 z importu Sejmu

**What to build:** Operator uruchamia ręcznie import z API Sejmu, a endpoint listy zwraca procesy legislacyjne z aktywnością w 2026 (numer druku, tytuł, wnioskodawca, najważniejsze daty), z wyszukiwaniem po tytule. Każda surowa odpowiedź jest zapisana (ADR-0001), a przebieg importu widać w endpoincie przebiegów. Zgłoszenie wprowadza wspólną infrastrukturę importu używaną przez kolejne źródła.

**Blocked by:** 01 (Szkielet z pociskiem smugowym)

**Status:** done (2026-12-05), PR do `main`

- [x] Klient HTTP do źródeł z wymiennym silnikiem (punkt podstawienia w testach), `User-Agent` z nazwą projektu i limitami zapytań.
- [x] Surowe odpowiedzi zapisywane w bazie: źródło, URL, czas pobrania, typ treści, treść (`jsonb` dla JSON, bajty dla plików).
- [x] Dane domenowe procesu wyprowadzane z surowej kopii w osobnym kroku, który da się uruchomić ponownie.
- [x] Zakres: projekty ustaw 10. kadencji z co najmniej jednym etapem w 2026; kadencja i rok jako parametry.
- [x] Przebieg importu zapisywany (źródło, tryb, start, koniec, liczba rekordów, błędy); błąd jednego procesu nie przerywa importu.
- [x] Endpointy: wyzwalacz importu (tylko lokalnie), lista przebiegów importu, lista procesów z wyszukiwaniem po tytule; wszystkie opisane w OpenAPI i sprawdzane testem kontraktowym.
- [x] Test na seamie HTTP API: nagrane odpowiedzi Sejmu → import → lista zwraca oczekiwane procesy; brak zapytań na żywo.
