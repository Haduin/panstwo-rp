# import-core

Wspólna infrastruktura modułów `import-*`. Sam niczego nie importuje.

## Co robi

- `SourceClient`: interfejs pobierania jednego adresu (`get(url)`), zwraca `SourceResponse` (status, `Content-Type`, bajty treści) ([SourceClient.kt:14](src/main/kotlin/pl/panstworp/importcore/SourceClient.kt#L14), [SourceClient.kt:17](src/main/kotlin/pl/panstworp/importcore/SourceClient.kt#L17)). W testach podstawiany nagraniami (`RecordedSourceClient` w `api`).
- `JdkSourceClient`: produkcyjna implementacja na `java.net.http.HttpClient` ([SourceClient.kt:27](src/main/kotlin/pl/panstworp/importcore/SourceClient.kt#L27)). Wysyła `User-Agent` projektu, pilnuje odstępu między zapytaniami, podąża za przekierowaniami.
- `RawFetcher.fetch`: pobiera przez `SourceClient` i zawsze zapisuje odpowiedź w `raw_response`, także nieudaną, zanim ktokolwiek ją przetworzy ([RawFetcher.kt:24](src/main/kotlin/pl/panstworp/importcore/RawFetcher.kt#L24)). Realizuje [ADR 0001](../../docs/adr/0001-surowe-odpowiedzi-jako-zrodlo-prawdy.md): najpierw surowa kopia, potem wyprowadzenie danych domenowych.
- `Fetched`: wynik pobrania: `rawId`, `fetchedAt`, `status`, `body`, flaga `json` ([RawFetcher.kt:16](src/main/kotlin/pl/panstworp/importcore/RawFetcher.kt#L16)). `requireJson()` parsuje treść albo rzuca `SourceException`, gdy odpowiedź nie była JSON-em ([RawFetcher.kt:18](src/main/kotlin/pl/panstworp/importcore/RawFetcher.kt#L18)).
- `SourceException`: błąd źródła (zły status, nie-JSON, błąd `pdftotext`) ([RawFetcher.kt:11](src/main/kotlin/pl/panstworp/importcore/RawFetcher.kt#L11)).
- `SourceBlockedException` (od #60): źródło odrzuca zapytania. Przerywa cały przebieg, a nie jeden rekord: `ImportRunRepository.addError` rzuca go dalej, więc w przebiegu zostaje jeden błąd `import` z godziną, od której wolno pytać ponownie.
- `PdfText`: wymienny interfejs „PDF → tekst z układem kolumn” ([PdfText.kt:8](src/main/kotlin/pl/panstworp/importcore/PdfText.kt#L8)). Jedyna implementacja `PdftotextLayout` uruchamia zewnętrzne `pdftotext -layout -enc UTF-8` na pliku tymczasowym ([PdfText.kt:15](src/main/kotlin/pl/panstworp/importcore/PdfText.kt#L15)). `ByteArray.isPdf()` sprawdza nagłówek `%PDF-` ([PdfText.kt:12](src/main/kotlin/pl/panstworp/importcore/PdfText.kt#L12)).
- `ImportLog.kt` (od #20): `ImportRunRepository.addError(log, runId, key, e)` zapisuje błąd rekordu w przebiegu i loguje go ze stack trace'em; bez `runId` (przeliczenie poza przebiegiem) tylko loguje ([ImportLog.kt:10](src/main/kotlin/pl/panstworp/importcore/ImportLog.kt#L10)). `Logger.progress` loguje postęp długiej pętli co `every` elementów i na ostatnim ([ImportLog.kt:17](src/main/kotlin/pl/panstworp/importcore/ImportLog.kt#L17)).
- `JsonObject.str(key)`: pole tekstowe albo null ([RawFetcher.kt:48](src/main/kotlin/pl/panstworp/importcore/RawFetcher.kt#L48)).

## Źródło

Moduł nie zna adresów źródeł. Zasady ruchu sieciowego dotyczą wszystkich modułów importu:

- `User-Agent`: `panstwo-rp/0.1 (+https://github.com/Haduin/panstwo-rp)` ([SourceClient.kt:21](src/main/kotlin/pl/panstworp/importcore/SourceClient.kt#L21)).
- Odstęp między zapytaniami: domyślnie 200 ms, dla wybranych hostów dłuższy (`hostIntervals`). Aplikacja ustawia 750 ms dla `trezor-api.mf.gov.pl` i 1 s dla `api.sejm.gov.pl` (`module` w `api/Application.kt`; przy 200 ms zapora Sejmu odrzucała zapytania po ok. 15 minutach).
- Zerwane połączenie (`IOException`, np. „header parser received no bytes”): `RawFetcher` ponawia zapytanie dwa razy, po 1 s i po 5 s; dopiero potem błąd rekordu. Przekroczenia limitu czasu (`HttpTimeoutException`) nie ponawia: od razu błąd rekordu.
- Blokada: strona zapory „Request Rejected” (200, HTML), 429 albo 503. `RawFetcher` zapisuje kopię, rzuca `SourceBlockedException` i przez `Retry-After` (albo godzinę) nie wysyła do tego hosta żadnego zapytania. Blokadę pamięta do restartu aplikacji, także między przebiegami.
- Timeout połączenia 20 s, timeout zapytania 3 min ([SourceClient.kt:33](src/main/kotlin/pl/panstworp/importcore/SourceClient.kt#L33), [SourceClient.kt:48](src/main/kotlin/pl/panstworp/importcore/SourceClient.kt#L48)).
- Odpowiedź jest „JSON-em” tylko przy statusie 200 i `Content-Type` zawierającym `json` ([RawFetcher.kt:27](src/main/kotlin/pl/panstworp/importcore/RawFetcher.kt#L27)). Wtedy trafia do `body_json`, wszystko inne (PDF, DOCX, HTML, błędy) do `body_bytes`.
- Status inny niż 200 i 204 kończy się `SourceException` po zapisie kopii ([RawFetcher.kt:42](src/main/kotlin/pl/panstworp/importcore/RawFetcher.kt#L42)). 204 przechodzi dalej; o jego znaczeniu decyduje moduł źródła (Trezor: „brak danych”).
- 200 z HTML-em innym niż strona zapory (np. strona przerwy technicznej) nie jest błędem na poziomie `fetch`. Moduł musi wywołać `requireJson()`, inaczej dostanie HTML jako dane.

## Co zapisuje

- `raw_response` (`RawResponseTable`, [ImportTables.kt:27](../persistence/src/main/kotlin/pl/panstworp/persistence/tables/ImportTables.kt#L27); migracja [V2__import_and_processes.sql:20](../persistence/src/main/resources/db/migration/V2__import_and_processes.sql#L20)) przez `RawResponseRepository.save` ([ExposedRawResponseRepository.kt:10](../persistence/src/main/kotlin/pl/panstworp/persistence/repositories/ExposedRawResponseRepository.kt#L10)). Kolumny: `source`, `resource`, `url`, `fetched_at`, `status`, `content_type`, `body_json` albo `body_bytes`, `run_id`.
- `import_error` (`ImportErrorTable`, [ImportTables.kt:19](../persistence/src/main/kotlin/pl/panstworp/persistence/tables/ImportTables.kt#L19)) przez `ImportRunRepository.addError` ([ExposedImportRunRepository.kt:18](../persistence/src/main/kotlin/pl/panstworp/persistence/repositories/ExposedImportRunRepository.kt#L18)).

Krok wyprowadzania czyta kopie przez `RawResponseRepository.latestJson` / `latestFiles` / `latestBytes` ([ExposedRawResponseRepository.kt:24](../persistence/src/main/kotlin/pl/panstworp/persistence/repositories/ExposedRawResponseRepository.kt#L24), [ExposedRawResponseRepository.kt:31](../persistence/src/main/kotlin/pl/panstworp/persistence/repositories/ExposedRawResponseRepository.kt#L31), [ExposedRawResponseRepository.kt:64](../persistence/src/main/kotlin/pl/panstworp/persistence/repositories/ExposedRawResponseRepository.kt#L64)). Każda zwraca najnowszą odpowiedź ze statusem 200 dla zasobu (albo prefiksu zasobu). Nieudane pobranie nie przesłania więc starszej, udanej kopii.

`import_run` zakłada i zamyka `ImportService` w module `api`, nie ten moduł.

## Jak uruchomić

Nie uruchamia się samodzielnie. Aplikacja składa `RawFetcher(sourceClient, RawResponseRepository)` w Koin i przekazuje go do `SejmImport`, `EliImport` i `TrezorImport` ([AppModule.kt:59](../api/src/main/kotlin/pl/panstworp/api/di/AppModule.kt#L59)).

Testy: moduł nie ma własnych testów. Jest sprawdzany pośrednio testami API w `backend/api` (`ProcessImportApiTest`, `ScheduledImportApiTest`, `BudgetImportApiTest`) z `RecordedSourceClient`, który odpowiada nagraniami z `api/src/test/resources/recordings/`, a na brak nagrania zwraca HTTP 500 ([RecordedSourceClient.kt:12](../api/src/test/kotlin/pl/panstworp/api/RecordedSourceClient.kt#L12)).

## Ograniczenia i znane problemy

- Odstęp między zapytaniami jest jeden dla całego klienta: `lastRequest` jest wspólne dla wszystkich hostów ([SourceClient.kt:36](src/main/kotlin/pl/panstworp/importcore/SourceClient.kt#L36)). `hostIntervals` wydłuża odstęp przed zapytaniem do danego hosta, ale nie daje osobnej kolejki per host.
- Ponowienia tylko po błędzie sieci. Status 5xx inny niż 503 to od razu błąd rekordu.
- `Retry-After` czytany tylko w sekundach; data HTTP w nagłówku daje domyślną godzinę blokady.
- Brak cache HTTP (ETag, `If-Modified-Since`). Rolę cache pełni `raw_response`: moduły same sprawdzają, czy zasób już mają.
- `PdftotextLayout` wymaga programu `pdftotext` (poppler-utils) w systemie; jego brak kończy się wyjątkiem ([PdfText.kt:14](src/main/kotlin/pl/panstworp/importcore/PdfText.kt#L14)). Dotyczy też testów API i trybu `rederive` (OSR liczony jest przy wyprowadzaniu).
- Cała treść odpowiedzi jest trzymana w pamięci (`BodyHandlers.ofByteArray`) i w bazie. ADR 0001 dopuszcza późniejsze przeniesienie dużych plików poza bazę.
