# import-budget

Import budżetu państwa (dochody i wydatki, plan i wykonanie) z Trezor API Ministerstwa Finansów.

## Co robi

`TrezorImport` ([TrezorImport.kt:29](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L29)) działa w dwóch krokach (ADR 0001):

1. `fetch(runId, year)` ([TrezorImport.kt:40](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L40)):
   - Przy każdym przebiegu pobiera wszystkie strony słowników działów, dysponentów, paragrafów i rozdziałów ([TrezorImport.kt:41](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L41)). Paragrafy i rozdziały mają okres obowiązywania (`aktywny_od`, `aktywny_do`), potrzebny od 2027 r., gdy MF zmienia klasyfikację.
   - Dla Rb-27, potem Rb-28, idzie po miesiącach 1–12. Miesiąc, który ma już pozycje w `budget_item`, pomija ([TrezorImport.kt:50](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L50)).
   - Odpowiedź 204 oznacza „miesiąc jeszcze nieopublikowany” i kończy pętlę dla danego sprawozdania ([TrezorImport.kt:58](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L58)). Błąd też kończy pętlę: dalsze miesiące by nie przeszły (np. limit zapytań), a następny przebieg zacznie od tego miesiąca ([TrezorImport.kt:63](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L63)).
   - Strony pobiera do momentu, gdy `links[0].next` jest pusty ([TrezorImport.kt:102](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L102), [TrezorImport.kt:145](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L145)).
   - Zwraca listę pobranych okresów (sprawozdanie, miesiąc).
2. `derive(runId, year, periods)` ([TrezorImport.kt:73](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L73)): bez zapytań. Dla każdego okresu sprawdza komplet stron (numery 1..n, każda poza ostatnią wskazuje następną, [TrezorImport.kt:84](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L84)), parsuje wiersze na `BudgetItem` i zastępuje miesiąc w jednej transakcji. Domyślnie (`rederive`) przelicza wszystkie 24 okresy roku ([TrezorImport.kt:155](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L155)).

Pozycja ma pełną klasyfikację: dysponent, część, dział, rozdział, paragraf, `plan` i `executed` ([TrezorImport.kt:127](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L127); klasa [BudgetItem.kt](../domain/src/main/kotlin/pl/panstworp/domain/BudgetItem.kt)). Wykonanie to pole `dochody_wykonane` dla Rb-27 i `wykonanie` dla Rb-28 ([TrezorImport.kt:140](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L140)). `aggregate = true` ma pozycja dysponenta nadrzędnego (takiego, który w słowniku dysponentów jest czyimś `id_dysp_nadrz` i jest aktywny w roku, [TrezorImport.kt:120](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L120)). Jego sprawozdanie zbiorcze powtarza kwoty podległych, więc widoki je pomijają.

## Źródło

Trezor API MF, `https://trezor-api.mf.gov.pl/api/v1` (parametr `baseUrl`, [TrezorImport.kt:34](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L34)). REST/JSON, bez klucza.

| Zapytanie | Zasób w `raw_response` (`source = trezor`) |
|---|---|
| `/slownik/dzialy?limit=500&page={p}` | `dictionary/divisions/{p}` |
| `/slownik/dysponenci?limit=500&page={p}` | `dictionary/disposers/{p}` |
| `/slownik/paragrafy?limit=500&page={p}` | `dictionary/paragraphs/{p}` |
| `/slownik/rozdzialy?limit=500&page={p}` | `dictionary/chapters/{p}` |
| `/sprawozdania-RB27?rok={r}&miesiac={m}&limit=500&page={p}` | `rb27/{r}/{mm}/{p}` |
| `/sprawozdania-RB28?rok={r}&miesiac={m}&limit=500&page={p}` | `rb28/{r}/{mm}/{p}` |

Adresy: [TrezorImport.kt:55](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L55), [TrezorImport.kt:105](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L105); nazwa zasobu: [TrezorImport.kt:156](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L156).

