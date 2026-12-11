package pl.panstworp.importeli

import pl.panstworp.domain.CabinetChange
import pl.panstworp.domain.CabinetDecision
import pl.panstworp.domain.PersonName
import java.time.LocalDate

/** Tytuł postanowienia Prezydenta, które zmienia skład rządu (powołanie, odwołanie, dymisja, desygnowanie); wyszukiwarka ELI nie zawęża tak trafnie. */
internal val CABINET_TITLE = Regex("""Rady Ministrów|Radzie Ministrów|Ministra|Wiceprezesa|Prezesa Rady""")

private val MONTHS = listOf("stycznia", "lutego", "marca", "kwietnia", "maja", "czerwca", "lipca", "sierpnia", "września", "października", "listopada", "grudnia")
private val DATE = """(\d{1,2}) (\p{L}+) (\d{4}) r\."""
private val ACT_DATE = Regex("z dnia $DATE")
private val EFFECTIVE_DATE = Regex("z dniem $DATE")
private val PERSON = Regex("""(?=\bPan(?:a|ią) )""")
private val OFFICES = Regex("""(?:na urz(?:ąd|ędy)|z urzęd(?:u|ów)) (.+)""")
private val OFFICE_SPLIT = Regex("""(?:,| i| oraz) (?=Wiceprezesa|Prezesa|Ministra|Przewodnicząc)""")
private val NAME_WORD = Regex("""\p{Lu}[\p{L}-]*|vel""")
private val GENITIVE_OFFICE = mapOf(
    "Ministra" to "Minister", "Wiceprezesa" to "Wiceprezes", "Prezesa" to "Prezes",
    "Przewodniczącego" to "Przewodniczący", "Przewodniczącej" to "Przewodnicząca",
)

/** Formy, których reguły końcówek nie odmienią (e ruchome, nieregularne); dopisywać przy nowych nazwiskach. */
private val IRREGULAR = mapOf(
    "Jacka" to "Jacek", "Pawła" to "Paweł", "Marka" to "Marek",
    "Wieczorka" to "Wieczorek", "Grabca" to "Grabiec", "Kulaska" to "Kulasek", "Berka" to "Berek", "Żurka" to "Żurek",
)

/**
 * Postanowienie Prezydenta o składzie Rady Ministrów z tekstu `pdftotext -layout`. Zmiana działa „z dniem …”, a bez tej frazy od daty postanowienia.
 * Nieznany układ treści kończy się wyjątkiem: lepszy błąd w przebiegu niż po cichu niepełny skład rządu.
 */
fun parseCabinetDecision(eli: String, text: String): CabinetDecision {
    val t = normalize(text)
    val actDate = ACT_DATE.find(t)?.let(::date) ?: error("brak daty postanowienia")
    val body = t.substringAfter("Na podstawie", "").substringBefore("Prezydent Rzeczypospolitej Polskiej:")
    val effectiveOn = EFFECTIVE_DATE.find(body)?.let(::date) ?: actDate
    if ("przyjmuję dymisję" in body || "desygnuję" in body) return CabinetDecision(eli, effectiveOn, emptyList())
    val appoint = when {
        "odwołuję" in body -> false
        "powołuję" in body -> true
        else -> error("nieznana treść postanowienia: ${body.take(120)}")
    }
    val (header, entries) = body.substringAfter(if (appoint) "powołuję" else "odwołuję").split(PERSON).let { it.first() to it.drop(1) }
    if (entries.isEmpty()) error("brak osób w postanowieniu")
    val changes = entries.map { entry ->
        val person = personName(entry)
        val offices = OFFICES.find(entry)?.groupValues?.get(1)?.trimEnd(' ', ',', '.', ';')
            ?: error("brak urzędu przy osobie ${person.accusative}")
        CabinetChange(appoint, person, offices.split(OFFICE_SPLIT).map(::nominativeOffice), "ze składu Rady Ministrów" in header + entry)
    }
    return CabinetDecision(eli, effectiveOn, changes)
}

/** Usuwa nagłówki stron, scala wyrazy przeniesione do nowej linii i ujednolica „Ministra-Członka” do „Ministra – Członka”. */
private fun normalize(text: String): String = text
    .replace(Regex("""(?m)^.*Monitor Polski\s*–\s*\d+\s*–.*$"""), "")
    .replace(Regex("""-\n\s*(?=\p{Ll})"""), "")
    .replace(Regex("""-\n\s*"""), "-")
    .replace(Regex("""\s+"""), " ")
    .replace(Regex("""(Minist\p{L}+) ?[-–] ?(Człon\p{L}+)"""), "$1 – $2")

private fun date(m: MatchResult): LocalDate {
    val (day, month, year) = m.destructured
    val index = MONTHS.indexOf(month).takeIf { it >= 0 } ?: error("nieznany miesiąc: $month")
    return LocalDate.of(year.toInt(), index + 1, day.toInt())
}

/** Osoba z początku wpisu „Pana Jana Kowalskiego – …” albo „Panią Annę Nowak w skład …”: wyrazy z wielkiej litery do pierwszego urzędu lub małej litery. */
internal fun personName(entry: String): PersonName {
    val female = entry.startsWith("Panią")
    val words = entry.substringAfter(' ').split(' ')
        .takeWhile { NAME_WORD.matches(it) && it !in GENITIVE_OFFICE }
        .map { w -> if (w.length > 1 && w == w.uppercase()) w.split('-').joinToString("-") { it.lowercase().replaceFirstChar(Char::uppercase) } else w }
    if (words.size < 2) error("nie rozpoznano osoby: ${entry.take(60)}")
    val nominative = words.map { nominative(it, female) }
    // „Szynkowskiego vel Sęka”: nazwisko zaczyna się wyraz przed „vel”
    val lastStart = nominative.indexOf("vel").takeIf { it > 1 }?.minus(1) ?: (nominative.size - 1)
    return PersonName(
        firstName = nominative.first(),
        secondName = nominative.subList(1, lastStart).joinToString(" ").ifEmpty { null },
        lastName = nominative.subList(lastStart, nominative.size).joinToString(" "),
        accusative = words.joinToString(" "),
    )
}

/** Mianownik imienia lub nazwiska z biernika według końcówek; części nazwiska dwuczłonowego osobno. */
internal fun nominative(word: String, female: Boolean): String = when {
    word == "vel" -> word
    '-' in word -> word.split('-').joinToString("-") { nominative(it, female) }
    else -> IRREGULAR[word] ?: when {
        female -> word.replace(Regex("[ąę]$"), "a")
        word.endsWith("iego") -> word.dropLast(3)
        word.endsWith("ego") -> word.dropLast(3) + "y"
        word.endsWith("ę") -> word.dropLast(1) + "a"
        word.endsWith("a") -> word.dropLast(1)
        else -> word
    }
}

/**
 * „Ministra Finansów” → „Minister Finansów”: mianownik pierwszego wyrazu urzędu. Dopisek przy ministrze – członku Rady Ministrów
 * („, Koordynatora Służb Specjalnych”) to zadanie od Prezesa Rady Ministrów, nie urząd, a odwołanie go nie powtarza, więc go pomijamy.
 */
internal fun nominativeOffice(genitive: String): String {
    if (genitive.startsWith("Ministra – Członka Rady Ministrów")) return "Minister – Członek Rady Ministrów"
    val first = genitive.substringBefore(' ')
    val nominative = GENITIVE_OFFICE[first] ?: error("nieznany urząd: $genitive")
    return nominative + genitive.removePrefix(first)
}
