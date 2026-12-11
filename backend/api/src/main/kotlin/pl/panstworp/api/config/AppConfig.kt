package pl.panstworp.api.config

import pl.panstworp.persistence.database.DatabaseConfig
import java.io.File

/** Kadencja Sejmu, gdy żądanie albo konfiguracja jej nie podaje. */
const val DEFAULT_TERM = 10

/** Rok POC; nocny import pobiera go niezależnie od daty (zmienna `IMPORT_YEAR`). */
const val DEFAULT_IMPORT_YEAR = 2026

/** Konfiguracja procesu `api`: port HTTP, baza oraz kadencja i rok nocnego importu. */
data class AppConfig(
    val port: Int,
    val database: DatabaseConfig,
    val importTerm: Int,
    val importYear: Int,
) {
    companion object {
        /** Zmienne środowiskowe; brakujące uzupełnia `.env` (zmienne ustawione w powłoce mają pierwszeństwo). */
        fun load(): AppConfig {
            val dotEnv = findDotEnv()
            return fromEnv { name -> System.getenv(name) ?: dotEnv[name] }
        }

        fun fromEnv(env: (String) -> String?) = AppConfig(
            port = env.int("PORT") ?: 8080,
            database = DatabaseConfig.fromEnv(env),
            importTerm = env.int("IMPORT_TERM") ?: DEFAULT_TERM,
            importYear = env.int("IMPORT_YEAR") ?: DEFAULT_IMPORT_YEAR,
        )

        private fun ((String) -> String?).int(name: String): Int? =
            this(name)?.let { it.toIntOrNull() ?: error("Zmienna $name nie jest liczbą: $it") }

        /** .env z katalogu roboczego lub nadrzędnych (IDE uruchamia aplikację z różnych katalogów). */
        private fun findDotEnv(): Map<String, String> =
            generateSequence(File("").absoluteFile) { it.parentFile }
                .map { File(it, ".env") }
                .firstOrNull { it.isFile }
                ?.readLines()
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && !it.startsWith("#") && "=" in it }
                ?.associate { it.substringBefore("=") to it.substringAfter("=") }
                .orEmpty()
    }
}
