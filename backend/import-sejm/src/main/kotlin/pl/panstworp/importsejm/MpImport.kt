package pl.panstworp.importsejm

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.slf4j.LoggerFactory
import pl.panstworp.domain.Club
import pl.panstworp.domain.ClubMember
import pl.panstworp.domain.Committee
import pl.panstworp.domain.CommitteeMember
import pl.panstworp.domain.Mp
import pl.panstworp.domain.Vote
import pl.panstworp.domain.Voting
import pl.panstworp.domain.VotingRecord
import pl.panstworp.importcore.RawFetcher
import pl.panstworp.importcore.SourceException
import pl.panstworp.importcore.addError
import pl.panstworp.importcore.progress
import pl.panstworp.importcore.str
import pl.panstworp.persistence.ImportRuns
import pl.panstworp.persistence.Parliament
import pl.panstworp.persistence.RawResponses
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Import posłów, klubów, komisji i wszystkich głosowań kadencji z API Sejmu w dwóch krokach (ADR-0001):
 * [fetch] zapisuje surowe odpowiedzi, [derive] wyprowadza z nich dane i da się uruchomić ponownie bez pobierania.
 */
class MpImport(
    private val fetcher: RawFetcher,
    private val raw: RawResponses,
    private val parliament: Parliament,
    private val runs: ImportRuns,
    private val baseUrl: String = "https://api.sejm.gov.pl",
) {
    /**
     * Posłów, kluby i komisje pobiera w całości (po jednym zapytaniu). Głosowania przyrostowo: listę głosowań posiedzenia
     * tylko, gdy ich liczba na liście dni różni się od zapisanej, a szczegóły z głosami tylko tych, których jeszcze nie mamy.
     * shortcut: zapisane głosowanie nie jest pobierane ponownie; gdyby Sejm poprawiał wyniki wstecz, porównywać listę posiedzenia z kopią.
     */
    suspend fun fetch(runId: Long, term: Int) {
        val api = "$baseUrl/sejm/term$term"
        for ((resource, path) in listOf(mpsResource(term) to "MP", clubsResource(term) to "clubs", committeesResource(term) to "committees")) {
            try {
                fetcher.fetch(runId, SEJM, resource, "$api/$path").requireJson()
            } catch (e: Exception) {
                runs.addError(log, runId, resource, e)
            }
        }
        val days = fetcher.fetch(runId, SEJM, "votings/term$term", "$api/votings").requireJson("lista dni z głosowaniami").jsonArray
        val expected = days.map { it.jsonObject }.groupBy({ it.int("proceeding") }, { it.int("votingsNum") }).mapValues { it.value.sum() }
        val storedSittings = raw.latestJson(SEJM, sittingResource(term, "")).associate { it.resource.substringAfterLast('/').toInt() to it.body }
        val sittings = expected.keys.sorted().mapNotNull { sitting ->
            try {
                val stored = storedSittings[sitting]?.let { Json.parseToJsonElement(it).jsonArray }
                if (stored != null && stored.size == expected[sitting]) sitting to stored
                else sitting to fetcher.fetch(runId, SEJM, sittingResource(term, sitting.toString()), "$api/votings/$sitting").requireJson("lista głosowań").jsonArray
            } catch (e: Exception) {
                runs.addError(log, runId, "posiedzenie $sitting", e)
                null
            }
        }
        val have = raw.latestJsonIds(SEJM, votingResource(term, "")).keys
        val missing = sittings.flatMap { (sitting, list) -> list.map { sitting to it.jsonObject.int("votingNumber") } }
            .filter { (sitting, number) -> votingResource(term, "$sitting/$number") !in have }
        log.info("Głosowania kadencji {}: posiedzeń {}, do pobrania {}", term, sittings.size, missing.size)
        for ((i, key) in missing.withIndex()) {
            log.progress("Głosowania", i + 1, missing.size, every = 200)
            val (sitting, number) = key
            try {
                fetcher.fetch(runId, SEJM, votingResource(term, "$sitting/$number"), "$api/votings/$sitting/$number").requireJson()
            } catch (e: Exception) {
                runs.addError(log, runId, "głosowanie $sitting/$number", e)
            }
        }
    }

    /**
     * Wyprowadza posłów, kluby, komisje i głosowania z najnowszych kopii; zwraca liczbę posłów i wyprowadzonych głosowań.
     * Głosowania: tylko te z kopią nowszą niż zapisana, chyba że [full] (przeliczenie po poprawce parsera).
     */
    fun derive(runId: Long?, term: Int, full: Boolean = false): Int {
        var count = 0
        latest(mpsResource(term))?.let { (id, body) ->
            val mps = body.jsonArray.map { it.jsonObject.toMp(term) }
            parliament.saveMps(term, mps, id)
            count += mps.size
        }
        latest(clubsResource(term))?.let { (_, body) -> parliament.saveClubs(term, body.jsonArray.map { it.jsonObject.toClub(term) }) }
        latest(committeesResource(term))?.let { (_, body) -> parliament.saveCommittees(term, body.jsonArray.map { it.jsonObject.toCommittee(term) }) }
        val stored = if (full) emptySet() else parliament.votingRawIds(term)
        val sittings = raw.latestJsonIds(SEJM, votingResource(term, ""))
            .filterValues { it !in stored }.keys
            .map { it.removePrefix(votingResource(term, "")).substringBefore('/') }.toSortedSet()
        for ((i, sitting) in sittings.withIndex()) {
            log.progress("Wyprowadzanie głosowań (posiedzenia)", i + 1, sittings.size, every = 10)
            for (voting in raw.latestJson(SEJM, votingResource(term, "$sitting/"))) {
                if (voting.id in stored) continue
                try {
                    parliament.saveVoting(Json.parseToJsonElement(voting.body).jsonObject.toVoting(term), voting.id)
                    count++
                } catch (e: Exception) {
                    runs.addError(log, runId, "głosowanie ${voting.resource.removePrefix(votingResource(term, ""))}", e, prefix = "wyprowadzenie: ")
                }
            }
        }
        return count
    }

    private fun latest(resource: String): Pair<Long, JsonElement>? =
        raw.latestJson(SEJM, resource).singleOrNull { it.resource == resource }?.let { it.id to Json.parseToJsonElement(it.body) }

    private fun JsonObject.toMp(term: Int) = Mp(
        term = term,
        id = int("id"),
        firstName = str("firstName") ?: error("poseł bez imienia"),
        secondName = str("secondName"),
        lastName = str("lastName") ?: error("poseł bez nazwiska"),
        firstLastName = str("firstLastName") ?: "${str("firstName")} ${str("lastName")}",
        accusativeName = str("accusativeName"),
        birthDate = date("birthDate"),
        active = (this["active"] as? JsonPrimitive)?.booleanOrNull ?: true,
        club = str("club"),
        districtNum = intOrNull("districtNum"),
        districtName = str("districtName"),
        voivodeship = str("voivodeship"),
        oathDate = date("oathDate"),
        mandateExpiry = date("mandateExpiryDate"),
        endReason = str("waiverDesc") ?: str("inactiveCause"),
    )

    private fun JsonObject.toClub(term: Int) = Club(
        term, str("id") ?: error("klub bez id"), str("name") ?: "",
        members(this).map { ClubMember(it.int("id"), it.str("function"), it.date("joinDate")) },
    )

    private fun JsonObject.toCommittee(term: Int) = Committee(
        term = term,
        code = str("code") ?: error("komisja bez kodu"),
        name = str("name") ?: "",
        nameGenitive = str("nameGenitive"),
        type = str("type") ?: "",
        scope = str("scope"),
        appointmentDate = date("appointmentDate"),
        compositionDate = date("compositionDate"),
        members = members(this).map { CommitteeMember(it.int("id"), it.str("club"), it.str("function"), it.date("joinDate")) },
    )

    private fun JsonObject.toVoting(term: Int) = VotingRecord(
        term = term,
        sitting = int("sitting"),
        number = int("votingNumber"),
        sittingDay = int("sittingDay"),
        votedAt = LocalDateTime.parse(str("date") ?: error("głosowanie bez daty")).atZone(WARSAW).toInstant(),
        kind = str("kind") ?: "ELECTRONIC",
        title = str("title") ?: "",
        topic = str("topic"),
        description = str("description"),
        majorityType = str("majorityType"),
        majorityVotes = intOrNull("majorityVotes"),
        result = Voting(int("yes"), int("no"), int("abstain")),
        notParticipating = intOrNull("notParticipating") ?: 0,
        totalVoted = intOrNull("totalVoted") ?: 0,
        options = this["votingOptions"]?.toString(),
        votes = (this["votes"] as? JsonArray).orEmpty().map { el ->
            val v = el.jsonObject
            Vote(v.int("MP"), v.str("club"), v.str("vote") ?: error("głos bez wartości"), v["listVotes"]?.toString())
        },
    )

    private fun members(o: JsonObject) = (o["members"] as? JsonArray).orEmpty().map { it.jsonObject }
    private fun JsonObject.intOrNull(key: String) = (this[key] as? JsonPrimitive)?.intOrNull
    private fun JsonObject.int(key: String) = intOrNull(key) ?: throw SourceException("brak pola $key")
    private fun JsonObject.date(key: String) = str(key)?.let { LocalDate.parse(it.take(10)) }

    companion object {
        private val log = LoggerFactory.getLogger(MpImport::class.java)
        private val WARSAW = ZoneId.of("Europe/Warsaw")
        fun mpsResource(term: Int) = "mp/term$term"
        fun clubsResource(term: Int) = "clubs/term$term"
        fun committeesResource(term: Int) = "committees/term$term"

        /** Lista głosowań posiedzenia; z pustym [sitting] to prefiks dla całej kadencji. */
        fun sittingResource(term: Int, sitting: String) = "voting-sitting/term$term/$sitting"

        /** Głosowanie z głosami imiennymi (`{posiedzenie}/{numer}`); z pustym [key] to prefiks dla całej kadencji. */
        fun votingResource(term: Int, key: String) = "voting/term$term/$key"
    }
}
