package pl.panstworp.importsejm

import pl.panstworp.domain.AuthorizedOffice

private val AUTHORIZED = Regex("""upoważni\p{L}*(?: (?:został\p{L}*|zostali|zostaje|zostanie))? (.{0,300})""")
private val PHRASE_END = Regex("""[.;]| \(| do (?!spraw)| w (?:toku|Sejmie|pracach|trakcie)| Z poważaniem""")
private val OFFICE_SPLIT = Regex("""(?:,| i| oraz) (?=Minister|Prezes|Wiceprezes)""")
private const val CABINET_MEMBER = "Minister – Członek Rady Ministrów"

/**
 * Urzędy z pisma przewodniego projektu rządowego: „Do prezentowania stanowiska Rządu … został upoważniony Minister Finansów
 * oraz Minister Spraw Zagranicznych”. Przy ministrze – członku Rady Ministrów urzędem jest tylko ta nazwa, a dopisek (nazwisko, zadanie) zostaje we wzmiance.
 */
fun parseAuthorizedOffices(text: String): List<AuthorizedOffice> {
    val t = text.replace(Regex("""-\n\s*(?=\p{Ll})"""), "").replace(Regex("""\s+"""), " ")
        .replace(Regex("""(Minist\p{L}+) ?[-–] ?(Człon\p{L}+)"""), "$1 – $2")
    val phrase = AUTHORIZED.find(t)?.groupValues?.get(1)?.split(PHRASE_END)?.first()?.trim() ?: return emptyList()
    return phrase.split(OFFICE_SPLIT).map { it.trim() }.filter { it.isNotEmpty() }.map { part ->
        AuthorizedOffice(if (part.startsWith(CABINET_MEMBER)) CABINET_MEMBER else part, part)
    }
}
