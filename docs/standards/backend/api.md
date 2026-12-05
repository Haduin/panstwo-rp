# API (Ktor, OpenAPI)

### Każda trasa w pełni opisana w OpenAPI
**Rób:** trasy przez `io.github.smiley4.ktoropenapi.get/post` z `operationId`, `tags`, polskim `summary`, parametrami i każdym kodem odpowiedzi z `body<...>` oraz przykładem. Po zmianie: `(cd backend && ./gradlew :api:test -PupdateOpenApi)` i commit `openapi/openapi.json`.
**Unikaj:** tras z `io.ktor.server.routing.get` i odpowiedzi spoza kontraktu.
**Dlaczego:** front generuje klienta z kontraktu, a testy sprawdzają zgodność odpowiedzi.

### DTO osobno od domeny
**Rób:** `@Serializable` klasy w `Dto.kt`, mapowanie `toDto()`, enumy z `@SerialName` w małych literach, daty jako ISO 8601 (`String`).
**Unikaj:** serializowania klas domenowych lub rekordów z bazy.
**Dlaczego:** zmiana domeny nie zmienia kontraktu po cichu.

### Błędy jako `Problem` z właściwym kodem
**Rób:** `call.respond(HttpStatusCode.X, Problem("polski komunikat"))`, kod opisany w OpenAPI.
**Unikaj:** wyjątków przepuszczonych do klienta i 200 z błędem w treści.
**Dlaczego:** front rozróżnia stany po kodzie.

### Blokujące wywołania poza wątkiem Ktora
**Rób:** `withContext(Dispatchers.IO) { repo... }` w trasie; długie zadania (import) w tle przez `ImportService` (202 i id przebiegu).
**Unikaj:** `transaction` bezpośrednio w handlerze i trzymania żądania przez cały import.
**Dlaczego:** JDBC blokuje, a import trwa minuty.

### Parametry zapytań walidowane na brzegu
**Rób:** `toIntOrNull()` z domyślną wartością, `coerceIn` dla stronicowania (limit `MAX_PAGE_SIZE`).
**Unikaj:** `toInt()` na danych od klienta.
**Dlaczego:** zły parametr ma dać rozsądny wynik, a nie 500.

### Zależności przez Koin
**Rób:** rejestracja w `Application.module`, `by inject<...>()` w trasach; `SourceClient` jako parametr `module` do podmiany w testach.
**Unikaj:** tworzenia repozytoriów i klientów w trasach.
**Dlaczego:** jeden graf zależności i proste testy.
