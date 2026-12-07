// Wspólna infrastruktura importu: klient HTTP do źródeł, zapis surowych odpowiedzi (ADR-0001).
dependencies {
    api(project(":persistence"))
    api(libs.kotlinx.coroutines.core)
    api(libs.slf4j.api)
    implementation(libs.kotlinx.serialization.json)
}