- Parametry `rok`, `miesiac`, `limit`, `page`. `limit` jest wymagany, od 1 do 500 ([specyfikacja Trezor API](https://trezor-api.mf.gov.pl/dev/index.html)); kod używa maksimum ([TrezorImport.kt:154](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L154)).
- Kwoty w zł, narastająco od początku roku; `plan` to plan po zmianach ([V7__budget.sql:2](../persistence/src/main/resources/db/migration/V7__budget.sql#L2), [BudgetItem.kt:10](../domain/src/main/kotlin/pl/panstworp/domain/BudgetItem.kt#L10)).
- Limit zapytań: 200 na minutę i 5000 na godzinę na adres IP ([specyfikacja Trezor API](https://trezor-api.mf.gov.pl/dev/index.html); nagłówki `x-rate-limit-*` pokazują okno godzinne). Aplikacja ustawia odstęp 750 ms dla tego hosta, czyli 80 na minutę i 4800 na godzinę ([Main.kt:84](../api/src/main/kotlin/pl/panstworp/api/Main.kt#L84)).
- Wolumen: kod go nie mierzy. Według komentarza w [api.http:29](../http/api.http#L29) pierwszy pełny import roku trwa ok. 35 min przez limit zapytań.

## Co zapisuje

- `raw_response`: strony słowników i sprawozdań.
- `budget_item` przez `Budget.replaceMonth` ([Budget.kt:31](../persistence/src/main/kotlin/pl/panstworp/persistence/Budget.kt#L31); tabela [Tables.kt:123](../persistence/src/main/kotlin/pl/panstworp/persistence/Tables.kt#L123), migracja [V7__budget.sql:4](../persistence/src/main/resources/db/migration/V7__budget.sql#L4)). Każda pozycja wskazuje stronę, z której pochodzi (`raw_response_id`).
- `import_error`: klucz okresu, np. `Rb-27 09/2026` ([TrezorImport.kt:159](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L159)).

Z `budget_item` i kopii słowników liczą się widoki SQL czytane przez API (`/api/budget/{year}`):

- `budget_monthly_total`: miesiąc tylko z oboma sprawozdaniami ([V7__budget.sql:23](../persistence/src/main/resources/db/migration/V7__budget.sql#L23)).
- `budget_classification`: kody działów, rozdziałów i paragrafów z nazwą i okresem obowiązywania, z najnowszej kopii każdej strony słownika ([V8__budget_classification_by_year.sql](../persistence/src/main/resources/db/migration/V8__budget_classification_by_year.sql)).
- `budget_revenue_by_source`: źródło dochodu (VAT, akcyza, CIT, PIT, inne) z tabeli `budget_revenue_source_map` dla roku pozycji. Plan podatków MF księguje w rozdziałach 75690–75693, wykonanie w paragrafach. Do 2026 r. VAT to paragraf `014`, od 2027 r. `101` (akcyza `105–107`, CIT `120`, PIT `110–115`, `117`). Rozdział ma pierwszeństwo przed paragrafem.
- `budget_expenditure_by_division`: wydatki według działów z nazwą działu obowiązującą w danym roku.

Nowa klasyfikacja to nowe wiersze w `budget_revenue_source_map` (migracja), bez zmiany widoku. Test `BudgetImportApiTest` sprawdza, że każdy kod z tej tabeli jest w nagranym słowniku Trezora w każdym roku, dla którego go mapujemy, i ma pasującą nazwę.

## Jak uruchomić

- Ręcznie, tylko z localhost: `POST /api/import-runs?source=budget&year=2026` ([api.http:30](../http/api.http#L30)). `ImportService` wykonuje `fetch`, potem `derive` tylko dla pobranych okresów ([ImportService.kt:91](../api/src/main/kotlin/pl/panstworp/api/ImportService.kt#L91)).
- `&rederive=true`: `derive` dla wszystkich 24 okresów roku z zapisanych kopii.
- Co noc o 3:00 jako trzeci krok `source=all`, po Sejmie i ELI. Rok z `IMPORT_YEAR`, domyślnie 2026, a nie z zegara ([Main.kt:63](../api/src/main/kotlin/pl/panstworp/api/Main.kt#L63)).
- Testy: moduł nie ma własnych testów. `BudgetImportApiTest` w `backend/api` importuje nagrany rok 2026 do 204 w październiku i sprawdza mapowanie źródeł dochodów ze słownikami paragrafów i rozdziałów pobranymi 2026-12-09 (z kodami od 2027 r.) (`api/src/test/resources/recordings/trezor/`). Danych Rb-27 za 2027 r. jeszcze nie ma (pierwsze ok. lutego–marca 2027), więc widok dla 2027 nie jest sprawdzony na prawdziwych pozycjach.

## Ograniczenia i znane problemy

- Zapisany miesiąc nie jest pobierany ponownie, więc korekty MF w opublikowanym miesiącu przepadają ([TrezorImport.kt:49](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L49)).
- Miesiąc pobrany, ale niewyprowadzony (błąd w `derive`), nie ma pozycji w `budget_item`, więc następny przebieg pobierze go ponownie.
- Przerwany w połowie miesiąc zostawia w `raw_response` część stron. Kontrola kompletu w `derive` zgłosi wtedy błąd „brak strony sprawozdania” albo „niepełne stronicowanie”.
- Słowniki są pobierane w całości przy każdym przebiegu.
- Gdy słownik skurczy się o stronę, stara ostatnia strona zostaje w `budget_classification`.
- Mapowanie od 2027 r. jest ułożone według nazw paragrafów w słowniku. Nie jest jeszcze porównane ze sprawozdaniem operatywnym MF, tak jak mapowanie 2026 r.
- Tylko budżet państwa (Rb-27, Rb-28). Bez samorządów, funduszy i pierwotnego planu z ustawy budżetowej.
