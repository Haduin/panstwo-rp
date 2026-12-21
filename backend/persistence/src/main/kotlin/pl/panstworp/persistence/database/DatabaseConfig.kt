package pl.panstworp.persistence.database

/** Połączenie z PostgreSQL; [maxPoolSize]: liczba połączeń w puli Hikari. */
data class DatabaseConfig(
    val url: String,
    val user: String,
    val password: String,
    val maxPoolSize: Int = 10,
) {
    companion object {
        fun fromEnv(env: (String) -> String? = System::getenv) = DatabaseConfig(
            url = env.required("DB_URL"),
            user = env.required("DB_USER"),
            password = env.required("DB_PASSWORD"),
            maxPoolSize = env("DB_MAX_POOL_SIZE")?.toIntOrNull() ?: 10,
        )

        private fun ((String) -> String?).required(name: String) =
            this(name) ?: error("Brak zmiennej środowiskowej $name (zob. .env.example)")
    }
}
