package pl.panstworp.api.plugins

import io.github.smiley4.ktoropenapi.openApi
import io.ktor.server.application.Application
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import pl.panstworp.api.routes.budgetRoutes
import pl.panstworp.api.routes.governmentRoutes
import pl.panstworp.api.routes.healthRoutes
import pl.panstworp.api.routes.importRoutes
import pl.panstworp.api.routes.processRoutes
import pl.panstworp.api.routes.publicFinanceRoutes
import pl.panstworp.api.routes.sourceRoutes
import pl.panstworp.api.routes.votingRoutes

fun Application.configureRouting() {
    routing {
        route(OPENAPI_PATH) { openApi() }
        healthRoutes()
        processRoutes()
        budgetRoutes()
        importRoutes()
        votingRoutes()
        sourceRoutes()
        governmentRoutes()
        publicFinanceRoutes()
    }
}
