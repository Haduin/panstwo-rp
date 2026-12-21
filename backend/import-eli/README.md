# import-eli

Import aktów prawnych z API ELI dla procesów z `import-sejm`: ustawa, akty zmieniane i akty przywołane w tekście projektu. Oprócz tego skład Rady Ministrów z postanowień Prezydenta w Monitorze Polskim (`GovernmentImport`, niżej).

## Co robi

`EliImport` ([EliImport.kt:30](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L30)) działa w dwóch krokach (ADR 0001). Pracuje na procesach już zapisanych przez `SejmImport`, więc w pełnym imporcie idzie po nim.

1. `fetch(runId, term)` ([EliImport.kt:43](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L43)):
   - Dla każdej ustawy z adresem ELI (`ProcessRepository.eliAddresses`) pobiera jej akt, potem każdy akt z `references["Akty zmienione"]`. Gdy akt zmieniany ma `references["Tekst jednolity dla aktu"]` (to obwieszczenie), pobiera też akt bazowy ([EliImport.kt:62](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L62)).
   - Dla projektów bez adresu ELI czyta zapisany DOCX projektu (`bill-text/…` z `import-sejm`), wyciąga przywołania „Dz. U. z RRRR r. poz. N” (`citedAddresses`, [EliImport.kt:153](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L153)) i pobiera te akty oraz, dla obwieszczeń, akty bazowe ([EliImport.kt:69](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L69)).
   - Akty już zapisane bierze z surowych kopii. Wyjątek: własny akt ustawy jest pobierany ponownie, dopóki nie ma „Akty zmienione” albo nie wszedł w życie (`entryIntoForce` po dniu dzisiejszym, [EliImport.kt:58](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L58)).
2. `derive(runId, term)` ([EliImport.kt:84](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L84)): bez zapytań.
   - Ustawa z ELI: zapisuje akt ustawy i akty zmieniane z datą wejścia zmiany w życie (`date` odesłania). Liczy dla aktu liczbę „Akty wykonawcze” i „Orzeczenie TK” ([EliImport.kt:129](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L129)).
   - Projekt bez ELI: zapisuje akty przywołane.

Rozwiązywanie tekstu jednolitego: `resolveConsolidated` zamienia obwieszczenie na akt bazowy, który ujednolica; inny akt zostaje bez zmian ([EliImport.kt:161](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L161)). `resolveCited` robi to dla listy przywołań i usuwa powtórzenia po rozwiązaniu, więc obwieszczenie i jego akt bazowy dają jeden akt ([EliImport.kt:157](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L157)).

Pojęcia z [GLOSSARY.md](../../GLOSSARY.md): akt zmieniany jest potwierdzony w ELI, akt przywołany tylko wymieniony w tekście projektu.

## Źródło

API ELI Sejmu: `https://api.sejm.gov.pl/eli/acts/{wydawca}/{rok}/{poz}` (parametr `baseUrl`, [EliImport.kt:35](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L35); adres [EliImport.kt:50](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L50)). JSON, bez klucza. Każda odpowiedź przechodzi przez `requireJson`, więc HTML zamiast JSON jest błędem rekordu.

Zasób w `raw_response`: `source = eli`, `resource = act/{eli}`, np. `act/DU/2009/11` ([EliImport.kt:144](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L144)).

Używane pola odpowiedzi: `title`, `displayAddress`, `status`, `promulgation`, `entryIntoForce`, `address` oraz `references` z kluczami „Akty zmienione”, „Tekst jednolity dla aktu”, „Akty wykonawcze”, „Orzeczenie TK” ([EliImport.kt:119](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L119), [EliImport.kt:139](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L139)).

Limity: ten sam host co API Sejmu, więc ten sam odstęp 1 s i ta sama blokada (zob. [import-core](../import-core/README.md)).

## Co zapisuje

