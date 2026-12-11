# Import ze źródeł

### Najpierw surowa kopia, potem dane domenowe (ADR-0001)
**Rób:** pobieraj przez `RawFetcher.fetch`, który zapisuje każdą odpowiedź (także błąd HTTP) w `raw_response`. Dane domenowe wyprowadzaj w osobnym kroku `derive` z `RawResponses.latestJson`, który da się uruchomić ponownie bez sieci.
**Unikaj:** parsowania odpowiedzi prosto z HTTP do tabel domenowych.
**Dlaczego:** poprawka parsera ma się dać przeliczyć bez ponownego obciążania API, a analiza musi być odtwarzalna.

### Ruch sieciowy tylko przez `SourceClient`
**Rób:** wstrzykuj `SourceClient` (produkcyjnie `JdkSourceClient` z `USER_AGENT` i odstępem między zapytaniami).
**Unikaj:** własnych `HttpClient` w modułach importu.
**Dlaczego:** jedno miejsce na limity i User-Agent oraz punkt podstawienia nagrań w testach.

### Błąd rekordu nie przerywa importu
**Rób:** `try/catch` wokół pojedynczego rekordu i `runs.addError(log, runId, "druk $number", e)`; klucz błędu czytelny dla człowieka. Wyjątek: blokada źródła (`SourceBlockedException`) przerywa cały przebieg, a `addError` sam ją przepuszcza.
**Unikaj:** jednego wyjątku, który kończy cały przebieg, i cichego pomijania rekordu.
**Dlaczego:** źródła mają pojedyncze zepsute rekordy, a operator musi je widzieć w `/api/import-runs`.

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
