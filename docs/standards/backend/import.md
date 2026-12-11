# Import ze źródeł

### Najpierw surowa kopia, potem dane domenowe (ADR-0001)
**Rób:** pobieraj przez `RawFetcher.fetch`, który zapisuje każdą odpowiedź (także błąd HTTP) w `raw_response`. Dane domenowe wyprowadzaj w osobnym kroku `derive` z `RawResponseRepository.latestJson`, który da się uruchomić ponownie bez sieci.
**Unikaj:** parsowania odpowiedzi prosto z HTTP do tabel domenowych.
**Dlaczego:** poprawka parsera ma się dać przeliczyć bez ponownego obciążania API, a analiza musi być odtwarzalna.

### Ruch sieciowy tylko przez `SourceClient`
**Rób:** wstrzykuj `SourceClient` (produkcyjnie `JdkSourceClient` z `USER_AGENT` i odstępem między zapytaniami).
**Unikaj:** własnych `HttpClient` w modułach importu.
**Dlaczego:** jedno miejsce na limity i User-Agent oraz punkt podstawienia nagrań w testach.

### Błąd rekordu nie przerywa importu
**Rób:** pojedynczy rekord w `runs.recordOrNull(log, runId, "druk $number") { ... }` (`import-core/ImportLog.kt`): błąd trafia do przebiegu, wynik to null; liczniki przez `count`/`sumOf` na wyniku. Klucz błędu czytelny dla człowieka. Wyjątki: blokada źródła (`SourceBlockedException`) i anulowanie korutyny (`CancellationException`, np. zamknięcie aplikacji) przerywają cały przebieg, a `recordOrNull` i `addError` same je przepuszczają. Własny `catch (e: Exception)` w kodzie `suspend` (jak w `ImportService.start`) przepuszcza `CancellationException` osobnym `catch` przed nim.
**Unikaj:** jednego wyjątku, który kończy cały przebieg, cichego pomijania rekordu i łapania anulowania jako błędu.
**Dlaczego:** źródła mają pojedyncze zepsute rekordy, a operator musi je widzieć w `/api/import-runs`; złapane anulowanie zapisałoby błąd dla każdego kolejnego rekordu zamiast zakończyć przebieg.

### 200 to jeszcze nie sukces
**Rób:** sprawdzaj typ treści (`Fetched.json`); HTML zamiast JSON (np. przerwa techniczna) zgłaszaj jako błąd rekordu.
**Unikaj:** traktowania każdej odpowiedzi 200 jako poprawnych danych.
**Dlaczego:** API Sejmu potrafi zwrócić stronę serwisową z kodem 200.

### Zasoby nazywane stałym schematem
**Rób:** `resource` jako ścieżka z prefiksem źródła i kadencji (`process/term10/3136`), budowana jedną funkcją (np. `processResource`).
**Unikaj:** sklejania nazw zasobu w kilku miejscach.
**Dlaczego:** `latestJson` wyszukuje po prefiksie; rozjazd nazw to ciche zgubienie danych.

### Pobieraj przyrostowo
**Rób:** zawężaj po `changeDate` przed pobraniem szczegółów.
**Unikaj:** pobierania wszystkich szczegółów przy każdym przebiegu.
**Dlaczego:** nie obciążamy publicznych API.
