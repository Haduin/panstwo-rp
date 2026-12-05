rootProject.name = "panstwo-rp"

include("domain", "persistence", "import-sejm", "import-eli", "import-budget", "api")

dependencyResolutionManagement {
    repositories { mavenCentral() }
}
