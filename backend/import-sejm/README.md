# import-sejm

Import procesów legislacyjnych z API Sejmu oraz parser tabeli OSR z PDF druku.

## Co robi

`SejmImport` ([SejmImport.kt:42](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L42)) działa w dwóch krokach (ADR 0001) plus jednym kroku dodatkowym:

1. `fetch(runId, term, year)` ([SejmImport.kt:54](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L54)): zapisuje surowe odpowiedzi.
   - Pobiera listę projektów ustaw kadencji `term` jednym zapytaniem.
   - Wybiera procesy z `changeDate` od 1 stycznia roku `year` ([SejmImport.kt:63](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L63)) i z `changeDate` innym niż w zapisanej kopii szczegółów ([SejmImport.kt:64](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L64)). Tylko dla nich pobiera szczegóły procesu. To jest przyrostowość.
   - Dla każdego zapisanego procesu sprawdza PDF druku z OSR ([SejmImport.kt:76](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L76)). Pobiera go tylko dla projektu rządowego (tytuł zaczyna się od „Rządowy”, [LegislativeProcess.kt:12](../domain/src/main/kotlin/pl/panstworp/domain/LegislativeProcess.kt#L12)) z etapem w roku `year` i tylko wtedy, gdy nie ma jeszcze zapisanego PDF ([SejmImport.kt:112](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L112)). O pobraniu decyduje własna kopia PDF, a nie zmiana procesu, więc nieudane pobranie ponawia następny przebieg.
2. `derive(runId, term, year)` ([SejmImport.kt:122](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L122)): z najnowszych zapisanych szczegółów wyprowadza procesy z etapem w roku `year` (`hasActivityIn`, [LegislativeProcess.kt:52](../domain/src/main/kotlin/pl/panstworp/domain/LegislativeProcess.kt#L52)): drzewo etapów, wyniki głosowań, kluczowe daty, status projektu, wnioskodawcę, adres `ELI`. Dla projektu rządowego czyta zapisany PDF przez `PdfText` i zapisuje OSR ([SejmImport.kt:158](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L158)). Nie wykonuje zapytań.
3. `fetchBillTexts(runId, term)` ([SejmImport.kt:93](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L93)): uruchamiany po `derive`. Dla procesów bez adresu ELI pobiera druk (JSON z listą załączników) i załącznik `*-ustawa.docx`. Druk i DOCX zapisane wcześniej nie są pobierane ponownie; brakujący DOCX jest ponawiany. Druk bez takiego załącznika nie jest błędem. Z tego tekstu `import-eli` wyciąga akty przywołane (`SejmImport.billText`, [SejmImport.kt:197](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L197)).

Kadencja jest parametrem wszystkich trzech metod. Nazwy zasobów budują funkcje w `companion object` ([SejmImport.kt:191](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L191)).

### OsrParser

`parseOsr(text)` ([OsrParser.kt:18](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L18)) czyta tekst z `pdftotext -layout`:

- Początek: pierwsza linia „6. Wpływ na sektor finansów publicznych” ([OsrParser.kt:8](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L8)). Brak tej linii daje `null` (dokument bez pkt 6 OSR).
- Koniec sekcji: pierwsza linia zaczynająca się od „7.” ([OsrParser.kt:9](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L9)). Koniec tabeli: linia „Źródła finansowania” ([OsrParser.kt:10](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L10)).
- Lata: pierwsza linia tabeli złożona z co najmniej dwóch liczb `20RR` ([OsrParser.kt:25](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L25)). Tabela z samymi latami 0–10 daje pustą listę lat.
- Wiersz: etykieta bez cyfr, a za nią co najmniej dwie liczby; ostatnia liczba to „Łącznie” ([OsrParser.kt:33](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L33)). Sekcję (`INCOME`, `EXPENDITURE`, `BALANCE`) ustawia wiersz zaczynający się od „Dochody”, „Wydatki”, „Saldo”; kolejne wiersze (np. „budżet państwa”, „JST”) należą do ostatniej sekcji ([OsrParser.kt:37](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L37)). Przecinek dziesiętny i różne minusy są normalizowane.

Wynik to `Osr(years, rows, rawText)` z modułu `domain` ([Osr.kt:15](../domain/src/main/kotlin/pl/panstworp/domain/Osr.kt#L15)). `OsrRow` ma sekcję, etykietę jak w druku, kwoty dla lat i `total`, w mln zł ([Osr.kt:8](../domain/src/main/kotlin/pl/panstworp/domain/Osr.kt#L8)). `rawText` to cały pkt 6 do pkt 7, łącznie ze „Źródłami finansowania” i założeniami.

Samokontrole są w `domain`: `totalMismatches` (suma lat ≠ „Łącznie”, [Osr.kt:18](../domain/src/main/kotlin/pl/panstworp/domain/Osr.kt#L18)) i `balanceMismatches` (saldo ≠ dochody − wydatki w którymś roku, wiersze łączone po odbiorcy, [Osr.kt:24](../domain/src/main/kotlin/pl/panstworp/domain/Osr.kt#L24)). `derive` zapisuje OSR mimo niezgodności i dopisuje do przebiegu ostrzeżenie „ostrzeżenie OSR: …” ([SejmImport.kt:163](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L163)).

## Źródło

API Sejmu, `https://api.sejm.gov.pl` (parametr `baseUrl`, [SejmImport.kt:47](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L47)). Bez klucza.

| Zapytanie | Format | Zasób w `raw_response` (`source = sejm`) |
|---|---|---|
| `/sejm/term{N}/processes?documentType=projekt%20ustawy&limit=5000` | JSON (lista) | `processes/term{N}` |
| `/sejm/term{N}/processes/{nr}` | JSON | `process/term{N}/{nr}` |
| `/sejm/term{N}/prints/{nr}/{nr}.pdf` | PDF | `print/term{N}/{nr}/{nr}.pdf` |
| `/sejm/term{N}/prints/{nr}` | JSON (druk, `attachments`) | `print/term{N}/{nr}` |
| `/sejm/term{N}/prints/{nr}/{nr}-…-ustawa.docx` | DOCX | `bill-text/term{N}/{nr}` |

Adresy: [SejmImport.kt:58](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L58), [SejmImport.kt:70](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L70), [SejmImport.kt:117](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L117), [SejmImport.kt:101](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L101), [SejmImport.kt:104](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L104).

Limity: kod nie zna limitu API Sejmu. Obowiązuje domyślny odstęp 200 ms z `JdkSourceClient` (zob. [import-core](../import-core/README.md)).

## Co zapisuje

- `raw_response`: wszystkie odpowiedzi z tabeli wyżej (przez `RawFetcher`).
- `legislative_process` i `stage` przez `Processes.upsert` ([Repositories.kt:185](../persistence/src/main/kotlin/pl/panstworp/persistence/Repositories.kt#L185); tabele [Tables.kt:41](../persistence/src/main/kotlin/pl/panstworp/persistence/Tables.kt#L41), [Tables.kt:57](../persistence/src/main/kotlin/pl/panstworp/persistence/Tables.kt#L57)). Etapy procesu są zastępowane w całości. Proces wskazuje swoją kopię (`raw_response_id`).
- `osr` i `osr_row` przez `Processes.saveOsr` ([Repositories.kt:307](../persistence/src/main/kotlin/pl/panstworp/persistence/Repositories.kt#L307); tabele [Tables.kt:103](../persistence/src/main/kotlin/pl/panstworp/persistence/Tables.kt#L103), [Tables.kt:111](../persistence/src/main/kotlin/pl/panstworp/persistence/Tables.kt#L111)). `null` usuwa poprzedni OSR.
- `import_error`: błędy rekordów z kluczem `druk {nr}` i ostrzeżenia OSR.

## Jak uruchomić

- Ręcznie, tylko z localhost: `POST /api/import-runs?source=sejm&term=10&year=2026` ([api.http:21](../http/api.http#L21); trasa [Routes.kt:108](../api/src/main/kotlin/pl/panstworp/api/Routes.kt#L108)). `ImportService` wykonuje kolejno `fetch`, `derive`, `fetchBillTexts` ([ImportService.kt:82](../api/src/main/kotlin/pl/panstworp/api/ImportService.kt#L82)).
- Przeliczenie bez sieci: `&rederive=true` wykonuje tylko `derive` (potrzebny `pdftotext`, bo OSR jest liczony przy wyprowadzaniu).
- Co noc o 3:00 czasu warszawskiego jako część `source=all` (`NightlyImport`, [NightlyImport.kt:19](../api/src/main/kotlin/pl/panstworp/api/NightlyImport.kt#L19)), kadencja 10, rok z `IMPORT_YEAR`.
- Testy jednostkowe: `./gradlew :import-sejm:test`. `OsrParserTest` ([OsrParserTest.kt:16](src/test/kotlin/pl/panstworp/importsejm/OsrParserTest.kt#L16)) na fragmentach prawdziwego wyjścia `pdftotext` z druków 3136, 3137 i 3245 (`src/test/resources/osr/`).
- Testy integracyjne w `backend/api`: `ProcessImportApiTest` i `ScheduledImportApiTest` (nagrania w `api/src/test/resources/recordings/sejm/`).

## Ograniczenia i znane problemy

- Przyrostowość ma dwa progi. Proces z `changeDate` sprzed roku `year` nie jest pobierany, a `derive` zapisuje tylko procesy z etapem w roku `year`. Tabela `legislative_process` nie obejmuje całej kadencji.
- Lista procesów jest parsowana bez `requireJson` ([SejmImport.kt:60](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L60)). Strona HTML z kodem 200 zamiast listy przerywa cały krok błędem parsowania JSON, a nie czytelnym `SourceException`.
- `derive` szuka kopii po prefiksie zapisanym literalnie (`"process/term$term/"`, [SejmImport.kt:124](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L124)), a nie przez `processResource`. Działa, ale odbiega od standardu „zasoby nazywane jedną funkcją”.
- PDF druku i DOCX nie są pobierane ponownie, gdy już są. Zmiana pliku po stronie Sejmu nie zostanie zauważona.
- OSR tylko dla projektów rządowych (po tytule). Projekty bez `-ustawa.docx` (część poselskich) nie mają tekstu ani aktów przywołanych.
- `OsrParser`: kwota z separatorem tysięcy spacją („1 800”) jest czytana jako dwie liczby ([OsrParser.kt:32](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L32)); samokontrola sum to wykaże. Pierwsza linia „7.” w tekście kończy sekcję, nawet gdy to nie nagłówek pkt 7.
- Przypadki brzegowe pokryte testami: lata kalendarzowe z nagłówka (3136), rok 0–10 z kwotami ujemnymi (3137), tabela bez lat kalendarzowych łamana na dwie strony (3245), pkt 6 bez tabeli (pusta lista wierszy), tekst bez pkt 6 (`null`) ([OsrParserTest.kt:52](src/test/kotlin/pl/panstworp/importsejm/OsrParserTest.kt#L52), [OsrParserTest.kt:78](src/test/kotlin/pl/panstworp/importsejm/OsrParserTest.kt#L78)). Starsze formaty OSR z poprzednich kadencji nie są przetestowane.
- `billText` zdejmuje znaczniki XML regexem i nie dekoduje encji XML (`&amp;` itp.) ([SejmImport.kt:202](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L202)).
