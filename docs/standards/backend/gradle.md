# Gradle (backend)

### Konfiguracja zgodna z configuration cache i build cache
**Rób:** właściwości projektu czytaj przy konfiguracji do zmiennej (`val updateOpenApi = project.hasProperty("updateOpenApi")` w `api/build.gradle.kts`) i używaj jej w lambdach zadania. Zadanie z efektem ubocznym poza swoimi wyjściami (zapis `openapi/openapi.json`) wyłącz z build cache przez `outputs.cacheIf { ... }`. Ustawienia w `backend/gradle.properties` (configuration cache, build cache, `parallel`) zostają włączone.
**Unikaj:** `project` wewnątrz `doFirst`/`doLast`/`upToDateWhen` i wyłączania configuration cache dla jednego zadania.
**Dlaczego:** sięgnięcie po `project` w trakcie wykonania przerywa build z włączonym configuration cache, a wynik z build cache pominąłby efekt uboczny zadania.

### Zależności przez katalog wersji
**Rób:** wersję i współrzędne biblioteki dopisz w `backend/gradle/libs.versions.toml`, a w module odwołaj się aliasem (`testImplementation(libs.testcontainers.postgresql)`).
**Unikaj:** współrzędnych `"grupa:artefakt:wersja"` w `*.gradle.kts`.
**Dlaczego:** jedna wersja biblioteki w całym backendzie i jedno miejsce przy aktualizacji.
