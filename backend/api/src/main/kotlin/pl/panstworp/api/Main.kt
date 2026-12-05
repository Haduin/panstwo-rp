package pl.panstworp.api

import io.github.smiley4.ktoropenapi.OpenApi
import io.github.smiley4.ktoropenapi.config.ExampleEncoder
import io.github.smiley4.ktoropenapi.config.OpenApiVersion
import io.github.smiley4.ktoropenapi.config.SchemaGenerator
import io.github.smiley4.ktoropenapi.get
import io.github.smiley4.ktoropenapi.openApi
import io.github.smiley4.schemakenerator.swagger.data.RefType
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.response.respond
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import java.io.File
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.jdbc.Database
import org.koin.dsl.module
import org.koin.ktor.ext.inject
import org.koin.ktor.plugin.Koin
import pl.panstworp.importcore.JdkSourceClient
import pl.panstworp.importcore.RawFetcher
import pl.panstworp.importcore.SourceClient
import pl.panstworp.importbudget.TrezorImport
import pl.panstworp.importsejm.SejmImport
import pl.panstworp.persistence.Budget
import pl.panstworp.persistence.DbConfig
import pl.panstworp.persistence.ImportRuns
import pl.panstworp.persistence.Processes
import pl.panstworp.persistence.RawResponses
import pl.panstworp.persistence.isUp
import pl.panstworp.persistence.migratedDataSource

fun main() {
    val dotEnv = findDotEnv()
    // zmienne ustawione w powłoce mają pierwszeństwo przed .env
    val env = { name: String -> System.getenv(name) ?: dotEnv[name] }
    val port = env("PORT")?.toInt() ?: 8080
    embeddedServer(Netty, port = port) { module(DbConfig.fromEnv(env)) }.start(wait = true)
}

/** .env z katalogu roboczego lub nadrzędnych (IDE uruchamia MainKt z różnych katalogów). */
private fun findDotEnv(): Map<String, String> =
    generateSequence(File("").absoluteFile) { it.parentFile }
        .map { File(it, ".env") }.firstOrNull { it.isFile }
        ?.readLines()?.map { it.trim() }
        ?.filter { it.isNotEmpty() && !it.startsWith("#") && "=" in it }
        ?.associate { it.substringBefore("=") to it.substringAfter("=") }
        .orEmpty()

fun Application.module(
    dbConfig: DbConfig,
    // Trezor: 200 zapytań na minutę i 5000 na godzinę; 750 ms daje 80 na minutę i 4800 na godzinę.
    sourceClient: SourceClient = JdkSourceClient(hostIntervals = mapOf("trezor-api.mf.gov.pl" to Duration.ofMillis(750))),
) {
    val dataSource = dbConfig.migratedDataSource()
    monitor.subscribe(ApplicationStopped) { dataSource.close() }

    val app = this
    install(Koin) {
        modules(module {
            single { Database.connect(dataSource) }
            single { ImportRuns(get()) }
            single { RawResponses(get()) }
            single { Processes(get()) }
            single { RawFetcher(sourceClient, get()) }
            single { SejmImport(get(), get(), get(), get()) }
            single { Budget(get()) }
            single { TrezorImport(get(), get(), get(), get()) }
            single { ImportService(get(), get(), get(), app) }
        })
    }
    install(ContentNegotiation) { json() }
    install(OpenApi) {
        // 3.0: wersja, którą obsługują walidator kontraktu w testach i openapi-generator
        openApiVersion = OpenApiVersion.V3_0
        info {
            title = "Państwo RP API"
            version = "0.1.0"
        }
        schemas {
            // krótkie nazwy schematów (Health, nie pl.panstworp.api.Health) dla czytelnego klienta TS
            generator = SchemaGenerator.kotlinx { referencePath = RefType.OPENAPI_SIMPLE }
        }
        examples { encoder(ExampleEncoder.kotlinx()) }
    }

    val db by inject<Database>()
    routing {
        route(OPENAPI_PATH) { openApi() }

        get("/api/health", {
            operationId = "getHealth"
            tags = listOf("health")
            summary = "Stan aplikacji i połączenia z bazą"
            response {
                code(HttpStatusCode.OK) {
                    description = "Aplikacja działa, baza odpowiada."
                    body<Health> { example("ok") { value = Health(AppStatus.OK, DatabaseStatus.UP) } }
                }
                code(HttpStatusCode.ServiceUnavailable) {
                    description = "Aplikacja działa, ale baza nie odpowiada."
                    body<Health> { example("degraded") { value = Health(AppStatus.DEGRADED, DatabaseStatus.DOWN) } }
                }
            }
        }) {
            val up = withContext(Dispatchers.IO) { db.isUp() }
            if (up) call.respond(HttpStatusCode.OK, Health(AppStatus.OK, DatabaseStatus.UP))
            else call.respond(HttpStatusCode.ServiceUnavailable, Health(AppStatus.DEGRADED, DatabaseStatus.DOWN))
        }

        processRoutes()
        budgetRoutes()
        importRoutes()
    }
}

const val OPENAPI_PATH = "/api/openapi.json"

@Serializable
data class Health(val status: AppStatus, val database: DatabaseStatus)

@Serializable
enum class AppStatus { @SerialName("ok") OK, @SerialName("degraded") DEGRADED }

@Serializable
enum class DatabaseStatus { @SerialName("up") UP, @SerialName("down") DOWN }