- `raw_response`: odpowiedzi ELI (przez `RawFetcher`).
- `legal_act`: każdy akt raz, wspólny dla procesów (upsert po `eli`, [ExposedProcessRepository.kt:239](../persistence/src/main/kotlin/pl/panstworp/persistence/repositories/ExposedProcessRepository.kt#L239); tabela [ProcessTables.kt:47](../persistence/src/main/kotlin/pl/panstworp/persistence/tables/ProcessTables.kt#L47)).
- `amendment`: akty zmieniane ustawy z `entry_into_force`, przez `ProcessRepository.saveLaw` ([ExposedProcessRepository.kt:222](../persistence/src/main/kotlin/pl/panstworp/persistence/repositories/ExposedProcessRepository.kt#L222); tabela [ProcessTables.kt:61](../persistence/src/main/kotlin/pl/panstworp/persistence/tables/ProcessTables.kt#L61)). `saveLaw` usuwa też akty przywołane procesu, bo ogłoszona ustawa ma akty z ELI.
- `citation`: akty przywołane projektu, przez `ProcessRepository.saveCitations` ([ExposedProcessRepository.kt:158](../persistence/src/main/kotlin/pl/panstworp/persistence/repositories/ExposedProcessRepository.kt#L158); tabela [ProcessTables.kt:69](../persistence/src/main/kotlin/pl/panstworp/persistence/tables/ProcessTables.kt#L69)).
- `import_error`: klucz `druk {nr}`, prefiksy „ELI: ”, „ELI (akty przywołane): ”, „wyprowadzenie ELI: ”.

Czyta: `legislative_process` (`eliAddresses`, `numbersWithoutEli`, [ExposedProcessRepository.kt:148](../persistence/src/main/kotlin/pl/panstworp/persistence/repositories/ExposedProcessRepository.kt#L148)) i kopie DOCX z `import-sejm`. Moduł zależy od `import-sejm` ([build.gradle.kts](build.gradle.kts)).

## Jak uruchomić

- Ręcznie, tylko z localhost: `POST /api/import-runs?source=eli&term=10` ([api.http:24](../http/api.http#L24)). `ImportService` wykonuje `fetch`, potem `derive` ([ImportService.kt:141](../api/src/main/kotlin/pl/panstworp/api/services/ImportService.kt#L141)). Wcześniej musi przejść import Sejmu, inaczej nie ma procesów ani tekstów projektów.
- `&rederive=true`: tylko `derive`.
- Co noc o 3:00 jako drugi krok `source=all`, po Sejmie (`NightlyImport`).
- Testy jednostkowe: `./gradlew :import-eli:test`. `ConsolidatedTextTest` ([ConsolidatedTextTest.kt:9](src/test/kotlin/pl/panstworp/importeli/ConsolidatedTextTest.kt#L9)) na nagraniach obwieszczenia DU/2026/412 i ustawy o podatku akcyzowym DU/2009/11 (`src/test/resources/recordings/eli/`): rozwiązanie obwieszczenia, deduplikacja przywołań, twarda spacja w „2026 r.”.
- Testy integracyjne w `backend/api`: `ProcessImportApiTest` (ustawa z aktami zmienianymi, projekt z aktami przywołanymi) i `ScheduledImportApiTest` (co jest pobierane ponownie).

## Skład Rady Ministrów (`GovernmentImport`)

Źródło prawdy o składzie rządu to postanowienia Prezydenta o powołaniu i odwołaniu ogłaszane w M.P. (research: [docs/research/zrodla-sklad-rzadu-i-ministerstwa.md](../../docs/research/zrodla-sklad-rzadu-i-ministerstwa.md)). API ich nie interpretuje, treść jest tylko w PDF.

1. `fetch(runId)` ([GovernmentImport.kt](src/main/kotlin/pl/panstworp/importeli/GovernmentImport.kt)): dla lat od `FIRST_YEAR` (2023) do bieżącego wyszukuje `eli/acts/search?publisher=MP&year={rok}&title=Postanowienie Prezydenta` stronami po 500 (`offset`), filtruje tytuły (`CABINET_TITLE`: „Rady Ministrów”, „Ministra”, „Wiceprezesa”…) i pobiera `text.pdf` postanowień, których jeszcze nie ma. Rok zamknięty, przeszukany już po swoim końcu, nie jest przeszukiwany ponownie.
2. `derive(runId)`: czyta PDF-y (`pdftotext -layout`), `parseCabinetDecision` ([CabinetParser.kt](src/main/kotlin/pl/panstworp/importeli/CabinetParser.kt)) daje osobę (biernik z aktu i mianownik z reguł końcówek plus tabeli `IRREGULAR`), urzędy w mianowniku, powołanie lub odwołanie i dzień („z dniem …”, bez tej frazy data postanowienia). `ministerRoles` w `domain` ([Cabinet.kt](../domain/src/main/kotlin/pl/panstworp/domain/Cabinet.kt)) odtwarza urzędy w czasie: powołanie Prezesa Rady Ministrów kończy cały poprzedni rząd, przyjęcie dymisji i desygnowanie niczego nie zmieniają. Nieznany układ treści to błąd przebiegu z kluczem ELI, a nie pominięcie.

Zasoby w `raw_response` (`source = eli`): `cabinet-search/{rok}/{offset}` i `cabinet-act/MP/{rok}/{poz}`. Zapis: `person` i `person_role` z `kind = 'minister'`, `office`, `term = null`, `source_id` = ELI postanowienia, które rolę otwiera; `ended_on` to dzień odwołania (tego dnia urząd sprawuje już następca), `end_source` = ELI postanowienia, które rolę zamyka (odwołanie albo powołanie nowego premiera; migracja `V14`). Wszystkie role ministrów są zastępowane przy każdym wyprowadzeniu, osoba zachowuje ID po imieniu i nazwisku.

Uruchomienie: `POST /api/import-runs?source=government` (także w `source=all`). Testy: `CabinetParserTest` na tekstach wszystkich 29 postanowień 2023–2026 (`src/test/resources/cabinet/`), w tym skład po 24 lipca 2025 i skład z 2026-12-10 zgodny z gov.pl; `GovernmentImportApiTest` w `backend/api` na nagraniach.

Ograniczenia: zakres od 2023 r., więc urzędy objęte wcześniej i niczym potem niezmienione są niewidoczne (rola z odwołaniem bez powołania ma `started_on = null`). Wiceministrów nie ma w M.P. Dopisek przy ministrze – członku Rady Ministrów („Koordynatora Służb Specjalnych”) jest pomijany. Nowe nazwisko z e ruchomym (np. „Wieczorka”) wymaga wpisu w `IRREGULAR`. Osoba ministra nie jest jeszcze połączona z posłem (#66).

## Ograniczenia i znane problemy

- Brak przyrostowości po `changeDate`. Akt zapisany (zmieniany, przywołany, bazowy) nie jest pobierany ponownie, więc jego status i liczby aktów wykonawczych i orzeczeń TK się starzeją ([EliImport.kt:44](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L44)).
- `citedAddresses` pomija „Dz. U. poz. N” bez roku oraz kolejne pozycje po „i” albo „,” ([EliImport.kt:151](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L151)). W teście „poz. 412 i 1270” daje tylko 412.
- Przywołania obejmują akty tylko wspomniane w projekcie, nie tylko zmieniane. Nie ma limitu liczby przywołań.
- Tylko Dziennik Ustaw (`DU/…`); przywołania Monitora Polskiego nie są szukane.
- Obwieszczenie jest rozwiązywane o jeden poziom (`firstOrNull` odesłania „Tekst jednolity dla aktu”).
- Brak odpowiedzi ELI dla aktu zmienianego w `derive` to błąd całej ustawy („brak odpowiedzi ELI dla aktu …”), a nie pominięcie jednego aktu ([EliImport.kt:91](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L91)).
