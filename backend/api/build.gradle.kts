plugins {
    application
    alias(libs.plugins.kotlin.serialization)
}

application { mainClass = "pl.panstworp.api.ApplicationKt" }

dependencies {
    implementation(project(":domain"))
    implementation(project(":persistence"))
    implementation(project(":import-core"))
    implementation(project(":import-sejm"))
    implementation(project(":import-eli"))
    implementation(project(":import-budget"))
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.serialization.json)
    implementation(libs.ktor.server.call.logging)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.koin.ktor)
    implementation(libs.ktor.openapi)
    // typy z sygnatury SchemaGenerator.kotlinx(); ktor-openapi trzyma je tylko w runtime
    implementation(libs.schema.kenerator.core)
    implementation(libs.schema.kenerator.swagger)
    implementation(libs.kotlinx.coroutines.slf4j)
    runtimeOnly(libs.logback)

    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.testcontainers.postgresql)
    testImplementation(libs.openapi.validator)
}

val openApiSpec = rootDir.resolve("../openapi/openapi.json").canonicalPath

tasks.test {
    systemProperty("openapi.spec", openApiSpec)
    inputs.file(openApiSpec).optional()
    // ./gradlew :api:test -PupdateOpenApi zapisuje spec z tras do openapi/openapi.json
    // właściwość czytana przy konfiguracji: configuration cache nie pozwala sięgać po `project` w trakcie wykonania
    val updateOpenApi = project.hasProperty("updateOpenApi")
    if (updateOpenApi) systemProperty("openapi.update", "true")
    outputs.upToDateWhen { !updateOpenApi }
    // zapis openapi.json to efekt uboczny spoza wyjść zadania: wynik z build cache by go pominął
    outputs.cacheIf { !updateOpenApi }
}

// Lokalnie zmienne z ../.env (poza repo); zmienne już ustawione w powłoce mają pierwszeństwo.
tasks.named<JavaExec>("run") {
    rootDir.resolve("../.env").takeIf { it.exists() }?.readLines()
        ?.map { it.trim() }?.filter { it.isNotEmpty() && !it.startsWith("#") && "=" in it }
        ?.forEach { line ->
            val (key, value) = line.split("=", limit = 2)
            if (System.getenv(key) == null) environment(key, value)
        }
}
