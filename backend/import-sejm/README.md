# import-sejm

Import procesów legislacyjnych, posłów, klubów, komisji i głosowań z API Sejmu oraz parsery tabeli OSR i wnioskodawców z PDF druku.

## Co robi

`SejmImport` ([SejmImport.kt:42](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L42)) działa w dwóch krokach (ADR 0001) plus jednym kroku dodatkowym:

1. `fetch(runId, term, year)` ([SejmImport.kt:54](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L54)): zapisuje surowe odpowiedzi.
   - Pobiera listę projektów ustaw kadencji `term` jednym zapytaniem.
   - Wybiera procesy z `changeDate` od 1 stycznia roku `year` ([SejmImport.kt:63](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L63)) i z `changeDate` innym niż w zapisanej kopii szczegółów ([SejmImport.kt:64](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L64)). Tylko dla nich pobiera szczegóły procesu. To jest przyrostowość.
   - Dla każdego zapisanego procesu sprawdza PDF druku z OSR ([SejmImport.kt:76](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L76)). Pobiera go tylko dla projektu rządowego (tytuł zaczyna się od „Rządowy”, [LegislativeProcess.kt:12](../domain/src/main/kotlin/pl/panstworp/domain/LegislativeProcess.kt#L12)) z etapem w roku `year` i tylko wtedy, gdy nie ma jeszcze zapisanego PDF ([SejmImport.kt:112](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L112)). O pobraniu decyduje własna kopia PDF, a nie zmiana procesu, więc nieudane pobranie ponawia następny przebieg.
2. `derive(runId, term, year)` ([SejmImport.kt:122](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L122)): z najnowszych zapisanych szczegółów wyprowadza procesy z etapem w roku `year` (`hasActivityIn`, [LegislativeProcess.kt:52](../domain/src/main/kotlin/pl/panstworp/domain/LegislativeProcess.kt#L52)): drzewo etapów, wyniki głosowań, kluczowe daty, status projektu, wnioskodawcę, adres `ELI`. Dla projektu rządowego czyta zapisany PDF przez `PdfText` i zapisuje OSR ([SejmImport.kt:158](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L158)). Nie wykonuje zapytań.
3. `fetchBillTexts(runId, term)` ([SejmImport.kt:93](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L93)): uruchamiany po `derive`. Dla procesów bez adresu ELI pobiera druk (JSON z listą załączników) i załącznik `*-ustawa.docx`. Druk i DOCX zapisane wcześniej nie są pobierane ponownie; brakujący DOCX jest ponawiany. Druk bez takiego załącznika nie jest błędem. Z tego tekstu `import-eli` wyciąga akty przywołane (`SejmImport.billText`, [SejmImport.kt:197](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L197)).

Kadencja jest parametrem wszystkich trzech metod. Nazwy zasobów budują funkcje w `companion object` ([SejmImport.kt:191](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L191)).

### MpImport

`MpImport` (posłowie, kluby, komisje, głosowania; źródło importu `mps`) też ma dwa kroki:

1. `fetch(runId, term)`: `/MP`, `/clubs` i `/committees` w całości (po jednym zapytaniu, członkowie są w odpowiedzi), lista dni z głosowaniami `/votings`. Listę głosowań posiedzenia `/votings/{pos}` pobiera tylko wtedy, gdy liczba głosowań na liście dni różni się od zapisanej kopii, a głosowanie z głosami imiennymi `/votings/{pos}/{nr}` tylko wtedy, gdy nie ma jeszcze jego kopii. Pierwszy import kadencji 10 to ok. 5,7 tys. zapytań (kadencja 9: ok. 9,4 tys.), kolejne tylko nowe głosowania.
2. `derive(runId, term, full)`: posłowie jako osoby z rolą `mp` (`person`, `person_role`), kluby z członkami, komisje z pełnym składem, głosowania z głosami (`voting`, `vote`). Głosowania tylko z kopią nowszą niż zapisana, chyba że `full` (`rederive=true`).

Głosowanie jest ustawowe, gdy prowadzi do niego etap procesu: `SejmImport` zapisuje w `stage` klucz głosowania (`voting_sitting`, `voting_number`) i sprawozdawcę (`rapporteurID`, `rapporteurName`).

### SponsorParser

`parseSponsors(text, mps)`: dla projektu poselskiego `SejmImport` pobiera też PDF druku i z pisma przewodniego czyta podpisy „(-) Imię Nazwisko;” (nazwisko przełamane po łączniku jest sklejane) i przedstawicieli („upoważniamy panią poseł Annę Marię Żukowską”, także dwóch). Podpis dopasowuje do posła kadencji po imieniu i nazwisku, także bez drugiego imienia; przedstawiciela po formie w bierniku (`accusativeName`). Nazwisko bez dopasowania (np. zmiana nazwiska po podpisie) zostaje bez ID. Druk zeskanowany bez tekstu nie ma podpisów. Na próbie 15 losowych druków kadencji 10: 13 z kompletem dopasowań, 2 skany. Posłów kadencji musi najpierw wczytać `mps` (w `source=all` jest przed `sejm`).

### OsrParser

`parseOsr(text)` ([OsrParser.kt:48](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L48)) czyta tekst z `pdftotext -layout`. Tabela jest czytana po położeniu kolumn, a nie po kolejności liczb, bo druki mają różne układy (puste kolumny lat, wiersze łamane na kilka linii, lata jedna pod drugą).

- Początek: pierwsza linia „6. Wpływ na sektor finansów publicznych” ([OsrParser.kt:9](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L9)). Brak tej linii daje `null` (dokument bez pkt 6 OSR).
- Koniec sekcji: pierwsza linia zaczynająca się od „7.” ([OsrParser.kt:10](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L10)). Koniec tabeli: linia zaczynająca się od „Źródła” albo „Dodatkowe” ([OsrParser.kt:12](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L12)) albo tekst wcięty jak opis, a nie etykieta wiersza ([OsrParser.kt:78](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L78)). Dzięki temu druga, pomocnicza tabela z „Dodatkowych informacji” nie trafia do wierszy (2178).
- Nagłówek: linie przed „Dochodami”. Kolumny lat wyznaczają numery 0–10 (albo 1–10), a bez nich lata `20RR`; kolumnę „Łącznie” wyznacza to słowo. Lata kalendarzowe to wszystkie `20RR` z nagłówka, także ułożone jedna pod drugą; „(2026–” i „2035)” to zakres „Łącznie”, nie rok ([OsrParser.kt:16](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L16)). Jednostka: nagłówek z „tys. zł” oznacza przeliczenie na mln zł ([OsrParser.kt:65](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L65)).
- Komórka: tekst rozdzielony od sąsiadów co najmniej dwiema spacjami. Kwota może mieć spację tysięcy („4 000 000”, także twardą), kropkę tysięcy („4.354,0”) i minus oddzielony spacją („- 4 000 000”) ([OsrParser.kt:197](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L197)). Sam myślnik to zero; minus w linii nad liczbą to jej znak ([OsrParser.kt:191](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L191)). Numer strony (sama liczba po pustej linii albo przed nową stroną) jest pomijany.
- Wiersz ([OsrParser.kt:128](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L128)): zaczyna go etykieta odbiorcy („Dochody”, „Wydatki”, „Saldo”, „budżet”, „JST”, „pozostałe”) albo nazwa jednostki z wielkiej litery z kwotami w tej lub następnej linii („Fundusz Rekompensat…”). Pozostałe linie z tekstem dopisują dalszą część etykiety („(oddzielnie)”, „Kosztów Emisji”). Linia z samymi liczbami należy do wiersza wyżej, jeśli ma on wolne te kolumny, inaczej do następnego ([OsrParser.kt:164](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L164)). Sekcję (`INCOME`, `EXPENDITURE`, `BALANCE`) ustawia wiersz zaczynający się od „Dochody”, „Wydatki”, „Saldo”.
- Kwoty ([OsrParser.kt:171](src/main/kotlin/pl/panstworp/importsejm/OsrParser.kt#L171)): wiersz w jednej linii z kompletem kolumn jest czytany po kolei; w innym przypadku każda komórka trafia do najbliższej kolumny nagłówka. Pusta kolumna roku to zero. Gdy kolumna „Łącznie” jest pusta (142, 2581), `total` to suma lat.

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
| `/sejm/term{N}/MP` | JSON (lista) | `mp/term{N}` |
| `/sejm/term{N}/clubs` | JSON (lista z członkami) | `clubs/term{N}` |
| `/sejm/term{N}/committees` | JSON (lista ze składem) | `committees/term{N}` |
| `/sejm/term{N}/votings` | JSON (dni z liczbą głosowań) | `votings/term{N}` |
| `/sejm/term{N}/votings/{pos}` | JSON (głosowania posiedzenia) | `voting-sitting/term{N}/{pos}` |
| `/sejm/term{N}/votings/{pos}/{nr}` | JSON (z głosami imiennymi) | `voting/term{N}/{pos}/{nr}` |

Adresy: [SejmImport.kt:58](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L58), [SejmImport.kt:70](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L70), [SejmImport.kt:117](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L117), [SejmImport.kt:101](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L101), [SejmImport.kt:104](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L104).

Limity: API Sejmu nie publikuje limitu, ale ma zaporę: przy odstępie 200 ms po ok. 15 minutach odpowiadała stroną „Request Rejected” (2026-12-09). Aplikacja ustawia 1 s, a blokada przerywa przebieg (zob. [import-core](../import-core/README.md)).

## Co zapisuje

- `raw_response`: wszystkie odpowiedzi z tabeli wyżej (przez `RawFetcher`).
- `legislative_process` i `stage` przez `ProcessRepository.upsert` ([ExposedProcessRepository.kt:29](../persistence/src/main/kotlin/pl/panstworp/persistence/repositories/ExposedProcessRepository.kt#L29); tabele [ProcessTables.kt:10](../persistence/src/main/kotlin/pl/panstworp/persistence/tables/ProcessTables.kt#L10), [ProcessTables.kt:26](../persistence/src/main/kotlin/pl/panstworp/persistence/tables/ProcessTables.kt#L26)). Etapy procesu są zastępowane w całości. Proces wskazuje swoją kopię (`raw_response_id`).
- `osr` i `osr_row` przez `ProcessRepository.saveOsr` ([ExposedProcessRepository.kt:200](../persistence/src/main/kotlin/pl/panstworp/persistence/repositories/ExposedProcessRepository.kt#L200); tabele [ProcessTables.kt:76](../persistence/src/main/kotlin/pl/panstworp/persistence/tables/ProcessTables.kt#L76), [ProcessTables.kt:84](../persistence/src/main/kotlin/pl/panstworp/persistence/tables/ProcessTables.kt#L84)). `null` usuwa poprzedni OSR.
- `sponsor` przez `ProcessRepository.saveSponsors`: podpisani pod projektem poselskim.
- `government_representative` przez `ProcessRepository.saveAuthorizedOffices`: urzędy upoważnione do przedstawiania stanowiska Rządu, z pisma przewodniego PDF druku rządowego („został upoważniony Minister …”, `parseAuthorizedOffices`, [AuthorizedOfficeParser.kt](src/main/kotlin/pl/panstworp/importsejm/AuthorizedOfficeParser.kt)). Osobę dobiera zapytanie szczegółów procesu ze składu rządu (`import-eli`, `GovernmentImport`) w dniu wpłynięcia projektu.
- `person`, `person_role`, `club`, `club_member`, `committee`, `committee_member`, `voting`, `vote` przez repozytorium `ParliamentRepository` (`MpImport`).
- `import_error`: błędy rekordów z kluczem `druk {nr}`, `posiedzenie {pos}`, `głosowanie {pos}/{nr}` i ostrzeżenia OSR.

## Jak uruchomić

- Ręcznie, tylko z localhost: `POST /api/import-runs?source=sejm&term=10&year=2026` ([api.http:21](../http/api.http#L21); trasa [ImportRoutes.kt:40](../api/src/main/kotlin/pl/panstworp/api/routes/ImportRoutes.kt#L40)). `ImportService` wykonuje kolejno `fetch`, `derive`, `fetchBillTexts` ([ImportService.kt:132](../api/src/main/kotlin/pl/panstworp/api/services/ImportService.kt#L132)).
- Przeliczenie bez sieci: `&rederive=true` wykonuje tylko `derive` (potrzebny `pdftotext`, bo OSR jest liczony przy wyprowadzaniu).
- Co noc o 3:00 czasu warszawskiego jako część `source=all` (`NightlyImport`, [NightlyImport.kt:14](../api/src/main/kotlin/pl/panstworp/api/services/NightlyImport.kt#L14)), kadencja 10, rok z `IMPORT_YEAR`.
- Testy jednostkowe: `./gradlew :import-sejm:test`. `OsrParserTest` ([OsrParserTest.kt:16](src/test/kotlin/pl/panstworp/importsejm/OsrParserTest.kt#L16)) na fragmentach prawdziwego wyjścia `pdftotext` z druków 3136, 3137 i 3245 (`src/test/resources/osr/`).
- Posłowie i głosowania: `POST /api/import-runs?source=mps&term=10` (albo `term=9`).
- Testy integracyjne w `backend/api`: `ProcessImportApiTest`, `MpImportApiTest` (kadencje 9 i 10) i `ScheduledImportApiTest` (nagrania w `api/src/test/resources/recordings/sejm/`).

## Ograniczenia i znane problemy

- Przyrostowość ma dwa progi. Proces z `changeDate` sprzed roku `year` nie jest pobierany, a `derive` zapisuje tylko procesy z etapem w roku `year`. Tabela `legislative_process` nie obejmuje całej kadencji.
- PDF druku i DOCX nie są pobierane ponownie, gdy już są. Zmiana pliku po stronie Sejmu nie zostanie zauważona.
- Zapisane głosowanie nie jest pobierane ponownie; poprawka wyniku po stronie Sejmu nie zostanie zauważona.
- Podkomisje (`subCommittees`) nie są importowane, tylko komisje z `/committees`.
- OSR tylko dla projektów rządowych (po tytule). Projekty bez `-ustawa.docx` (część poselskich) nie mają tekstu ani aktów przywołanych.
- `OsrParser`: gdy `pdftotext` rozbija jedną komórkę na kilka linii („17,7” nad „3”) albo przesuwa kolumny na drugiej stronie tabeli, kwoty trafiają do złych lat. Samokontrola to wykazuje; na losowej próbce 45 rządowych druków kadencji 10 (2026-12-16) poprawną tabelę ma 19, a 106 wierszy z błędem spadło do 89. Takie wiersze i tak są zapisywane. Pierwsza linia „7.” w tekście kończy sekcję, nawet gdy to nie nagłówek pkt 7.
- Przypadki brzegowe pokryte testami ([OsrParserTest.kt](src/test/kotlin/pl/panstworp/importsejm/OsrParserTest.kt)): lata kalendarzowe z nagłówka (3136), rok 0–10 z kwotami ujemnymi (3137), tabela łamana na dwie strony (3245), myślnik zamiast zera, kropka tysięcy, saldo łamane na cztery linie i druga tabela (2178), tys. zł z kwotą tylko w roku 0 (128), pusta kolumna „Łącznie” i etykiety wokół kwoty (142), lata jedna pod drugą i „Łącznie” w osobnej linii (2120), myślniki nad etykietą (924), zero sklejone z etykietą (2581), pkt 6 bez tabeli (pusta lista wierszy), tekst bez pkt 6 (`null`). Starsze formaty OSR z poprzednich kadencji nie są przetestowane.
- `billText` zdejmuje znaczniki XML regexem i nie dekoduje encji XML (`&amp;` itp.) ([SejmImport.kt:202](src/main/kotlin/pl/panstworp/importsejm/SejmImport.kt#L202)).
