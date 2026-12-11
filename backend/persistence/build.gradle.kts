dependencies {
    api(project(":domain"))
    api(libs.exposed.jdbc)
    implementation(libs.exposed.json)
    implementation(libs.exposed.java.time)
    api(libs.hikari)
    api(libs.kotlinx.coroutines.core)
    implementation(libs.slf4j.api)
    implementation(libs.flyway.postgresql)
    runtimeOnly(libs.postgresql)
}
