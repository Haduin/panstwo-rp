package pl.panstworp.api

import com.atlassian.oai.validator.OpenApiInteractionValidator
import com.atlassian.oai.validator.model.Request
import com.atlassian.oai.validator.model.SimpleResponse
import kotlin.test.fail

/** Walidacja odpowiedzi backendu względem ręcznie pisanego openapi/openapi.yaml. */
object Contract {
    private val validator = OpenApiInteractionValidator
        .createFor(System.getProperty("openapi.spec") ?: error("brak openapi.spec (ustawia Gradle)"))
        .build()

    fun assertResponseMatches(method: String, path: String, status: Int, body: String) {
        val response = SimpleResponse.Builder.status(status)
            .withContentType("application/json")
            .withBody(body)
            .build()
        val report = validator.validateResponse(path, Request.Method.valueOf(method), response)
        if (report.hasErrors()) fail("Odpowiedź niezgodna z OpenAPI:\n$report")
    }
}
