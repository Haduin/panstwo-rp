# backend

Kotlin, Ktor, Exposed, Koin. Moduły Gradle ([settings.gradle.kts](settings.gradle.kts)):

| Moduł | Rola |
|---|---|
| `domain` | Typy i reguły bez I/O: proces legislacyjny, etapy, status projektu, OSR z samokontrolami, pozycja budżetu. |
| `persistence` | `database/` (konfiguracja, pula Hikari, migracje Flyway, transakcje `suspend`), `tables/` (tabele Exposed według obszarów), `repositories/` (interfejs `XRepository` i implementacja `ExposedXRepository`: surowe odpowiedzi, przebiegi importu, procesy, Sejm, rząd, budżet). |
| [`import-core`](import-core/README.md) | `SourceClient` / `JdkSourceClient` (HTTP, `User-Agent`, odstęp między zapytaniami), `RawFetcher` (zapis surowej odpowiedzi), `PdfText`, `ImportLog`. |
| [`import-sejm`](import-sejm/README.md) | `SejmImport`: procesy legislacyjne z API Sejmu, PDF druku z OSR i podpisami, DOCX z tekstem projektu; `OsrParser`, `SponsorParser`. `MpImport`: posłowie, kluby, komisje, głosowania imienne. |
| [`import-eli`](import-eli/README.md) | `EliImport`: ustawy, akty zmieniane i akty przywołane z API ELI. |
| [`import-budget`](import-budget/README.md) | `TrezorImport`: sprawozdania Rb-27 i Rb-28 z Trezor API MF. `PublicFinanceSeriesImport`: szeregi czasowe MF (dane.gov.pl). `ConsumerPriceImport`: inflacja (CPI) z GUS BDL. |
| `api` | Aplikacja Ktor: `Application.kt` (wejście i `module`), `config/`, `plugins/` (serializacja, logi, `StatusPages`, OpenAPI, routing, baza), `di/` (moduł Koin), `routes/` (trasy według obszarów), `models/` (DTO i mapowanie), `services/` (logika tras, `ImportService`, `NightlyImport`). |

Jak uruchomić backend i testy: [README.md w katalogu głównym](../README.md). Standardy: [docs/standards/backend/import.md](../docs/standards/backend/import.md).

## Przepływ danych importów

![Przepływ danych importów](../docs/diagramy/przeplyw-importow.png)
[wersja HTML](../docs/diagramy/przeplyw-importow.html)

