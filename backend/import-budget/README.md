# import-budget

Import budżetu państwa (dochody i wydatki, plan i wykonanie) z Trezor API Ministerstwa Finansów oraz szeregów czasowych MF sektora finansów publicznych (budżet państwa, JST, FUS, FER, FP, NFZ, fundusze BGK) z dane.gov.pl. Opis szeregów: [Szeregi czasowe MF](#szeregi-czasowe-mf-danegovpl-zbiór-4315).

## Co robi

`TrezorImport` ([TrezorImport.kt:30](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L30)) działa w dwóch krokach (ADR 0001):

1. `fetch(runId, year, months)` ([TrezorImport.kt:41](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L41)):
   - Przy każdym przebiegu pobiera wszystkie strony słowników działów, dysponentów, paragrafów i rozdziałów ([TrezorImport.kt:42](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L42)). Działy, rozdziały i paragrafy mają okres obowiązywania (`aktywny_od`, `aktywny_do`): od 2027 r. MF zmienia klasyfikację.
   - Dla Rb-27, potem Rb-28, idzie po miesiącach `months` (domyślnie 1–12). Za zamknięty rok `ImportService` podaje sam grudzień: wykonanie jest narastające, więc grudzień to cały rok, a pozostałe miesiące to ok. 3000 zbędnych zapytań. Trezor ma takie same sprawozdania od 2015 r. Miesiąc, który ma już pozycje w `budget_item`, pomija ([TrezorImport.kt:51](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L51)).
   - Odpowiedź 204 oznacza „miesiąc jeszcze nieopublikowany” i kończy pętlę dla danego sprawozdania ([TrezorImport.kt:59](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L59)). Błąd też kończy pętlę: dalsze miesiące by nie przeszły (np. limit zapytań), a następny przebieg zacznie od tego miesiąca ([TrezorImport.kt:64](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L64)).
   - Strony pobiera do momentu, gdy `links[0].next` jest pusty ([TrezorImport.kt:103](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L103), [TrezorImport.kt:145](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L145)).
   - Zwraca listę pobranych okresów (sprawozdanie, miesiąc).
2. `derive(runId, year, periods)` ([TrezorImport.kt:74](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L74)): bez zapytań. Dla każdego okresu sprawdza komplet stron (numery 1..n, każda poza ostatnią wskazuje następną, [TrezorImport.kt:84](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L84)), parsuje wiersze na `BudgetItem` i zastępuje miesiąc w jednej transakcji. Domyślnie (`rederive`) przelicza wszystkie 24 okresy roku ([TrezorImport.kt:155](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L155)).

Pozycja ma pełną klasyfikację: dysponent, część, dział, rozdział, paragraf, `plan` i `executed` ([TrezorImport.kt:126](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L126); klasa [BudgetItem.kt](../domain/src/main/kotlin/pl/panstworp/domain/BudgetItem.kt)). Wykonanie to pole `dochody_wykonane` dla Rb-27 i `wykonanie` dla Rb-28 ([TrezorImport.kt:139](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L139)). `aggregate = true` ma pozycja dysponenta nadrzędnego (takiego, który w słowniku dysponentów jest czyimś `id_dysp_nadrz` i jest aktywny w roku, [TrezorImport.kt:120](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L120)). Jego sprawozdanie zbiorcze powtarza kwoty podległych, więc widoki je pomijają.

## Źródło

Trezor API MF, `https://trezor-api.mf.gov.pl/api/v1` (parametr `baseUrl`, [TrezorImport.kt:35](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L35)). REST/JSON, bez klucza.

| Zapytanie | Zasób w `raw_response` (`source = trezor`) |
|---|---|
| `/slownik/dzialy?limit=500&page={p}` | `dictionary/divisions/{p}` |
| `/slownik/dysponenci?limit=500&page={p}` | `dictionary/disposers/{p}` |
| `/slownik/paragrafy?limit=500&page={p}` | `dictionary/paragraphs/{p}` |
| `/slownik/rozdzialy?limit=500&page={p}` | `dictionary/chapters/{p}` |
| `/sprawozdania-RB27?rok={r}&miesiac={m}&limit=500&page={p}` | `rb27/{r}/{mm}/{p}` |
| `/sprawozdania-RB28?rok={r}&miesiac={m}&limit=500&page={p}` | `rb28/{r}/{mm}/{p}` |

Adresy: [TrezorImport.kt:56](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L56), [TrezorImport.kt:102](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L102); nazwa zasobu: [TrezorImport.kt:156](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L156).

- Parametry `rok`, `miesiac`, `limit`, `page`. `limit` jest wymagany, od 1 do 500 ([specyfikacja Trezor API](https://trezor-api.mf.gov.pl/dev/index.html)); kod używa maksimum ([TrezorImport.kt:154](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L154)).
- Kwoty w zł, narastająco od początku roku; `plan` to plan po zmianach ([V7__budget.sql:2](../persistence/src/main/resources/db/migration/V7__budget.sql#L2), [BudgetItem.kt:10](../domain/src/main/kotlin/pl/panstworp/domain/BudgetItem.kt#L10)).
- Limit zapytań: 200 na minutę i 5000 na godzinę na adres IP ([specyfikacja Trezor API](https://trezor-api.mf.gov.pl/dev/index.html); nagłówki `x-rate-limit-*` pokazują okno godzinne). Aplikacja ustawia odstęp 750 ms dla tego hosta, czyli 80 na minutę i 4800 na godzinę ([Application.kt:42](../api/src/main/kotlin/pl/panstworp/api/Application.kt#L42)).
- Wolumen: kod go nie mierzy. Według komentarza w [api.http:29](../http/api.http#L29) pierwszy pełny import roku trwa ok. 35 min przez limit zapytań.

## Co zapisuje

- `raw_response`: strony słowników i sprawozdań.
- `budget_item` przez `BudgetRepository.replaceMonth` ([ExposedBudgetRepository.kt:17](../persistence/src/main/kotlin/pl/panstworp/persistence/repositories/ExposedBudgetRepository.kt#L17); tabela [BudgetTables.kt:7](../persistence/src/main/kotlin/pl/panstworp/persistence/tables/BudgetTables.kt#L7), migracja [V7__budget.sql:4](../persistence/src/main/resources/db/migration/V7__budget.sql#L4)). Każda pozycja wskazuje stronę, z której pochodzi (`raw_response_id`).
- `import_error`: klucz okresu, np. `Rb-27 09/2026` ([TrezorImport.kt:159](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L159)).

Z `budget_item` i kopii słowników liczą się widoki SQL czytane przez API (`/api/budget/{year}`):

- `budget_monthly_total`: miesiąc tylko z oboma sprawozdaniami ([V7__budget.sql:23](../persistence/src/main/resources/db/migration/V7__budget.sql#L23)).
- `budget_classification`: kody działów, rozdziałów i paragrafów z nazwą i okresem obowiązywania, z najnowszej kopii każdej strony słownika ([V15__budget_classification_by_year.sql](../persistence/src/main/resources/db/migration/V15__budget_classification_by_year.sql)).
- `budget_revenue_by_source`: źródło dochodu z tabeli `budget_revenue_source_map` dla roku pozycji. Wiersz mapowania wskazuje rozdział, paragraf (trzy pierwsze cyfry) albo oba; pierwszeństwo ma para, potem rozdział, potem paragraf. Plan podatków MF księguje w rozdziałach 75690–75693, wykonanie w paragrafach.
- `budget_jst_tax_share`: udziały JST w PIT i CIT według szczebla, z tego samego mapowania (rozdziały 75621, 75622, 75623, 75634, 75640).
- `budget_expenditure_by_division`: wydatki według działów, z nazwą działu obowiązującą w danym roku (dział 730 to do 2018 r. „Nauka”, później „Szkolnictwo wyższe i nauka”).

| Źródło | Paragrafy do 2026 | Paragrafy od 2027 |
|---|---|---|
| `vat` | 014 | 101 |
| `excise` | 009, 011, 012 | 105, 106, 107 |
| `cit` | 002 | 120 |
| `pit` | 001, 003, 004, 017, 020 | 110–115, 117 |
| `pit_jst_share` | 001 w rozdziałach udziałów | 119 w rozdziałach udziałów |
| `cit_jst_share` | 002 w rozdziałach udziałów | 122 w rozdziałach udziałów |

Następna zmiana klasyfikacji to nowe wiersze w `budget_revenue_source_map` (migracja), bez zmiany widoków.

Trasa `/api/budget/history` zestawia lata: dla każdego roku najnowszy miesiąc z `budget_monthly_total` (dla zamkniętego roku grudzień) oraz źródła dochodów (`budget_revenue_by_source`) i wydatki według działów (`budget_expenditure_by_division`) za ten miesiąc. Suma działów równa się wydatkom ogółem z definicji (te same wiersze Rb-28), co test sprawdza dla każdego roku na wypadek zmian w widokach (np. mapowania kodów z #27); na danych 2015–2026 rozjazd wynosi 0 zł. Mapowanie źródeł do 2026 r. sprawdzone na 2015 r. (dochody 289,1 mld zł, wydatki 331,7, deficyt 42,6, VAT 123,1, zgodnie ze sprawozdaniem z wykonania budżetu).

Widok `budget_transfer` ([V8__budget_transfer.sql](../persistence/src/main/resources/db/migration/V8__budget_transfer.sql), trasa `/api/budget/{year}/transfers`) zbiera z Rb-28 transfery do FUS, FER (KRUS), FEP, NFZ, na świadczenia zlecone ZUS i KRUS oraz subwencję i dotacje celowe dla JST, bez sprawozdań zbiorczych. Kody są według klasyfikacji 2026; od 2027 trzeba je zmapować na nowe paragrafy (nie wchodziło w zakres #27). Bez tego widok za 2027 r. da złe kwoty: np. § 201 to wtedy świadczenia z ubezpieczeń społecznych, a § 641 podróże służbowe, a nie dotacje dla JST.

## Jak uruchomić

- Ręcznie, tylko z localhost: `POST /api/import-runs?source=budget&year=2026` ([api.http:30](../http/api.http#L30)). `ImportService` wykonuje `fetch`, potem `derive` tylko dla pobranych okresów ([ImportService.kt:149](../api/src/main/kotlin/pl/panstworp/api/services/ImportService.kt#L149)).
- Rok zamknięty (np. `year=2015`): tylko grudzień, ok. 300 stron i 4 minuty na rok. Lata 2015–2025 trzeba zaimportować raz ręcznie, rok po roku (import nocny bierze tylko `IMPORT_YEAR`).
- `&rederive=true`: `derive` dla wszystkich 24 okresów roku z zapisanych kopii.
- Co noc o 3:00 jako trzeci krok `source=all`, po Sejmie i ELI. Rok z `IMPORT_YEAR`, domyślnie 2026, a nie z zegara ([AppConfig.kt:30](../api/src/main/kotlin/pl/panstworp/api/config/AppConfig.kt#L30)).
- Testy: moduł nie ma własnych testów. `BudgetImportApiTest` w `backend/api` importuje nagrany rok 2026 do 204 w październiku oraz przycięte grudnie 2025 i 2015 (starszy układ pól) (`api/src/test/resources/recordings/trezor/`). Mapowanie źródeł sprawdza na pełnych słownikach pobranych 2026-12-09: każdy kod musi w mapowanych latach obowiązywać i mieć pasującą nazwę. Pozycje za 2027 r. są w teście wymyślone, bo pierwsze prawdziwe Rb-27 pojawią się ok. lutego–marca 2027. Pełny rok to ok. 300 stron, więc zgodność sum ze sprawozdaniem MF sprawdzono raz na żywych danych, a nie w teście.

## Ograniczenia i znane problemy

- Zapisany miesiąc nie jest pobierany ponownie, więc korekty MF w opublikowanym miesiącu przepadają ([TrezorImport.kt:50](src/main/kotlin/pl/panstworp/importbudget/TrezorImport.kt#L50)).
- Miesiąc pobrany, ale niewyprowadzony (błąd w `derive`), nie ma pozycji w `budget_item`, więc następny przebieg pobierze go ponownie.
- Przerwany w połowie miesiąc zostawia w `raw_response` część stron. Kontrola kompletu w `derive` zgłosi wtedy błąd „brak strony sprawozdania” albo „niepełne stronicowanie”.
- Słowniki są pobierane w całości przy każdym przebiegu.
- Gdy słownik skurczy się o stronę, stara ostatnia strona zostaje w `budget_classification`.
- Mapowanie od 2027 r. jest ułożone według nazw w słowniku. Do sprawdzenia na pierwszym Rb-27 za 2027 r.: czy paragraf ma nadal cztery cyfry i czy udziały JST są w § 119 i 122 w tych samych rozdziałach.
- Trezor to tylko budżet państwa (Rb-27, Rb-28), bez pierwotnego planu z ustawy budżetowej. Samorządy i fundusze w ujęciu zbiorczym dają szeregi MF (niżej).

## Szeregi czasowe MF (dane.gov.pl, zbiór 4315)

`PublicFinanceSeriesImport` ([PublicFinanceSeriesImport.kt:28](src/main/kotlin/pl/panstworp/importbudget/PublicFinanceSeriesImport.kt#L28)), źródło `mf-series`, też w dwóch krokach (ADR 0001). Plik XLSX czyta Apache POI (ADR 0002).

1. `fetch(runId)` ([PublicFinanceSeriesImport.kt:36](src/main/kotlin/pl/panstworp/importbudget/PublicFinanceSeriesImport.kt#L36)): pobiera listę zasobów zbioru (`https://api.dane.gov.pl/1.4/datasets/4315/resources?sort=-data_date&per_page=10`, zasób `dataset/4315/resources`) i bierze pierwszy plik XLSX. MF przy każdej publikacji wstawia nowy zasób z nowym adresem i `data_date`, więc plik zapisujemy jako `series/{data_date}/{id zasobu}` i pobieramy tylko wtedy, gdy takiego jeszcze nie ma ([PublicFinanceSeriesImport.kt:45](src/main/kotlin/pl/panstworp/importbudget/PublicFinanceSeriesImport.kt#L45)). Odpowiedź, która nie jest ZIP-em (np. strona HTML z kodem 200), to błąd rekordu, a następny przebieg pobierze plik ponownie.
2. `derive(runId)` ([PublicFinanceSeriesImport.kt:53](src/main/kotlin/pl/panstworp/importbudget/PublicFinanceSeriesImport.kt#L53)): bez zapytań. Z najnowszego zapisanego pliku (najpóźniejsza `data_date`) czyta arkusze z nagłówkiem „podmiot | wyszczególnienie | jednostka | I kw. RRRR …” ([PublicFinanceSeriesImport.kt:120](src/main/kotlin/pl/panstworp/importbudget/PublicFinanceSeriesImport.kt#L120)) i zastępuje całą tabelę `public_finance_series` w jednej transakcji (plik ma zawsze pełną historię). Potem samokontrola udziałów JST (niżej). Plik ma ok. 135 kB, więc `derive` idzie przy każdym przebiegu, także bez nowego pliku.

Plik (stan z 2026-11-02): arkusze BP (od I kw. 2004, mln zł), JST (od I kw. 2008, mld zł), FUS, FER, FP, NFZ (od I kw. 2009, mln zł), BGK (6 funduszy, od I kw. 2020, mln zł). **Wartości są kwartalne, nie narastające**: rok to suma czterech kwartałów (NFZ 2025: przychody 213,66 mld zł, składki 170,19 mld zł; JST 2025: udział w PIT 173,45 mld zł). „b.d.” to brak rekordu, nie zero.

Arkusz JST ma pozycje: dochody ogółem, dochody własne, podatek dochodowy od osób prawnych, podatek dochodowy od osób fizycznych (to udziały JST w CIT i PIT), dotacje celowe, dotacje rozwojowe, dotacje §§ 205 i 625, subwencja ogólna, wydatki ogółem, wydatki majątkowe, wydatki bieżące, w tym wynagrodzenia z pochodnymi, wynik.

Zapis: `public_finance_series` (podmiot = nazwa arkusza, `position` = numer wiersza, kwartał, wartość w jednostce ze źródła, `raw_response_id`; migracja `V12__public_finance_series.sql`). API: `GET /api/public-finance/entities/{entity}`. Ręcznie: `POST /api/import-runs?source=public_finance`; co noc w `source=all` po budżecie.

### Samokontrola udziałów JST w PIT i CIT

`jstShareMismatches` ([PublicFinanceSeriesImport.kt:100](src/main/kotlin/pl/panstworp/importbudget/PublicFinanceSeriesImport.kt#L100)) porównuje udziały przekazane według Rb-27 budżetu państwa (widok `budget_jst_tax_share` bez metropolii; narastająco do końca marca, czerwca, września, grudnia) z sumą kwartałów arkusza JST. Tolerancja 0,1 mld zł, bo arkusz jest w mld zł. Rozbieżność idzie do logu jako ostrzeżenie (nie do przebiegu ani interfejsu): oznacza zwykle zmianę rozdziałów udziałów w klasyfikacji (np. 75640 od 2025 r.). Okres bez kompletu kwartałów w szeregach jest pomijany.

Metropolia (rozdział 75634) jest poza porównaniem: MF nie liczy jej do JST w szeregach. Różnica PIT 2018–2025 to dokładnie jej udział (2025: 0,615 mld zł). Na danych 2015 – III kw. 2026 (sprawdzone 2026-12-11) bez metropolii wszystkie 26 okresów zgadza się co do 0,012 mld zł.

## Inflacja: CPI z GUS BDL

`ConsumerPriceImport` ([ConsumerPriceImport.kt:28](src/main/kotlin/pl/panstworp/importbudget/ConsumerPriceImport.kt#L28)), źródło `gus-bdl`, w dwóch krokach (ADR 0001). Wskaźnik cen towarów i usług konsumpcyjnych „ogółem”, rok do roku, do przeliczenia budżetu na ceny stałe (#87). Research: [docs/research/inflacja-cpi-gus-bdl.md](../../docs/research/inflacja-cpi-gus-bdl.md).

1. `fetch(runId)` ([ConsumerPriceImport.kt:36](src/main/kotlin/pl/panstworp/importbudget/ConsumerPriceImport.kt#L36)): dwa zapytania przy każdym przebiegu. Lista zmiennych tematu kwartalnego P4635 (`https://bdl.stat.gov.pl/api/v1/variables?subject-id=P4635&format=json&page-size=100`, zasób `variables/P4635`), a potem dane dla Polski: średnia roczna (zmienna 217230, do 2025 r.) i zmienne kwartalne „ogółem - analogiczny okres poprzedniego roku = 100” z listy, w jednym zapytaniu `data/by-unit/000000000000?var-id=…` (zasób `cpi`).
2. `derive(runId)` ([ConsumerPriceImport.kt:46](src/main/kotlin/pl/panstworp/importbudget/ConsumerPriceImport.kt#L46)): bez zapytań. `parseConsumerPrices` ([ConsumerPriceImport.kt:92](src/main/kotlin/pl/panstworp/importbudget/ConsumerPriceImport.kt#L92)) czyta najnowsze odpowiedzi obu zasobów i zastępuje całą tabelę `consumer_price_index` w jednej transakcji. Wartość z `attrId` innym niż 1 pomija.

Zapis: `consumer_price_index` (rok, kwartał, gdzie 0 to średnia roczna, wskaźnik, `raw_response_id`; migracja `V13__consumer_price_index.sql`). API: pole `inflation` w `GET /api/budget/history`, w którym rok bez średniej rocznej dostaje średnią kwartałów od I (`BudgetService`, `inflationYears`). Ręcznie: `POST /api/import-runs?source=inflation`; co noc w `source=all` po szeregach MF.

GUS BDL to inne źródło niż MF, ale import siedzi tutaj, bo służy budżetowi. Gdy BDL dojdzie do kolejnych obszarów (np. #80), warto go wydzielić do `import-gus`.
