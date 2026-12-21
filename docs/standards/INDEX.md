# Standardy kodu

Przeczytaj plik, zanim zaczniesz pracę w danym obszarze. Reguła ma nagłówek `###` i trzy części: **Rób**, **Unikaj**, **Dlaczego**. Nową regułę dodaje skill `update-standard`. Jeśli reguła przeczy ADR-owi z `docs/adr/`, rozstrzyga ADR, a regułę trzeba poprawić.

| Plik                                             | Kiedy czytać                                                     |
| ------------------------------------------------ | ---------------------------------------------------------------- |
| [global.md](global.md)                           | zawsze: język, komentarze, skróty, zakres zmian, gałęzie, dokumentacja systemu |
| [backend/import.md](backend/import.md)           | pobieranie ze źródeł (Sejm, ELI, MF, GUS), nowy moduł `import-*` |
| [backend/persistence.md](backend/persistence.md) | tabele Exposed, repozytoria, migracje Flyway                     |
| [backend/api.md](backend/api.md)                 | trasy Ktor, DTO, kontrakt OpenAPI                                |
| [backend/kotlin.md](backend/kotlin.md)           | każdy kod Kotlin w `backend/`: null, błędy, niezmienniki          |
| [backend/gradle.md](backend/gradle.md)           | pliki `*.gradle.kts`, `gradle.properties`, nowe zadania Gradle   |
| [testing.md](testing.md)                         | każdy test backendu i frontu                                     |
| [frontend/react.md](frontend/react.md)           | dane z API, komponenty astryx, wygląd (propozycja A)             |
| [frontend/components.md](frontend/components.md) | nowy komponent lub plik w `web/src`: nazwy, foldery, podział     |
