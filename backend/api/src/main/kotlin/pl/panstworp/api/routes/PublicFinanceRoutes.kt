package pl.panstworp.api.routes

import io.github.smiley4.ktoropenapi.get
import io.ktor.http.HttpStatusCode
import io.ktor.server.plugins.NotFoundException
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import org.koin.ktor.ext.inject
import pl.panstworp.api.models.Problem
import pl.panstworp.api.models.PublicFinanceEntity
import pl.panstworp.api.models.PublicFinanceRow
import pl.panstworp.api.models.QuarterValue
import pl.panstworp.api.services.PublicFinanceService

fun Route.publicFinanceRoutes() {
    val publicFinance by inject<PublicFinanceService>()

    get("/api/public-finance/entities/{entity}", {
        operationId = "getPublicFinanceEntity"
        tags = listOf("public-finance")
        summary = "Szeregi kwartalne podmiotu sektora finansów publicznych: przychody, koszty i wynik (MF, dane.gov.pl, zbiór 4315)"
        description = "Wartości za kwartał, nie narastająco (rok = suma czterech kwartałów), w jednostce wiersza: `mln zł` (BP, FUS, FER, FP, NFZ, BGK) " +
            "albo `mld zł` (JST). Ujęcia się różnią: budżet państwa i JST kasowo, fundusze według planów finansowych. Podmiotów nie należy sumować: " +
            "dotacje z budżetu są też przychodem funduszy i JST. Wiersze w kolejności arkusza MF; podpozycje („w tym”, „ze składek”) bez wcięć."
        request {
            pathParameter<String>("entity") { description = "Arkusz MF: BP, JST, FUS, FER, FP, NFZ albo BGK (wielkość liter bez znaczenia)" }
        }
        response {
            code(HttpStatusCode.OK) {
                description = "Pozycje podmiotu z wartościami kwartalnymi od najstarszego kwartału."
                body<PublicFinanceEntity> { example("NFZ, 2025") { value = EXAMPLE_NFZ } }
            }
            code(HttpStatusCode.NotFound) { description = "Nieznany podmiot albo szeregów jeszcze nie zaimportowano."; body<Problem>() }
        }
    }) {
        val entity = call.parameters["entity"].orEmpty().uppercase()
        call.respond(publicFinance.entity(entity) ?: throw NotFoundException("Brak szeregów MF dla podmiotu $entity."))
    }
}

// MF, szeregi czasowe finanse publiczne (dane.gov.pl, plik z 2026-11-02); suma kwartałów 2025: przychody 213,7 mld zł, składki 170,2 mld zł.
private val EXAMPLE_NFZ = PublicFinanceEntity(
    entity = "NFZ",
    sourceUrl = "https://api.dane.gov.pl/media/resources/20261102/Szeregi_czasowe__finanse_publiczne.xlsx",
    fetchedAt = "2026-12-11T03:20:00Z",
    rows = listOf(
        PublicFinanceRow("Narodowy Fundusz Zdrowia", "Przychody", "mln zł", listOf(QuarterValue(2025, 4, 56_046.79085))),
        PublicFinanceRow("Narodowy Fundusz Zdrowia", "ze składek", "mln zł", listOf(QuarterValue(2025, 4, 43_714.99509))),
    ),
)
