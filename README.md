# Państwo RP

Serwis, który tłumaczy na ludzki język, co dzieje się w państwie od strony prawnej i finansowej. Opis projektu i źródeł danych: `CLAUDE.md`.

## Wymagania

- Docker (z Compose)
- JDK 25 lub nowszy do uruchomienia Gradle; toolchain Java 25 Gradle znajduje sam (np. z SDKMAN)
- Node.js 22+ z corepack; raz: `corepack enable pnpm`
- Do testów backendu działający Docker (Testcontainers uruchamia `postgres:19`)

## Uruchomienie lokalne

Raz: `cp .env.example .env` i ustaw hasło (te same wartości w `POSTGRES_*` i `DB_*`).

```bash
docker compose up -d --wait                 # baza PostgreSQL 19
(cd backend && ./gradlew :api:run)          # backend na :8080, migracje Flyway przy starcie
(cd web && pnpm install && pnpm dev)        # web na http://localhost:5173
```

`./gradlew :api:run` wczytuje zmienne z `.env`. Vite przekazuje `/api` do backendu.

## Testy

```bash
(cd backend && ./gradlew test)   # seam HTTP API na prawdziwym PostgreSQL 19 + walidacja względem OpenAPI
(cd web && pnpm test)            # Vitest: strony z podstawionymi odpowiedziami HTTP
(cd web && pnpm typecheck)
```

## Kontrakt API

`openapi/openapi.yaml` to ręcznie pisane źródło prawdy. Backend pisany jest ręcznie, test kontraktowy (`backend/api/src/test/.../Contract.kt`) waliduje odpowiedzi względem tego pliku.
Klient TypeScript (`web/src/api/generated/`, poza repozytorium) generuje `pnpm generate:api`; `dev`, `build`, `test` i `typecheck` robią to same.

## Układ repozytorium

| Katalog | Zawartość |
|---|---|
| `backend/` | Gradle, moduły `domain`, `persistence`, `import-sejm`, `import-eli`, `import-budget`, `api` |
| `web/` | React 19, Vite, TanStack Query i Router, astryx |
| `openapi/` | kontrakt API |
| `prototypes/` | prototypy w Pythonie (punkt odniesienia, nierozwijane) |
| `docs/` | ADR, research, koncepcje |
