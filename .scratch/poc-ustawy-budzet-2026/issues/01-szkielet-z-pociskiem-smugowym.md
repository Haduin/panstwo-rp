# 01: Szkielet z pociskiem smugowym

**What to build:** Deweloper uruchamia całość lokalnie trzema poleceniami i widzi w przeglądarce odpowiedź endpointu zdrowia aplikacji, która przeszła od bazy, przez backend i kontrakt OpenAPI, do wygenerowanego klienta TypeScript. To szkielet, na którym opierają się wszystkie kolejne zgłoszenia: wielomodułowy backend (`domain`, `persistence`, `import-sejm`, `import-eli`, `import-budget`, `api`), aplikacja web i działające zestawy testów.

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] Kompozycja Dockera stawia PostgreSQL 19 (`postgres:19`); konfiguracja połączenia ze zmiennych środowiskowych (`.env` poza repo).
- [ ] Backend: Kotlin, Ktor, Exposed, Koin, toolchain Java 25, Gradle z wrapperem, sześć modułów zgodnie ze spec; aplikacja `api` przy starcie uruchamia migracje Flyway (pierwsza migracja zakłada schemat).
- [ ] Endpoint zdrowia zwraca stan aplikacji i połączenia z bazą; opisany w OpenAPI generowanym z tras przez `ktor-openapi` (`io.github.smiley4.ktoropenapi`).
- [ ] Test na seamie HTTP API z Testcontainers (prawdziwy PostgreSQL 19) przechodzi; test kontraktowy waliduje odpowiedź względem OpenAPI.
- [ ] Web: React 19, TypeScript, Vite, pnpm (przez corepack), TanStack Query i Router, `@astryxdesign/core`, react-hook-form jako zależność; klient generowany z OpenAPI (`openapi-generator`, `typescript-fetch`) jednym poleceniem.
- [ ] Strona web pokazuje wynik endpointu zdrowia przez wygenerowanego klienta; test strony w Vitest z podstawioną odpowiedzią.
- [ ] Polecenia uruchomienia i testów opisane w README w katalogu głównym.
