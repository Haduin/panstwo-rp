plugins {
    application
    alias(libs.plugins.kotlin.serialization)
}

application { mainClass = "pl.panstworp.api.MainKt" }

dependencies {
    implementation(project(":domain"))
    implementation(project(":persistence"))
    implementation(project(":import-sejm"))
    implementation(project(":import-eli"))
    implementation(project(":import-budget"))
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.serialization.json)
    implementation(libs.koin.ktor)
    runtimeOnly(libs.logback)

    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.testcontainers.postgresql)
    testImplementation(libs.openapi.validator)
}

val openApiSpec = rootDir.resolve("../openapi/openapi.yaml").canonicalPath

tasks.test { systemProperty("openapi.spec", openApiSpec) }

// Lokalnie zmienne z ../.env (poza repo); zmienne już ustawione w powłoce mają pierwszeństwo.
tasks.named<JavaExec>("run") {
    rootDir.resolve("../.env").takeIf { it.exists() }?.readLines()
        ?.map { it.trim() }?.filter { it.isNotEmpty() && !it.startsWith("#") && "=" in it }
        ?.forEach { line ->
            val (key, value) = line.split("=", limit = 2)
            if (System.getenv(key) == null) environment(key, value)
        }
}
