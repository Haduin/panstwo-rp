package pl.panstworp.importsejm

import pl.panstworp.domain.Sponsor
import pl.panstworp.persistence.repositories.MpName

private val SIGNATURE = Regex("""\(\s*[-–]\s*\)\s*([^;().]+)""")
private val REPRESENTATIVES = Regex("""upoważniamy\s+(.+?)\.""")
private val TITLE = Regex("""^(?:pana|panią)\s+(?:posła|poseł|posłankę)\s+""")
private val NEXT_REPRESENTATIVE = Regex("""\s+(?:oraz|i)\s+(?=pan)""")

/**
 * Podpisani pod projektem poselskim z pisma przewodniego druku (`(-) Imię Nazwisko;`) i przedstawiciele wnioskodawców
 * („upoważniamy panią poseł Annę Marię Żukowską”, biernik). Dopasowanie do posłów kadencji: podpis po imieniu i nazwisku
 * (także bez drugiego imienia), przedstawiciel po formie w bierniku. Pusta lista, gdy druk nie ma podpisów (np. skan bez tekstu).
 */
fun parseSponsors(text: String, mps: List<MpName>): List<Sponsor> {
    val letter = text.substringBefore("Tłoczono")
    // nazwisko dwuczłonowe bywa przełamane po łączniku
    val flat = letter.replace(Regex("""-\s*\n\s*"""), "-").replace(Regex("""\s+"""), " ")
    val byName = mps.associateBy { it.firstLastName }
    val byShortName = mps.groupBy { it.firstLastName.split(' ').let { p -> "${p.first()} ${p.last()}" } }
    val byAccusative = mps.mapNotNull { mp -> mp.accusativeName?.let { it to mp } }.toMap()
    val representatives = REPRESENTATIVES.find(flat)?.groupValues?.get(1).orEmpty()
        .split(NEXT_REPRESENTATIVE).map { it.trim().replace(TITLE, "") }.filter { it.isNotEmpty() }
        .mapNotNull { byAccusative[it]?.id }.toSet()
    return SIGNATURE.findAll(flat).map { it.groupValues[1].trim() }.distinct().map { name ->
        val parts = name.split(' ')
        val mp = byName[name] ?: byShortName["${parts.first()} ${parts.last()}"]?.singleOrNull()
        Sponsor(name, mp?.id, mp != null && mp.id in representatives)
    }.toList()
}
