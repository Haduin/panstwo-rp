dependencies {
    implementation(project(":domain"))
    implementation(project(":import-core"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.poi.ooxml)
}
