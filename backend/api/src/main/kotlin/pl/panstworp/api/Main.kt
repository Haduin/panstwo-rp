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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.jdbc.Database
import org.koin.dsl.module
import org.koin.ktor.ext.inject
import org.koin.ktor.plugin.Koin
import pl.panstworp.persistence.DbConfig
import pl.panstworp.persistence.isUp
import pl.panstworp.persistence.migratedDataSource

fun main() {
    val port = System.getenv("PORT")?.toInt() ?: 8080
    embeddedServer(Netty, port = port) { module(DbConfig.fromEnv()) }.start(wait = true)
}

fun Application.module(dbConfig: DbConfig) {
    val dataSource = dbConfig.migratedDataSource()
    monitor.subscribe(ApplicationStopped) { dataSource.close() }

    install(Koin) { modules(module { single { Database.connect(dataSource) } }) }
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
    }
}

const val OPENAPI_PATH = "/api/openapi.json"

@Serializable
data class Health(val status: AppStatus, val database: DatabaseStatus)

@Serializable
enum class AppStatus { @SerialName("ok") OK, @SerialName("degraded") DEGRADED }

@Serializable
enum class DatabaseStatus { @SerialName("up") UP, @SerialName("down") DOWN }
