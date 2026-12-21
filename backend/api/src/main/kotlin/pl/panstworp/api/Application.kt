package pl.panstworp.api

import io.ktor.server.application.Application
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import kotlinx.coroutines.launch
import org.koin.ktor.ext.inject
import pl.panstworp.api.config.AppConfig
import pl.panstworp.api.config.DEFAULT_IMPORT_YEAR
import pl.panstworp.api.config.DEFAULT_TERM
import pl.panstworp.api.di.NightlyImportSettings
import pl.panstworp.api.di.appModule
import pl.panstworp.api.di.configureDI
import pl.panstworp.api.plugins.configureDatabase
import pl.panstworp.api.plugins.configureMonitoring
import pl.panstworp.api.plugins.configureOpenApi
import pl.panstworp.api.plugins.configureRouting
import pl.panstworp.api.plugins.configureSerialization
import pl.panstworp.api.plugins.configureStatusPages
import pl.panstworp.api.services.NightlyImport
import pl.panstworp.importcore.JdkSourceClient
import pl.panstworp.importcore.SourceClient
import pl.panstworp.persistence.database.DatabaseConfig
import java.time.Clock
import java.time.Duration
import java.time.ZoneId

fun main() {
    val config = AppConfig.load()
    embeddedServer(Netty, port = config.port) {
        module(config.database, importYear = config.importYear, importTerm = config.importTerm)
    }.start(wait = true)
}

/** [clock] wyznacza „dziś” dla etykiety ustawy; w testach stały. [importYear], [importTerm]: rok i kadencja nocnego importu. */
fun Application.module(
    databaseConfig: DatabaseConfig,
    // Trezor: 200 zapytań na minutę i 5000 na godzinę; 750 ms daje 80 na minutę i 4800 na godzinę.
    // API Sejmu: przy 200 ms zapora odrzucała zapytania po ok. 15 minutach (2026-12-09).
    // shortcut: 1 s bez pomiaru granicy zapory; gdy blokada wróci przy pełnej kadencji, wydłużyć i zmierzyć na spokojnym przebiegu
    sourceClient: SourceClient = JdkSourceClient(
        hostIntervals = mapOf("trezor-api.mf.gov.pl" to Duration.ofMillis(750), "api.sejm.gov.pl" to Duration.ofSeconds(1)),
    ),
    clock: Clock = Clock.system(ZoneId.of("Europe/Warsaw")),
    importYear: Int = DEFAULT_IMPORT_YEAR,
    importTerm: Int = DEFAULT_TERM,
) {
    val database = configureDatabase(databaseConfig)
    configureDI(appModule(database, sourceClient, clock, scope = this, NightlyImportSettings(importTerm, importYear)))
    configureSerialization()
    configureMonitoring()
    configureStatusPages()
    configureOpenApi()
    configureRouting()

    val nightly by inject<NightlyImport>()
    launch { nightly.run() }
}
