package pl.panstworp.api.plugins

import io.github.smiley4.ktoropenapi.OpenApi
import io.github.smiley4.ktoropenapi.config.ExampleEncoder
import io.github.smiley4.ktoropenapi.config.OpenApiVersion
import io.github.smiley4.ktoropenapi.config.SchemaGenerator
import io.github.smiley4.schemakenerator.swagger.data.RefType
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.swagger.v3.oas.models.media.Schema

const val OPENAPI_PATH = "/api/openapi.json"

/** Kontrakt OpenAPI z opisu tras (`ktor-openapi`); trasa z kontraktem w [configureRouting]. */
fun Application.configureOpenApi() {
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
        postBuild = { api, _ -> api.components?.schemas?.values?.forEach(::nullableRefsAsOptional) }
    }
}

/**
 * Pole `T?` z typem złożonym (enum, obiekt) generator zapisuje jako `oneOf: [{nullable: true}, $ref]`, czego nie spełnia
 * żadna wartość (pasuje do obu wariantów). Takie pola DTO pomijamy zamiast wysyłać `null` (`@EncodeDefault(NEVER)`),
 * więc w kontrakcie są zwykłym, niewymaganym `$ref`; wysłany `null` wykryje test kontraktowy.
 */
private fun nullableRefsAsOptional(schema: Schema<*>) {
    schema.properties?.entries?.forEach { entry ->
        val variants = entry.value.oneOf ?: return@forEach
        val ref = variants.singleOrNull { it.`$ref` != null } ?: return@forEach
        // wariant null ma w modelu `types = ["null"]` (3.1), a `nullable` dostaje dopiero przy zapisie jako 3.0
        if (variants.size != 2 || variants.none { it.`$ref` == null && (it.nullable == true || it.types == setOf("null")) }) return@forEach
        entry.setValue(ref)
    }
}
