# import-budget

Import budżetu państwa (dochody i wydatki, plan i wykonanie) z Trezor API Ministerstwa Finansów oraz szeregów czasowych MF sektora finansów publicznych (budżet państwa, JST, FUS, FER, FP, NFZ, fundusze BGK) z dane.gov.pl. Opis szeregów: [Szeregi czasowe MF](#szeregi-czasowe-mf-danegovpl-zbiór-4315).

## Co robi

`TrezorImport` ([TrezorImport.kt:29](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L29)) działa w dwóch krokach (ADR 0001):

1. `fetch(runId, year, months)` ([TrezorImport.kt:40](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L40)):
   - Przy każdym przebiegu pobiera wszystkie strony słowników działów i dysponentów ([TrezorImport.kt:41](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L41)).
   - Dla Rb-27, potem Rb-28, idzie po miesiącach `months` (domyślnie 1–12). Za zamknięty rok `ImportService` podaje sam grudzień: wykonanie jest narastające, więc grudzień to cały rok, a pozostałe miesiące to ok. 3000 zbędnych zapytań. Trezor ma takie same sprawozdania od 2015 r. Miesiąc, który ma już pozycje w `budget_item`, pomija ([TrezorImport.kt:47](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L47)).
   - Odpowiedź 204 oznacza „miesiąc jeszcze nieopublikowany” i kończy pętlę dla danego sprawozdania ([TrezorImport.kt:55](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L55)). Błąd też kończy pętlę: dalsze miesiące by nie przeszły (np. limit zapytań), a następny przebieg zacznie od tego miesiąca ([TrezorImport.kt:60](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L60)).
   - Strony pobiera do momentu, gdy `links[0].next` jest pusty ([TrezorImport.kt:99](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L99), [TrezorImport.kt:142](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L142)).
   - Zwraca listę pobranych okresów (sprawozdanie, miesiąc).
2. `derive(runId, year, periods)` ([TrezorImport.kt:70](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L70)): bez zapytań. Dla każdego okresu sprawdza komplet stron (numery 1..n, każda poza ostatnią wskazuje następną, [TrezorImport.kt:81](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L81)), parsuje wiersze na `BudgetItem` i zastępuje miesiąc w jednej transakcji. Domyślnie (`rederive`) przelicza wszystkie 24 okresy roku ([TrezorImport.kt:152](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L152)).

Pozycja ma pełną klasyfikację: dysponent, część, dział, rozdział, paragraf, `plan` i `executed` ([TrezorImport.kt:124](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L124); klasa [BudgetItem.kt](../domain/src/main/kotlin/pl/panstworp/domain/BudgetItem.kt)). Wykonanie to pole `dochody_wykonane` dla Rb-27 i `wykonanie` dla Rb-28 ([TrezorImport.kt:137](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L137)). `aggregate = true` ma pozycja dysponenta nadrzędnego (takiego, który w słowniku dysponentów jest czyimś `id_dysp_nadrz` i jest aktywny w roku, [TrezorImport.kt:117](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L117)). Jego sprawozdanie zbiorcze powtarza kwoty podległych, więc widoki je pomijają.

## Źródło

Trezor API MF, `https://trezor-api.mf.gov.pl/api/v1` (parametr `baseUrl`, [TrezorImport.kt:34](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L34)). REST/JSON, bez klucza.

| Zapytanie | Zasób w `raw_response` (`source = trezor`) |
|---|---|
| `/slownik/dzialy?limit=500&page={p}` | `dictionary/divisions/{p}` |
| `/slownik/dysponenci?limit=500&page={p}` | `dictionary/disposers/{p}` |
| `/sprawozdania-RB27?rok={r}&miesiac={m}&limit=500&page={p}` | `rb27/{r}/{mm}/{p}` |
| `/sprawozdania-RB28?rok={r}&miesiac={m}&limit=500&page={p}` | `rb28/{r}/{mm}/{p}` |

Adresy: [TrezorImport.kt:52](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L52), [TrezorImport.kt:102](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L102); nazwa zasobu: [TrezorImport.kt:153](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L153).

- Parametry `rok`, `miesiac`, `limit`, `page`. `limit` jest wymagany, od 1 do 500 ([specyfikacja Trezor API](https://trezor-api.mf.gov.pl/dev/index.html)); kod używa maksimum ([TrezorImport.kt:151](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L151)).
- Kwoty w zł, narastająco od początku roku; `plan` to plan po zmianach ([V7__budget.sql:2](../persistence/src/main/resources/db/migration/V7__budget.sql#L2), [BudgetItem.kt:10](../domain/src/main/kotlin/pl/panstworp/domain/BudgetItem.kt#L10)).
- Limit zapytań: 200 na minutę i 5000 na godzinę na adres IP ([specyfikacja Trezor API](https://trezor-api.mf.gov.pl/dev/index.html); nagłówki `x-rate-limit-*` pokazują okno godzinne). Aplikacja ustawia odstęp 750 ms dla tego hosta, czyli 80 na minutę i 4800 na godzinę ([Application.kt:42](../api/src/main/kotlin/pl/panstworp/api/Application.kt#L42)).
- Wolumen: kod go nie mierzy. Według komentarza w [api.http:29](../http/api.http#L29) pierwszy pełny import roku trwa ok. 35 min przez limit zapytań.

## Co zapisuje

- `raw_response`: strony słowników i sprawozdań.
- `budget_item` przez `BudgetRepository.replaceMonth` ([ExposedBudgetRepository.kt:17](../persistence/src/main/kotlin/pl/panstworp/persistence/repositories/ExposedBudgetRepository.kt#L17); tabela [BudgetTables.kt:7](../persistence/src/main/kotlin/pl/panstworp/persistence/tables/BudgetTables.kt#L7), migracja [V7__budget.sql:4](../persistence/src/main/resources/db/migration/V7__budget.sql#L4)). Każda pozycja wskazuje stronę, z której pochodzi (`raw_response_id`).
- `import_error`: klucz okresu, np. `Rb-27 09/2026` ([TrezorImport.kt:156](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L156)).

Z `budget_item` i kopii słownika działów liczą się widoki SQL czytane przez API (`/api/budget/{year}`): `budget_monthly_total` (miesiąc tylko z oboma sprawozdaniami), `budget_revenue_by_source`, `budget_division_name` (nazwy działów z najnowszej strony 1 słownika w `raw_response`), `budget_expenditure_by_division` ([V7__budget.sql:23](../persistence/src/main/resources/db/migration/V7__budget.sql#L23), [V7__budget.sql:46](../persistence/src/main/resources/db/migration/V7__budget.sql#L46), [V7__budget.sql:69](../persistence/src/main/resources/db/migration/V7__budget.sql#L69), [V7__budget.sql:81](../persistence/src/main/resources/db/migration/V7__budget.sql#L81)).

Trasa `/api/budget/history` zestawia lata: dla każdego roku najnowszy miesiąc z `budget_monthly_total` (dla zamkniętego roku grudzień) oraz źródła dochodów (`budget_revenue_by_source`) i wydatki według działów (`budget_expenditure_by_division`) za ten miesiąc. Suma działów równa się wydatkom ogółem z definicji (te same wiersze Rb-28), co test sprawdza dla każdego roku na wypadek zmian w widokach (np. mapowania kodów z #27); na danych 2015–2026 rozjazd wynosi 0 zł. Mapowanie źródeł z V7 sprawdzone na 2015 r. (dochody 289,1 mld zł, wydatki 331,7, deficyt 42,6, VAT 123,1, zgodnie ze sprawozdaniem z wykonania budżetu).

Widok `budget_transfer` ([V8__budget_transfer.sql](../persistence/src/main/resources/db/migration/V8__budget_transfer.sql), trasa `/api/budget/{year}/transfers`) zbiera z Rb-28 transfery do FUS, FER (KRUS), FEP, NFZ, na świadczenia zlecone ZUS i KRUS oraz subwencję i dotacje celowe dla JST, bez sprawozdań zbiorczych. Kody są według klasyfikacji 2026; od 2027 trzeba je zmapować na nowe paragrafy (#27).

## Jak uruchomić

- Ręcznie, tylko z localhost: `POST /api/import-runs?source=budget&year=2026` ([api.http:30](../http/api.http#L30)). `ImportService` wykonuje `fetch`, potem `derive` tylko dla pobranych okresów ([ImportService.kt:149](../api/src/main/kotlin/pl/panstworp/api/services/ImportService.kt#L149)).
- Rok zamknięty (np. `year=2015`): tylko grudzień, ok. 300 stron i 4 minuty na rok. Lata 2015–2025 trzeba zaimportować raz ręcznie, rok po roku (import nocny bierze tylko `IMPORT_YEAR`).
- `&rederive=true`: `derive` dla wszystkich 24 okresów roku z zapisanych kopii.
- Co noc o 3:00 jako trzeci krok `source=all`, po Sejmie i ELI. Rok z `IMPORT_YEAR`, domyślnie 2026, a nie z zegara ([AppConfig.kt:30](../api/src/main/kotlin/pl/panstworp/api/config/AppConfig.kt#L30)).
- Testy: moduł nie ma własnych testów. `BudgetImportApiTest` w `backend/api` importuje nagrany rok 2026 do 204 w październiku oraz przycięte grudnie 2025 i 2015 (starszy układ pól) (`api/src/test/resources/recordings/trezor/`). Pełny rok to ok. 300 stron, więc zgodność sum ze sprawozdaniem MF sprawdzono raz na żywych danych, a nie w teście.

## Ograniczenia i znane problemy

- Zapisany miesiąc nie jest pobierany ponownie, więc korekty MF w opublikowanym miesiącu przepadają ([TrezorImport.kt:46](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L46)).
- Miesiąc pobrany, ale niewyprowadzony (błąd w `derive`), nie ma pozycji w `budget_item`, więc następny przebieg pobierze go ponownie.
- Przerwany w połowie miesiąc zostawia w `raw_response` część stron. Kontrola kompletu w `derive` zgłosi wtedy błąd „brak strony sprawozdania” albo „niepełne stronicowanie”.
- Słowniki są pobierane w całości przy każdym przebiegu.
- Widok nazw działów zakłada, że słownik działów mieści się na jednej stronie ([V7__budget.sql:76](../persistence/src/main/resources/db/migration/V7__budget.sql#L76)).
- Trezor to tylko budżet państwa (Rb-27, Rb-28), bez pierwotnego planu z ustawy budżetowej. Samorządy i fundusze w ujęciu zbiorczym dają szeregi MF (niżej).

## Szeregi czasowe MF (dane.gov.pl, zbiór 4315)

`PublicFinanceSeriesImport` ([PublicFinanceSeriesImport.kt:28](src/main/kotlin/pl/panstworp/importbudget/PublicFinanceSeriesImport.kt#L28)), źródło `mf-series`, też w dwóch krokach (ADR 0001). Plik XLSX czyta Apache POI (ADR 0002).

1. `fetch(runId)` ([PublicFinanceSeriesImport.kt:36](src/main/kotlin/pl/panstworp/importbudget/PublicFinanceSeriesImport.kt#L36)): pobiera listę zasobów zbioru (`https://api.dane.gov.pl/1.4/datasets/4315/resources?sort=-data_date&per_page=10`, zasób `dataset/4315/resources`) i bierze pierwszy plik XLSX. MF przy każdej publikacji wstawia nowy zasób z nowym adresem i `data_date`, więc plik zapisujemy jako `series/{data_date}/{id zasobu}` i pobieramy tylko wtedy, gdy takiego jeszcze nie ma ([PublicFinanceSeriesImport.kt:45](src/main/kotlin/pl/panstworp/importbudget/PublicFinanceSeriesImport.kt#L45)). Odpowiedź, która nie jest ZIP-em (np. strona HTML z kodem 200), to błąd rekordu, a następny przebieg pobierze plik ponownie.
2. `derive(runId)` ([PublicFinanceSeriesImport.kt:53](src/main/kotlin/pl/panstworp/importbudget/PublicFinanceSeriesImport.kt#L53)): bez zapytań. Z najnowszego zapisanego pliku (najpóźniejsza `data_date`) czyta arkusze z nagłówkiem „podmiot | wyszczególnienie | jednostka | I kw. RRRR …” ([PublicFinanceSeriesImport.kt:120](src/main/kotlin/pl/panstworp/importbudget/PublicFinanceSeriesImport.kt#L120)) i zastępuje całą tabelę `public_finance_series` w jednej transakcji (plik ma zawsze pełną historię). Potem samokontrola udziałów JST (niżej). Plik ma ok. 135 kB, więc `derive` idzie przy każdym przebiegu, także bez nowego pliku.

Plik (stan z 2026-11-02): arkusze BP (od I kw. 2004, mln zł), JST (od I kw. 2008, mld zł), FUS, FER, FP, NFZ (od I kw. 2009, mln zł), BGK (6 funduszy, od I kw. 2020, mln zł). **Wartości są kwartalne, nie narastające**: rok to suma czterech kwartałów (NFZ 2025: przychody 213,66 mld zł, składki 170,19 mld zł; JST 2025: udział w PIT 173,45 mld zł). „b.d.” to brak rekordu, nie zero.

Arkusz JST ma pozycje: dochody ogółem, dochody własne, podatek dochodowy od osób prawnych, podatek dochodowy od osób fizycznych (to udziały JST w CIT i PIT), dotacje celowe, dotacje rozwojowe, dotacje §§ 205 i 625, subwencja ogólna, wydatki ogółem, wydatki majątkowe, wydatki bieżące, w tym wynagrodzenia z pochodnymi, wynik.

Zapis: `public_finance_series` (podmiot = nazwa arkusza, `position` = numer wiersza, kwartał, wartość w jednostce ze źródła, `raw_response_id`; migracja `V12__public_finance_series.sql`). API: `GET /api/public-finance/entities/{entity}`. Ręcznie: `POST /api/import-runs?source=public_finance`; co noc w `source=all` po budżecie.

### Samokontrola udziałów JST w PIT i CIT

`jstShareMismatches` ([PublicFinanceSeriesImport.kt:100](src/main/kotlin/pl/panstworp/importbudget/PublicFinanceSeriesImport.kt#L100)) porównuje udziały przekazane według Rb-27 budżetu państwa (rozdziały 75621, 75622, 75623, 75640; § 001x = PIT, § 002x = CIT; narastająco do końca marca, czerwca, września, grudnia) z sumą kwartałów arkusza JST. Tolerancja 0,1 mld zł, bo arkusz jest w mld zł. Rozbieżność idzie do logu jako ostrzeżenie (nie do przebiegu ani interfejsu): oznacza zwykle zmianę rozdziałów udziałów w klasyfikacji (np. 75640 od 2025 r.). Okres bez kompletu kwartałów w szeregach jest pomijany.

Metropolia (rozdział 75634) jest poza porównaniem: MF nie liczy jej do JST w szeregach. Różnica PIT 2018–2025 to dokładnie jej udział (2025: 0,615 mld zł). Na danych 2015 – III kw. 2026 (sprawdzone 2026-12-11) bez metropolii wszystkie 26 okresów zgadza się co do 0,012 mld zł.

## Inflacja: CPI z GUS BDL

`ConsumerPriceImport` ([ConsumerPriceImport.kt:28](src/main/kotlin/pl/panstworp/importbudget/ConsumerPriceImport.kt#L28)), źródło `gus-bdl`, w dwóch krokach (ADR 0001). Wskaźnik cen towarów i usług konsumpcyjnych „ogółem”, rok do roku, do przeliczenia budżetu na ceny stałe (#87). Research: [docs/research/inflacja-cpi-gus-bdl.md](../../docs/research/inflacja-cpi-gus-bdl.md).

1. `fetch(runId)` ([ConsumerPriceImport.kt:36](src/main/kotlin/pl/panstworp/importbudget/ConsumerPriceImport.kt#L36)): dwa zapytania przy każdym przebiegu. Lista zmiennych tematu kwartalnego P4635 (`https://bdl.stat.gov.pl/api/v1/variables?subject-id=P4635&format=json&page-size=100`, zasób `variables/P4635`), a potem dane dla Polski: średnia roczna (zmienna 217230, do 2025 r.) i zmienne kwartalne „ogółem - analogiczny okres poprzedniego roku = 100” z listy, w jednym zapytaniu `data/by-unit/000000000000?var-id=…` (zasób `cpi`).
2. `derive(runId)` ([ConsumerPriceImport.kt:46](src/main/kotlin/pl/panstworp/importbudget/ConsumerPriceImport.kt#L46)): bez zapytań. `parseConsumerPrices` ([ConsumerPriceImport.kt:92](src/main/kotlin/pl/panstworp/importbudget/ConsumerPriceImport.kt#L92)) czyta najnowsze odpowiedzi obu zasobów i zastępuje całą tabelę `consumer_price_index` w jednej transakcji. Wartość z `attrId` innym niż 1 pomija.

Zapis: `consumer_price_index` (rok, kwartał, gdzie 0 to średnia roczna, wskaźnik, `raw_response_id`; migracja `V13__consumer_price_index.sql`). API: pole `inflation` w `GET /api/budget/history`, w którym rok bez średniej rocznej dostaje średnią kwartałów od I (`BudgetService`, `inflationYears`). Ręcznie: `POST /api/import-runs?source=inflation`; co noc w `source=all` po szeregach MF.

GUS BDL to inne źródło niż MF, ale import siedzi tutaj, bo służy budżetowi. Gdy BDL dojdzie do kolejnych obszarów (np. #80), warto go wydzielić do `import-gus`.
