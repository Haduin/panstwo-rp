package pl.panstworp.api.routes

import io.github.smiley4.ktoropenapi.get
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import org.koin.ktor.ext.inject
import pl.panstworp.api.models.MinisterRoleDto
import pl.panstworp.api.services.GovernmentService

fun Route.governmentRoutes() {
    val government by inject<GovernmentService>()

    get("/api/government/ministers", {
        operationId = "listMinisterRoles"
        tags = listOf("government")
        summary = "Skład Rady Ministrów w czasie: urzędy osób z postanowień Prezydenta o powołaniu i odwołaniu"
        description = "Bez wiceministrów (nie ma ich w Monitorze Polskim). Urzędy objęte przed 2023 r. i niczym potem niezmienione nie występują."
        response {
            code(HttpStatusCode.OK) {
                description = "Najpierw urzędy sprawowane dziś (alfabetycznie), potem od ostatnio zakończonych."
                body<List<MinisterRoleDto>> {
                    example("Minister Finansów i Gospodarki") { value = listOf(MinisterRoleDto("Minister Finansów i Gospodarki", "Andrzej Domański", "2025-07-24", null, "MP/2025/690")) }
                }
            }
        }
    }) {
        call.respond(government.ministerRoles())
    }
}
