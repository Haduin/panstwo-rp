package pl.panstworp.domain

/** Miejsce, w którym projekt ustawy aktualnie jest; ustawa (po podpisie Prezydenta) nie ma statusu. */
enum class ProjectStatus { IN_SEJM, PASSED_BY_SEJM, IN_SENATE, WITH_PRESIDENT, VETOED, REFERRED_TO_TRIBUNAL, REJECTED }

/**
 * Status projektu z ostatniego rozstrzygającego etapu albo null dla ustawy.
 * Decyduje typ etapu z API Sejmu; nazwa etapu tylko wtedy, gdy typu brak.
 */
fun projectStatus(stages: List<Stage>): ProjectStatus? {
    for (stage in stages.flatten().asReversed()) {
        when (stage.type ?: typeFromName(stage.name)) {
            "PresidentSignature" -> return null
            "PresidentToTribunal" -> return ProjectStatus.REFERRED_TO_TRIBUNAL
            "Veto" -> return ProjectStatus.VETOED
            // „nie uchwalona ponownie” = weto utrzymane; ustawa uchwalona ponownie wraca do podpisu
            "PresidentMotionConsideration" ->
                return if (stage.decision?.startsWith("nie ") == true) ProjectStatus.VETOED else ProjectStatus.WITH_PRESIDENT
            "ToPresident" -> return ProjectStatus.WITH_PRESIDENT
            "SenatePosition", "SenatePositionConsideration" -> return ProjectStatus.IN_SENATE
            "End" -> when {
                stage.name == "Uchwalono" -> {}
                stage.name.startsWith("nie uchwalona ponownie") -> return ProjectStatus.VETOED
                // shortcut: wycofany projekt też jest „odrzucony” (słownik nie ma osobnego statusu); rozdzielić, gdy UI będzie tego potrzebować
                else -> return ProjectStatus.REJECTED
            }
            "SejmReading" -> when (stage.decision) {
                "uchwalono" -> return ProjectStatus.PASSED_BY_SEJM
                "odrzucono", "odrzucony" -> return ProjectStatus.REJECTED
            }
        }
    }
    return ProjectStatus.IN_SEJM
}

private fun typeFromName(name: String): String? = when {
    Regex("zawetowa|odmówił podpisania|weto").containsMatchIn(name) -> "Veto"
    "podpisał" in name -> "PresidentSignature"
    "Trybunał" in name -> "PresidentToTribunal"
    "przekazano Prezydentowi" in name -> "ToPresident"
    "Senat" in name -> "SenatePosition"
    else -> null
}

/** Wynik głosowania nad całością: głosowanie w III czytaniu (typ etapu nie odróżnia czytań, więc po nazwie). */
fun finalVoting(stages: List<Stage>): Voting? = stages.flatten()
    .lastOrNull { it.type == "SejmReading" && it.name.startsWith("III czytanie") && it.children.any { c -> c.voting != null } }
    ?.children?.last { it.voting != null }?.voting
