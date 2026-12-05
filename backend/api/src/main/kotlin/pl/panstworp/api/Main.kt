package pl.panstworp.api

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

    val db by inject<Database>()
    routing {
        get("/api/health") {
            val up = withContext(Dispatchers.IO) { db.isUp() }
            call.respond(
                if (up) HttpStatusCode.OK else HttpStatusCode.ServiceUnavailable,
                Health(status = if (up) "ok" else "degraded", database = if (up) "up" else "down"),
            )
        }
    }
}

@Serializable
data class Health(val status: String, val database: String)
