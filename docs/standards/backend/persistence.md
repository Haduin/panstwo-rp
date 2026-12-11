# Persistence (Exposed, Flyway)

### Schemat tylko migracjami Flyway
**Rób:** nowy plik `persistence/src/main/resources/db/migration/V{n}__{opis}.sql`, nazwy tabel i kolumn w `snake_case`.
**Unikaj:** edycji migracji, która już jest na `main`, i `SchemaUtils.create`.
**Dlaczego:** baza deweloperska i testowa muszą dojść do tego samego stanu.

### Tabele Exposed są `internal`, na zewnątrz wychodzą repozytoria
**Rób:** `internal object XTable` w `tables/<Obszar>Tables.kt`, zapytania w DSL Exposed (`selectAll().where { ... }`, `upsert`, `batchInsert`); interfejs `XRepository` z rekordami (`StoredProcess`, `ImportRunRecord`) w `repositories/XRepository.kt`, implementacja `ExposedXRepository` obok. Na wyjściu zwykłe typy (`LegislativeProcess`, rekordy `*Record`/`Stored*`).
**Unikaj:** encji DAO (`IntEntity`, `Entity`), `ResultRow` i obiektów tabel poza modułem `persistence` oraz zależności od `ExposedXRepository` poza `di/AppModule.kt`.
**Dlaczego:** import i API nie zależą od kształtu tabel ani od Exposed, a test może podstawić prostą implementację interfejsu.

### Metody repozytorium są `suspend`, transakcja przez `dbQuery`
**Rób:** `override suspend fun x(...) = db.dbQuery { ... }` (`database/Transactions.kt`: `suspendTransaction` na `Dispatchers.IO`); jedna operacja domenowa (np. `replaceMonth`) to jedna transakcja.
**Unikaj:** `transaction(db)` i `withContext(Dispatchers.IO)` poza `dbQuery`, `!!` na kolumnach (zamiast tego `ResultRow.required` z komunikatem).
**Dlaczego:** JDBC blokuje, więc nie może zajmować wątków Ktora; wspólny punkt wejścia pilnuje dispatchera i transakcji.

### Pula i migracje z `DatabaseFactory`
**Rób:** `DatabaseFactory.dataSource(config)` (Hikari: `maximumPoolSize`, `isAutoCommit = false`, `READ_COMMITTED`, `validate()`), potem `runMigrations(dataSource)` i `DatabaseFactory.connect`; w aplikacji przez `configureDatabase` (`api/plugins/Database.kt`), które zamyka pulę przy zatrzymaniu.
**Unikaj:** `Database.connect(url)` bez puli i osobnej konfiguracji Hikari w innych modułach.
**Dlaczego:** jedna pula na proces i te same migracje w aplikacji i testach.

### Czas w UTC, daty bez strefy
**Rób:** `Instant` w kodzie, `timestamptz` w bazie (konwersja `odt()`); daty etapów jako `LocalDate`. Czas z API Sejmu (bez strefy) interpretuj jako `Europe/Warsaw`.
**Unikaj:** `LocalDateTime` w domenie i bazie.
**Dlaczego:** porównania „zmienione po” muszą być jednoznaczne.

### Wzorce LIKE zawsze przez `escapeLike`
**Rób:** `LikePattern(escapeLike(input) + "%", '\\')`.
**Unikaj:** wklejania tekstu użytkownika do wzorca.
**Dlaczego:** `%` i `_` w zapytaniu zmieniają wynik wyszukiwania.
