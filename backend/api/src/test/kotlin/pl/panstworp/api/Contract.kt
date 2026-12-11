package pl.panstworp.api

import pl.panstworp.api.plugins.OPENAPI_PATH
import com.atlassian.oai.validator.OpenApiInteractionValidator
import com.atlassian.oai.validator.model.Request
import com.atlassian.oai.validator.model.SimpleResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.fail

/** Kontrakt API: spec generowany przez ktor-openapi z opisu tras i jego kopia w openapi/openapi.json. */
object Contract {
    private val specFile = File(System.getProperty("openapi.spec") ?: error("brak openapi.spec (ustawia Gradle)"))
    private val update = System.getProperty("openapi.update") == "true"
    private val prettyJson = Json { prettyPrint = true }

    suspend fun liveSpec(client: HttpClient): String =
        prettyJson.encodeToString(JsonElement.serializer(), Json.parseToJsonElement(client.get(OPENAPI_PATH).bodyAsText())) + "\n"

    /** openapi/openapi.json musi być równy specowi aplikacji; z `-PupdateOpenApi` jest nadpisywany. */
    fun assertSpecFileUpToDate(liveSpec: String) {
        if (update) return specFile.also { it.parentFile.mkdirs() }.writeText(liveSpec)
        assertEquals(specFile.takeIf { it.exists() }?.readText(), liveSpec,
            "openapi/openapi.json nie odpowiada trasom; odśwież: ./gradlew :api:test -PupdateOpenApi")
    }

    suspend fun assertResponseMatches(client: HttpClient, method: String, path: String, response: HttpResponse) {
        val validator = OpenApiInteractionValidator.createForInlineApiSpecification(liveSpec(client)).build()
        val simple = SimpleResponse.Builder.status(response.status.value)
            .withContentType("application/json")
            .withBody(response.bodyAsText())
            .build()
        val report = validator.validateResponse(path, Request.Method.valueOf(method), simple)
        if (report.hasErrors()) fail("Odpowiedź niezgodna z OpenAPI:\n$report")
    }
}
