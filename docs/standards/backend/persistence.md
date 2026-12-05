# Persistence (Exposed, Flyway)

### Schemat tylko migracjami Flyway
**Rób:** nowy plik `persistence/src/main/resources/db/migration/V{n}__{opis}.sql`, nazwy tabel i kolumn w `snake_case`.
**Unikaj:** edycji migracji, która już jest na `main`, i `SchemaUtils.create`.
**Dlaczego:** baza deweloperska i testowa muszą dojść do tego samego stanu.

### Tabele Exposed są `internal`, na zewnątrz wychodzą repozytoria
**Rób:** `internal object XTable` w `Tables.kt`; klasa repozytorium (`Processes`, `RawResponses`) z `transaction(db)` w środku i zwykłymi typami (`LegislativeProcess`, rekordy `*Record`) na wyjściu.
**Unikaj:** `ResultRow` i obiektów tabel poza modułem `persistence`.
**Dlaczego:** import i API nie zależą od kształtu tabel.

### Czas w UTC, daty bez strefy
**Rób:** `Instant` w kodzie, `timestamptz` w bazie (konwersja `odt()`); daty etapów jako `LocalDate`. Czas z API Sejmu (bez strefy) interpretuj jako `Europe/Warsaw`.
**Unikaj:** `LocalDateTime` w domenie i bazie.
**Dlaczego:** porównania „zmienione po” muszą być jednoznaczne.

### Wzorce LIKE zawsze przez `escapeLike`
**Rób:** `LikePattern(escapeLike(input) + "%", '\\')`.
**Unikaj:** wklejania tekstu użytkownika do wzorca.
**Dlaczego:** `%` i `_` w zapytaniu zmieniają wynik wyszukiwania.