1. **Wyzwalacz** (moduł `api`).
   - `NightlyImport` uruchamia `ImportService.start(ALL, …, ImportMode.NIGHTLY)` co dobę o 3:00 czasu warszawskiego ([NightlyImport.kt:14](api/src/main/kotlin/pl/panstworp/api/services/NightlyImport.kt#L14), [NightlyImport.kt:29](api/src/main/kotlin/pl/panstworp/api/services/NightlyImport.kt#L29)). Kadencja z `IMPORT_TERM`, domyślnie `DEFAULT_TERM = 10` ([AppConfig.kt:29](api/src/main/kotlin/pl/panstworp/api/config/AppConfig.kt#L29), [AppConfig.kt:7](api/src/main/kotlin/pl/panstworp/api/config/AppConfig.kt#L7)), rok z `IMPORT_YEAR`, domyślnie 2026 ([AppConfig.kt:30](api/src/main/kotlin/pl/panstworp/api/config/AppConfig.kt#L30)). Przy starcie aplikacji nic się nie importuje.
   - Ręcznie: `POST /api/import-runs?source=sejm|eli|budget|all&term=&year=&rederive=` tylko z localhost ([ImportRoutes.kt:40](api/src/main/kotlin/pl/panstworp/api/routes/ImportRoutes.kt#L40)); przykłady w [http/api.http](http/api.http). Stan przebiegów: `GET /api/import-runs`.
   - `ImportService` ([ImportService.kt:43](api/src/main/kotlin/pl/panstworp/api/services/ImportService.kt#L43)) zakłada przebieg w `import_run`, uruchamia import w tle i pozwala na jeden import naraz. Drugi dostaje 409, a nocny jest wtedy pomijany. `ALL` to posłowie (`mps`), Sejm, ELI i budżet po kolei; błąd jednego źródła nie zatrzymuje pozostałych ([ImportService.kt:59](api/src/main/kotlin/pl/panstworp/api/services/ImportService.kt#L59)).
2. **Pobranie** (`fetch` w module `import-*`). Moduł buduje adres i nazwę zasobu, a `RawFetcher` z `import-core` pobiera przez `JdkSourceClient` i zapisuje odpowiedź w `raw_response`, także nieudaną ([ADR 0001](../docs/adr/0001-surowe-odpowiedzi-jako-zrodlo-prawdy.md)).
3. **Wyprowadzenie** (`derive` w module `import-*`). Moduł czyta najnowsze udane kopie z `raw_response` i zapisuje dane domenowe przez repozytoria z `persistence`. Ten krok nie wysyła zapytań; `rederive=true` uruchamia tylko jego.
4. **Odczyt** (`api`). Trasy `/api/processes`, `/api/processes/{term}/{number}`, `/api/budget/{year}` i `/api/budget/{year}/transfers` czytają tabele domenowe i widoki budżetu.

| Moduł | Źródło | Zasoby w `raw_response` (`source`) | Tabele domenowe |
|---|---|---|---|
| `import-sejm` | `api.sejm.gov.pl/sejm/term{N}/…` | `sejm`: `processes/…`, `process/…`, `print/…`, `bill-text/…` | `legislative_process`, `stage`, `osr`, `osr_row`, `sponsor` |
| `import-sejm` (`MpImport`) | `api.sejm.gov.pl/sejm/term{N}/MP`, `clubs`, `committees`, `votings/…` | `sejm`: `mp/…`, `clubs/…`, `committees/…`, `votings/…`, `voting-sitting/…`, `voting/…` | `person`, `person_role`, `club`, `club_member`, `committee`, `committee_member`, `voting`, `vote` |
| `import-eli` | `api.sejm.gov.pl/eli/acts/…` | `eli`: `act/{eli}` | `legal_act`, `amendment`, `citation` |
| `import-budget` | `trezor-api.mf.gov.pl/api/v1/…` | `trezor`: `dictionary/…`, `rb27/…`, `rb28/…` | `budget_item` (+ widoki `budget_*`) |
| `import-budget` (`PublicFinanceSeriesImport`) | `api.dane.gov.pl/1.4/datasets/4315/…` | `mf-series`: `dataset/4315/resources`, `series/…` | `public_finance_series` |
| `import-budget` (`ConsumerPriceImport`) | `bdl.stat.gov.pl/api/v1/…` | `gus-bdl`: `variables/P4635`, `cpi` | `consumer_price_index` |

Kolejność ma znaczenie: wnioskodawców projektów poselskich `import-sejm` dopasowuje do posłów zapisanych przez `MpImport`, a `import-eli` korzysta z procesów (`legislative_process.eli`) i tekstów projektów zapisanych przez `import-sejm`. Wszystkie moduły zapisują błędy rekordów w `import_error`.

## Nowe źródło

Wzorem istniejących modułów: nowy moduł `import-<źródło>` zależny od `import-core`, klasa z `fetch` (tylko `RawFetcher`) i `derive` (tylko `RawResponseRepository.latest*`), nazwy zasobów z jednej funkcji, rekord w `runs.recordOrNull(log, runId, klucz) { … }`. Potem wpis w Koin ([AppModule.kt:45](api/src/main/kotlin/pl/panstworp/api/di/AppModule.kt#L45)), wartość w `ImportSource` i `ImportSourceDto` ([ImportModels.kt:12](api/src/main/kotlin/pl/panstworp/api/models/ImportModels.kt#L12)) i gałąź w `ImportService.run` ([ImportService.kt:131](api/src/main/kotlin/pl/panstworp/api/services/ImportService.kt#L131)). Reguły: [docs/standards/backend/import.md](../docs/standards/backend/import.md).
