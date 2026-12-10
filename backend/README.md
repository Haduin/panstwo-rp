# backend

Kotlin, Ktor, Exposed, Koin. Moduły Gradle ([settings.gradle.kts](settings.gradle.kts)):

| Moduł | Rola |
|---|---|
| `domain` | Typy i reguły bez I/O: proces legislacyjny, etapy, status projektu, OSR z samokontrolami, pozycja budżetu. |
| `persistence` | Tabele Exposed, repozytoria (`RawResponses`, `ImportRuns`, `Processes`, `Parliament`, `Budget`), migracje Flyway z widokami budżetu. |
| [`import-core`](import-core/README.md) | `SourceClient` / `JdkSourceClient` (HTTP, `User-Agent`, odstęp między zapytaniami), `RawFetcher` (zapis surowej odpowiedzi), `PdfText`, `ImportLog`. |
| [`import-sejm`](import-sejm/README.md) | `SejmImport`: procesy legislacyjne z API Sejmu, PDF druku z OSR i podpisami, DOCX z tekstem projektu; `OsrParser`, `SponsorParser`. `MpImport`: posłowie, kluby, komisje, głosowania imienne. |
| [`import-eli`](import-eli/README.md) | `EliImport`: ustawy, akty zmieniane i akty przywołane z API ELI. |
| [`import-budget`](import-budget/README.md) | `TrezorImport`: sprawozdania Rb-27 i Rb-28 z Trezor API MF. |
| `api` | Aplikacja Ktor: trasy REST, kontrakt OpenAPI, Koin, `ImportService`, `NightlyImport`. |

Jak uruchomić backend i testy: [README.md w katalogu głównym](../README.md). Standardy: [docs/standards/backend/import.md](../docs/standards/backend/import.md).

## Przepływ danych importów

![Przepływ danych importów](../docs/diagramy/przeplyw-importow.png)
[wersja HTML](../docs/diagramy/przeplyw-importow.html)

1. **Wyzwalacz** (moduł `api`).
   - `NightlyImport` uruchamia `ImportService.start(ALL, …, "nightly")` co dobę o 3:00 czasu warszawskiego ([NightlyImport.kt:19](api/src/main/kotlin/pl/panstworp/api/NightlyImport.kt#L19), [NightlyImport.kt:29](api/src/main/kotlin/pl/panstworp/api/NightlyImport.kt#L29)). Kadencja z `IMPORT_TERM`, domyślnie `DEFAULT_TERM = 10` ([Main.kt:64](api/src/main/kotlin/pl/panstworp/api/Main.kt#L64), [Routes.kt:21](api/src/main/kotlin/pl/panstworp/api/Routes.kt#L21)), rok z `IMPORT_YEAR`, domyślnie 2026 ([Main.kt:63](api/src/main/kotlin/pl/panstworp/api/Main.kt#L63)). Przy starcie aplikacji nic się nie importuje.
   - Ręcznie: `POST /api/import-runs?source=sejm|eli|budget|all&term=&year=&rederive=` tylko z localhost ([Routes.kt:108](api/src/main/kotlin/pl/panstworp/api/Routes.kt#L108)); przykłady w [http/api.http](http/api.http). Stan przebiegów: `GET /api/import-runs`.
   - `ImportService` ([ImportService.kt:25](api/src/main/kotlin/pl/panstworp/api/ImportService.kt#L25)) zakłada przebieg w `import_run`, uruchamia import w tle i pozwala na jeden import naraz. Drugi dostaje 409, a nocny jest wtedy pomijany. `ALL` to posłowie (`mps`), Sejm, ELI i budżet po kolei; błąd jednego źródła nie zatrzymuje pozostałych ([ImportService.kt:53](api/src/main/kotlin/pl/panstworp/api/ImportService.kt#L53)).
2. **Pobranie** (`fetch` w module `import-*`). Moduł buduje adres i nazwę zasobu, a `RawFetcher` z `import-core` pobiera przez `JdkSourceClient` i zapisuje odpowiedź w `raw_response`, także nieudaną ([ADR 0001](../docs/adr/0001-surowe-odpowiedzi-jako-zrodlo-prawdy.md)).
3. **Wyprowadzenie** (`derive` w module `import-*`). Moduł czyta najnowsze udane kopie z `raw_response` i zapisuje dane domenowe przez repozytoria z `persistence`. Ten krok nie wysyła zapytań; `rederive=true` uruchamia tylko jego.
4. **Odczyt** (`api`). Trasy `/api/processes`, `/api/processes/{term}/{number}`, `/api/budget/{year}` i `/api/budget/{year}/transfers` czytają tabele domenowe i widoki budżetu.

| Moduł | Źródło | Zasoby w `raw_response` (`source`) | Tabele domenowe |
|---|---|---|---|
| `import-sejm` | `api.sejm.gov.pl/sejm/term{N}/…` | `sejm`: `processes/…`, `process/…`, `print/…`, `bill-text/…` | `legislative_process`, `stage`, `osr`, `osr_row`, `sponsor` |
| `import-sejm` (`MpImport`) | `api.sejm.gov.pl/sejm/term{N}/MP`, `clubs`, `committees`, `votings/…` | `sejm`: `mp/…`, `clubs/…`, `committees/…`, `votings/…`, `voting-sitting/…`, `voting/…` | `person`, `person_role`, `club`, `club_member`, `committee`, `committee_member`, `voting`, `vote` |
| `import-eli` | `api.sejm.gov.pl/eli/acts/…` | `eli`: `act/{eli}` | `legal_act`, `amendment`, `citation` |
| `import-budget` | `trezor-api.mf.gov.pl/api/v1/…` | `trezor`: `dictionary/…`, `rb27/…`, `rb28/…` | `budget_item` (+ widoki `budget_*`) |

Kolejność ma znaczenie: wnioskodawców projektów poselskich `import-sejm` dopasowuje do posłów zapisanych przez `MpImport`, a `import-eli` korzysta z procesów (`legislative_process.eli`) i tekstów projektów zapisanych przez `import-sejm`. Wszystkie moduły zapisują błędy rekordów w `import_error`.

## Nowe źródło

Wzorem istniejących modułów: nowy moduł `import-<źródło>` zależny od `import-core`, klasa z `fetch` (tylko `RawFetcher`) i `derive` (tylko `RawResponses.latest*`), nazwy zasobów z jednej funkcji, błąd rekordu przez `runs.addError`. Potem wpis w Koin ([Main.kt:93](api/src/main/kotlin/pl/panstworp/api/Main.kt#L93)), wartość w `ImportSource` i `ImportSourceDto` ([Dto.kt:163](api/src/main/kotlin/pl/panstworp/api/Dto.kt#L163)) i gałąź w `ImportService.run` ([ImportService.kt:81](api/src/main/kotlin/pl/panstworp/api/ImportService.kt#L81)). Reguły: [docs/standards/backend/import.md](../docs/standards/backend/import.md).
