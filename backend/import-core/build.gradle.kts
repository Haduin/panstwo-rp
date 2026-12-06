// Wspólna infrastruktura importu: klient HTTP do źródeł, zapis surowych odpowiedzi (ADR-0001).
dependencies {
    api(project(":persistence"))
    api(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
}
