package pl.panstworp.api.plugins

import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import org.jetbrains.exposed.v1.jdbc.Database
import pl.panstworp.persistence.database.DatabaseConfig
import pl.panstworp.persistence.database.DatabaseFactory
import pl.panstworp.persistence.database.runMigrations

/** Pula połączeń z migracjami Flyway; pula zamyka się razem z aplikacją. */
fun Application.configureDatabase(config: DatabaseConfig): Database {
    val dataSource = DatabaseFactory.dataSource(config)
    monitor.subscribe(ApplicationStopped) { dataSource.close() }
    runMigrations(dataSource)
    return DatabaseFactory.connect(dataSource)
}
