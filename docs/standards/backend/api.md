# API (Ktor, OpenAPI)

### Każda trasa w pełni opisana w OpenAPI
**Rób:** trasy przez `io.github.smiley4.ktoropenapi.get/post` z `operationId`, `tags`, polskim `summary`, parametrami i każdym kodem odpowiedzi z `body<...>` oraz przykładem. Po zmianie: `(cd backend && ./gradlew :api:test -PupdateOpenApi)` i commit `openapi/openapi.json`.
**Unikaj:** tras z `io.ktor.server.routing.get` i odpowiedzi spoza kontraktu.
**Dlaczego:** front generuje klienta z kontraktu, a testy sprawdzają zgodność odpowiedzi.

### DTO osobno od domeny
**Rób:** `@Serializable` klasy w `models/<Obszar>Models.kt` (np. `models/ProcessModels.kt`), mapowanie `toDto()`, enumy z `@SerialName` w małych literach, daty jako ISO 8601 (`String`).
**Unikaj:** serializowania klas domenowych lub rekordów z bazy.
**Dlaczego:** zmiana domeny nie zmienia kontraktu po cichu.

### Błędy jako `Problem` z właściwym kodem
**Rób:** `throw NotFoundException("polski komunikat")` albo `BadRequestException(...)` z `io.ktor.server.plugins`; `plugins/StatusPages.kt` zamienia je na `Problem` z kodem 404/400. Inne kody (403, 409) przez `call.respond(HttpStatusCode.X, Problem(...))`. Każdy kod opisany w OpenAPI.
**Unikaj:** wyjątków przepuszczonych do klienta (poza mapowanymi w `StatusPages`) i 200 z błędem w treści.
**Dlaczego:** front rozróżnia stany po kodzie.

### Trasa cienka, logika w serwisie
**Rób:** trasa w `routes/<Obszar>Routes.kt` czyta parametry, woła serwis z `services/` (np. `ProcessService.search`) i odpowiada DTO. Serwis składa wynik z repozytoriów i mapuje na DTO. Długie zadania (import) w tle przez `ImportService` (202 i przebieg).
**Unikaj:** repozytoriów, `withContext(Dispatchers.IO)` i składania odpowiedzi w trasie oraz trzymania żądania przez cały import.
**Dlaczego:** trasa zostaje opisem kontraktu, a logikę widać i testuje się w jednym miejscu; repozytoria są `suspend` i same schodzą na wątek IO.

### Parametry zapytań walidowane na brzegu
**Rób:** `toIntOrNull()` z domyślną wartością, stronicowanie przez `Parameters.pageRequest()` (limit `MAX_PAGE_SIZE`), enum przez `Parameters.optionalEnum` (`routes/Params.kt`).
**Unikaj:** `toInt()` na danych od klienta.
**Dlaczego:** zły parametr ma dać rozsądny wynik, a nie 500.

### Zależności przez Koin
**Rób:** rejestracja w `appModule` (`di/AppModule.kt`), repozytoria jako interfejs (`single<ProcessRepository> { ExposedProcessRepository(get()) }`), `by inject<...>()` w trasach; `SourceClient` i `Clock` jako parametry `module` do podmiany w testach.
**Unikaj:** tworzenia repozytoriów i klientów w trasach.
**Dlaczego:** jeden graf zależności i proste testy.

### Moduł `api` składany z funkcji `configure*`
**Rób:** `Application.module` (`Application.kt`) tylko wywołuje funkcje z `plugins/` (`configureDatabase`, `configureDI`, `configureSerialization`, `configureMonitoring`, `configureStatusPages`, `configureOpenApi`, `configureRouting`). Nowa wtyczka Ktora to `fun Application.configureX()` w `plugins/X.kt`. Nowy obszar to `fun Route.xRoutes()` w `routes/XRoutes.kt` z `by inject<...>()` na górze funkcji, dopisany w `configureRouting`, plus serwis w `services/` i DTO w `models/`, zarejestrowane w `appModule`.
**Unikaj:** `install(...)` w trasach i logiki w `Application.module`.
**Dlaczego:** test (`testApplication { application { module(...) } }`) i aplikacja składają ten sam serwer, a nowy obszar ma jedno miejsce na każdą część.

### Konfiguracja ze zmiennych środowiskowych przez `AppConfig`
**Rób:** nową zmienną czytaj w `AppConfig.fromEnv` (`config/AppConfig.kt`) z domyślną wartością w jednym miejscu (`DEFAULT_TERM`, `DEFAULT_IMPORT_YEAR`), a do serwisów przekazuj ją parametrem `module`/`appModule` (np. `NightlyImportSettings`). Zła wartość to błąd przy starcie (`error("Zmienna $name nie jest liczbą…")`).
**Unikaj:** `System.getenv` poza `AppConfig` i `DatabaseConfig.fromEnv` oraz pliku `application.yaml`/`HOCON`.
**Dlaczego:** testy podają konfigurację wprost przez parametry `module`, a `.env` zostaje jedynym plikiem z ustawieniami lokalnymi.

### Praca w tle w zasięgu aplikacji
**Rób:** długie zadania uruchamiaj na `scope` przekazanym do `appModule` (zasięg `Application`), jak `ImportService.start` (`scope.launch(Dispatchers.IO + MDCContext(mdc))`) i `launch { nightly.run() }` w `Application.module`. Pętla w tle kończy się przez anulowanie zasięgu, a `CancellationException` przepuszczasz (reguła w `import.md`).
**Unikaj:** `GlobalScope`, `runBlocking` w kodzie produkcyjnym i własnych wątków.
**Dlaczego:** zatrzymanie aplikacji (i koniec testu) anuluje import, zamiast zostawiać go w tle z otwartą pulą bazy.
