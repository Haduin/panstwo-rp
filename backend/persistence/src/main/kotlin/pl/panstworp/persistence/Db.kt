package pl.panstworp.persistence

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.slf4j.LoggerFactory

data class DbConfig(val url: String, val user: String, val password: String) {
    companion object {
        fun fromEnv(env: (String) -> String? = System::getenv) = DbConfig(
            env.required("DB_URL"), env.required("DB_USER"), env.required("DB_PASSWORD"),
        )
        private fun ((String) -> String?).required(name: String) =
            this(name) ?: error("Brak zmiennej środowiskowej $name (zob. .env.example)")
    }
}

const val SCHEMA = "panstwo"

/** Pula połączeń do bazy po uruchomieniu migracji Flyway. */
fun DbConfig.migratedDataSource(): HikariDataSource {
    val dataSource = HikariDataSource(HikariConfig().also {
        it.jdbcUrl = url
        it.username = user
        it.password = password
        it.schema = SCHEMA
        it.connectionTimeout = 5_000 // health check ma odpowiedzieć 503 szybko, nie po domyślnych 30 s
    })
    val result = Flyway.configure().dataSource(dataSource).schemas(SCHEMA).load().migrate()
    LoggerFactory.getLogger("pl.panstworp.persistence.Db")
        .info("Migracje bazy: zastosowane {}, wersja schematu {}", result.migrationsExecuted, result.targetSchemaVersion ?: result.initialSchemaVersion)
    return dataSource
}

fun Database.isUp(): Boolean = runCatching { transaction(this) { exec("SELECT 1") } }.isSuccess
