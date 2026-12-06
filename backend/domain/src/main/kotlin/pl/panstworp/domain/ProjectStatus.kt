package pl.panstworp.domain

/**
 * Miejsce, w którym projekt ustawy aktualnie jest; ustawa (po podpisie Prezydenta) nie ma statusu.
 * [AWAITING_PRESIDENT]: Sejm i Senat zakończyły prace, ustawa czeka na przekazanie Prezydentowi.
 */
enum class ProjectStatus { IN_SEJM, IN_SENATE, AWAITING_PRESIDENT, WITH_PRESIDENT, VETOED, REFERRED_TO_TRIBUNAL, REJECTED }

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
            // stanowisko z poprawkami trafia do komisji sejmowej (dziecko Referral), bez poprawek ustawa idzie prosto do Prezydenta
            "SenatePosition" -> return if (stage.children.isEmpty()) ProjectStatus.AWAITING_PRESIDENT else ProjectStatus.IN_SEJM
            // shortcut: po poprawkach Senatu status to „w Sejmie”, choć Senat jest już za projektem; osobny status, gdy UI pokaże kroki dokładniej
            "SenatePositionConsideration" -> return if (stage.decision == null) ProjectStatus.IN_SEJM else ProjectStatus.AWAITING_PRESIDENT
            "End" -> when {
                stage.name == "Uchwalono" -> {}
                stage.name.startsWith("nie uchwalona ponownie") -> return ProjectStatus.VETOED
                // shortcut: wycofany projekt też jest „odrzucony” (słownik nie ma osobnego statusu); rozdzielić, gdy UI będzie tego potrzebować
                else -> return ProjectStatus.REJECTED
            }
            // API nie ma etapu „przekazano do Senatu”: ustawa uchwalona w III czytaniu jest już w Senacie
            "SejmReading" -> when (stage.decision) {
                "uchwalono" -> return ProjectStatus.IN_SENATE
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
