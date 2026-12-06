# Państwo RP

Serwis, który tłumaczy na ludzki język, co dzieje się w państwie od strony prawnej i finansowej. Opis projektu i źródeł danych: `CLAUDE.md`.

## Wymagania

- Docker (z Compose)
- JDK 25 lub nowszy do uruchomienia Gradle; toolchain Java 25 Gradle znajduje sam (np. z SDKMAN)
- Node.js 22+ z corepack; raz: `corepack enable pnpm`
- `pdftotext` z poppler-utils (np. `apt install poppler-utils`): import i testy czytają nim OSR z PDF druków
- Do testów backendu działający Docker (Testcontainers uruchamia `postgres:19`)

## Uruchomienie lokalne

Raz: `cp .env.example .env` i ustaw hasło (te same wartości w `POSTGRES_*` i `DB_*`).

```bash
db/up.sh                                    # baza PostgreSQL 19
(cd backend && ./gradlew :api:run)          # backend na :8080, migracje Flyway przy starcie
(cd web && pnpm install && pnpm dev)        # web na http://localhost:5173
```

`./gradlew :api:run` wczytuje zmienne z `.env`. Vite przekazuje `/api` do backendu.

### Import danych

Harmonogram w aplikacji uruchamia pełny import przyrostowo co noc o 3:00. Przy starcie aplikacji nic się nie importuje: pierwszy import uruchom ręcznie (tylko z `localhost`, działa w tle):

```bash
curl -X POST 'localhost:8080/api/import-runs?source=all&term=10&year=2026'    # Sejm, ELI i budżet po kolei; pierwszy raz kilkadziesiąt minut (limit Trezora)
curl -X POST 'localhost:8080/api/import-runs?source=sejm&term=10&year=2026'   # jedno źródło: sejm, eli albo budget
curl -X POST 'localhost:8080/api/import-runs?source=all&rederive=true'        # przeliczenie z zapisanych surowych odpowiedzi, bez zapytań do źródeł
curl localhost:8080/api/import-runs                                           # stan, liczba rekordów, błędy
curl 'localhost:8080/api/processes?q=akcyz'                                    # lista procesów
curl 'localhost:8080/api/processes?kind=project&status=vetoed'                 # projekty ustaw po statusie
curl localhost:8080/api/processes/10/3136                                      # etapy, głosowanie, ogłoszenie (ELI), akty zmieniane
curl localhost:8080/api/processes/10/3245                                      # projekt bez ELI: akty przywołane w tekście (niepotwierdzone)
```

## Testy

```bash
(cd backend && ./gradlew test)   # seam HTTP API na prawdziwym PostgreSQL 19 + walidacja względem OpenAPI
(cd web && pnpm test)            # Vitest: strony z podstawionymi odpowiedziami HTTP
(cd web && pnpm typecheck)
```

## Kontrakt API

Kontrakt powstaje z opisu tras w kodzie biblioteką `ktor-openapi` (`io.github.smiley4.ktoropenapi`). Backend wystawia go pod `/api/openapi.json`, a kopia leży w `openapi/openapi.json`. Testy sprawdzają, że każda odpowiedź zgadza się ze specem i że kopia jest aktualna. Po zmianie tras odśwież ją: `(cd backend && ./gradlew :api:test -PupdateOpenApi)`.
Klient TypeScript (`web/src/api/generated/`, poza repozytorium) generuje `pnpm generate:api`; `dev`, `build`, `test` i `typecheck` robią to same.

## Układ repozytorium

| Katalog | Zawartość |
|---|---|
| `backend/` | Gradle, moduły `domain`, `persistence`, `import-core`, `import-sejm`, `import-eli`, `import-budget`, `api` |
| `web/` | React 19, Vite, TanStack Query i Router, astryx |
| `openapi/` | kontrakt API |
| `prototypes/` | prototypy w Pythonie (punkt odniesienia, nierozwijane) |
| `docs/` | ADR, research, koncepcje |
