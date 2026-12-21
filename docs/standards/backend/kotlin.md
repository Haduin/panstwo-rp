# Kotlin (backend)

### Bez `!!` w kodzie produkcyjnym
**Rób:** brak wartości obsłuż jawnie: `?: error("polski komunikat z kontekstem")`, `?: throw NotFoundException(...)` w trasie, `ResultRow.required(column)` w repozytorium, `?.let`/`orEmpty()`, gdy brak jest dozwolony. W testach `!!` przy `javaClass.getResource(...)` jest w porządku.
**Unikaj:** `!!` w `src/main` i `lateinit` tam, gdzie wartość może przyjść z konstruktora.
**Dlaczego:** `NullPointerException` bez komunikatu nie mówi, który rekord ze źródła był zepsuty.

### Niezmienniki przez `require`, `check` i `error`
**Rób:** `require(...)` dla złych argumentów, `check(...)` dla złego stanu, `error("...")` dla wartości, która nie powinna wystąpić (np. `AppConfig.fromEnv`). Komunikat po polsku, z wartością, która zawiodła. W imporcie taki wyjątek łapie `recordOrNull` i zapisuje jako błąd rekordu.
**Unikaj:** własnych klas wyjątków dla pojedynczego przypadku i `Result`/klas `sealed` do sygnalizowania błędów, dopóki kod nie potrzebuje rozróżniać ich rodzajów.
**Dlaczego:** jeden sposób zgłaszania błędów, który `StatusPages` i `ImportLog` już obsługują.
