package pl.panstworp.persistence.database

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.v1.jdbc.Database
import javax.sql.DataSource

/** Schemat aplikacji w bazie; tabele i migracje Flyway żyją tylko w nim. */
const val SCHEMA = "panstwo"

object DatabaseFactory {
    /** Pula połączeń; zamyka ją ten, kto ją utworzył (aplikacja przy zatrzymaniu). */
    fun dataSource(config: DatabaseConfig): HikariDataSource = HikariDataSource(
        HikariConfig().apply {
            jdbcUrl = config.url
            username = config.user
            password = config.password
            schema = SCHEMA
            maximumPoolSize = config.maxPoolSize
            isAutoCommit = false
            transactionIsolation = "TRANSACTION_READ_COMMITTED"
            connectionTimeout = 5_000 // health check ma odpowiedzieć 503 szybko, nie po domyślnych 30 s
            validate()
        },
    )

    fun connect(dataSource: DataSource): Database = Database.connect(dataSource)
}
