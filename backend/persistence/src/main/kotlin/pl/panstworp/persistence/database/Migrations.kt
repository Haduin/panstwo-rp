package pl.panstworp.persistence.database

import org.flywaydb.core.Flyway
import org.slf4j.LoggerFactory
import javax.sql.DataSource

/** Migracje Flyway z `db/migration`; schemat zmieniamy tylko nimi. */
fun runMigrations(dataSource: DataSource) {
    val result = Flyway.configure()
        .dataSource(dataSource)
        .schemas(SCHEMA)
        .locations("classpath:db/migration")
        .load()
        .migrate()
    LoggerFactory.getLogger("pl.panstworp.persistence.database.Migrations")
        .info("Migracje bazy: zastosowane {}, wersja schematu {}", result.migrationsExecuted, result.targetSchemaVersion ?: result.initialSchemaVersion)
}
