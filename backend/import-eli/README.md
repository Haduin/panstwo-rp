# import-eli

Import aktów prawnych z API ELI dla procesów z `import-sejm`: ustawa, akty zmieniane i akty przywołane w tekście projektu.

## Co robi

`EliImport` ([EliImport.kt:30](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L30)) działa w dwóch krokach (ADR 0001). Pracuje na procesach już zapisanych przez `SejmImport`, więc w pełnym imporcie idzie po nim.

1. `fetch(runId, term)` ([EliImport.kt:43](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L43)):
   - Dla każdej ustawy z adresem ELI (`Processes.eliAddresses`) pobiera jej akt, potem każdy akt z `references["Akty zmienione"]`. Gdy akt zmieniany ma `references["Tekst jednolity dla aktu"]` (to obwieszczenie), pobiera też akt bazowy ([EliImport.kt:62](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L62)).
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
- `legal_act`: każdy akt raz, wspólny dla procesów (upsert po `eli`, [Repositories.kt:347](../persistence/src/main/kotlin/pl/panstworp/persistence/Repositories.kt#L347); tabela [Tables.kt:74](../persistence/src/main/kotlin/pl/panstworp/persistence/Tables.kt#L74)).
- `amendment`: akty zmieniane ustawy z `entry_into_force`, przez `Processes.saveLaw` ([Repositories.kt:330](../persistence/src/main/kotlin/pl/panstworp/persistence/Repositories.kt#L330); tabela [Tables.kt:88](../persistence/src/main/kotlin/pl/panstworp/persistence/Tables.kt#L88)). `saveLaw` usuwa też akty przywołane procesu, bo ogłoszona ustawa ma akty z ELI.
- `citation`: akty przywołane projektu, przez `Processes.saveCitations` ([Repositories.kt:292](../persistence/src/main/kotlin/pl/panstworp/persistence/Repositories.kt#L292); tabela [Tables.kt:96](../persistence/src/main/kotlin/pl/panstworp/persistence/Tables.kt#L96)).
- `import_error`: klucz `druk {nr}`, prefiksy „ELI: ”, „ELI (akty przywołane): ”, „wyprowadzenie ELI: ”.

Czyta: `legislative_process` (`eliAddresses`, `numbersWithoutEli`, [Repositories.kt:280](../persistence/src/main/kotlin/pl/panstworp/persistence/Repositories.kt#L280)) i kopie DOCX z `import-sejm`. Moduł zależy od `import-sejm` ([build.gradle.kts](build.gradle.kts)).

## Jak uruchomić

- Ręcznie, tylko z localhost: `POST /api/import-runs?source=eli&term=10` ([api.http:24](../http/api.http#L24)). `ImportService` wykonuje `fetch`, potem `derive` ([ImportService.kt:87](../api/src/main/kotlin/pl/panstworp/api/ImportService.kt#L87)). Wcześniej musi przejść import Sejmu, inaczej nie ma procesów ani tekstów projektów.
- `&rederive=true`: tylko `derive`.
- Co noc o 3:00 jako drugi krok `source=all`, po Sejmie (`NightlyImport`).
- Testy jednostkowe: `./gradlew :import-eli:test`. `ConsolidatedTextTest` ([ConsolidatedTextTest.kt:9](src/test/kotlin/pl/panstworp/importeli/ConsolidatedTextTest.kt#L9)) na nagraniach obwieszczenia DU/2026/412 i ustawy o podatku akcyzowym DU/2009/11 (`src/test/resources/recordings/eli/`): rozwiązanie obwieszczenia, deduplikacja przywołań, twarda spacja w „2026 r.”.
- Testy integracyjne w `backend/api`: `ProcessImportApiTest` (ustawa z aktami zmienianymi, projekt z aktami przywołanymi) i `ScheduledImportApiTest` (co jest pobierane ponownie).

## Ograniczenia i znane problemy

- Brak przyrostowości po `changeDate`. Akt zapisany (zmieniany, przywołany, bazowy) nie jest pobierany ponownie, więc jego status i liczby aktów wykonawczych i orzeczeń TK się starzeją ([EliImport.kt:44](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L44)).
- `citedAddresses` pomija „Dz. U. poz. N” bez roku oraz kolejne pozycje po „i” albo „,” ([EliImport.kt:151](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L151)). W teście „poz. 412 i 1270” daje tylko 412.
- Przywołania obejmują akty tylko wspomniane w projekcie, nie tylko zmieniane. Nie ma limitu liczby przywołań.
- Tylko Dziennik Ustaw (`DU/…`); przywołania Monitora Polskiego nie są szukane.
- Obwieszczenie jest rozwiązywane o jeden poziom (`firstOrNull` odesłania „Tekst jednolity dla aktu”).
- Brak odpowiedzi ELI dla aktu zmienianego w `derive` to błąd całej ustawy („brak odpowiedzi ELI dla aktu …”), a nie pominięcie jednego aktu ([EliImport.kt:91](src/main/kotlin/pl/panstworp/importeli/EliImport.kt#L91)).
