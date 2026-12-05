dependencies {
    implementation(project(":domain"))
    api(libs.exposed.jdbc)
    api(libs.hikari)
    implementation(libs.flyway.postgresql)
    runtimeOnly(libs.postgresql)
}
