package pl.panstworp.api.routes

import io.github.smiley4.ktoropenapi.get
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import org.jetbrains.exposed.v1.jdbc.Database
import org.koin.ktor.ext.inject
import pl.panstworp.api.models.AppStatus
import pl.panstworp.api.models.DatabaseStatus
import pl.panstworp.api.models.Health
import pl.panstworp.persistence.database.isUp

fun Route.healthRoutes() {
    val database by inject<Database>()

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
        if (database.isUp()) call.respond(HttpStatusCode.OK, Health(AppStatus.OK, DatabaseStatus.UP))
        else call.respond(HttpStatusCode.ServiceUnavailable, Health(AppStatus.DEGRADED, DatabaseStatus.DOWN))
    }
}
