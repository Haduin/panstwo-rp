# Testy

### Backend testowany na seamie HTTP API z prawdziwą bazą
**Rób:** `testApplication { application { module(dbConfig, source) } }` z Testcontainers `postgres:19`; asercje na odpowiedziach HTTP.
**Unikaj:** mocków repozytoriów i H2.
**Dlaczego:** sprawdzamy migracje, SQL i kontrakt naraz.

### Logika bez wejścia-wyjścia testowana jednostkowo w `kotlin.test`
**Rób:** parsery i reguły domenowe testuj bez bazy i bez HTTP: `kotlin.test` (`@Test`, `assertEquals`), dane z plików w `src/test/resources` (`OsrParserTest`, `CabinetParserTest`) albo zbudowane w teście (`OffClubVotesTest`). Kod `suspend` w takim teście przez `runBlocking` (`ImportLogTest`).
**Unikaj:** Kotest, MockK i nowych bibliotek testowych bez ADR (decyzja z 2026-12-11: zostajemy przy `kotlin.test`); testowania parsera przez cały import, gdy wystarczy funkcja.
**Dlaczego:** jedna biblioteka w całym backendzie, a przypadek brzegowy parsera ma krótki test, który wskazuje wiersz danych.

### Źródła tylko z nagrań
**Rób:** `RecordedSourceClient` z plikami w `src/test/resources/recordings/<źródło>/`; brak nagrania = HTTP 500. Nagraj też przypadki brzegowe (HTML zamiast JSON, brak rekordu).
**Unikaj:** zapytań na żywo do API w testach.
**Dlaczego:** testy mają być powtarzalne i nie obciążać źródeł.

### Każda odpowiedź sprawdzona z kontraktem
**Rób:** `Contract.assertResponseMatches(client, metoda, ścieżka, odpowiedź)` dla nowych tras.
**Unikaj:** testowania tylko kodu statusu.
**Dlaczego:** kontrakt jest źródłem klienta TS.

### Nazwy testów opisują zachowanie
**Rób:** nazwa w backtickach po angielsku, opisuje scenariusz (`` `manual Sejm import lists 2026 processes, skips the broken one ...` ``).
**Unikaj:** `test1`, `testFetch`.
**Dlaczego:** raport z testów ma czytać się jak specyfikacja.

### Front: Vitest z podstawionymi odpowiedziami HTTP
**Rób:** `@testing-library/react`, odpowiedzi API podstawione przez `vi.stubGlobal('fetch', ...)`, najlepiej przykładem z `openapi/openapi.json`; `QueryClient` z `retry: false`.
**Unikaj:** mockowania wygenerowanego klienta lub hooków React Query.
**Dlaczego:** test obejmuje też deserializację z kontraktu.
