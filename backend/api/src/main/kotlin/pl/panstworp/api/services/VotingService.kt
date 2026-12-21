package pl.panstworp.api.services

import pl.panstworp.api.models.VotingDetail
import pl.panstworp.api.models.VotingPage
import pl.panstworp.api.models.toDto
import pl.panstworp.persistence.repositories.ParliamentRepository

/** Głosowania Sejmu dla API. */
class VotingService(private val parliament: ParliamentRepository) {
    suspend fun list(term: Int, sitting: Int?, legislative: Boolean?, query: String?, page: PageRequest): VotingPage {
        val result = parliament.votings(term, sitting, legislative, query, page.offset, page.pageSize)
        return VotingPage(result.items.map { it.toDto() }, result.total, page.page, page.pageSize, parliament.sittings(term))
    }

    suspend fun get(term: Int, sitting: Int, number: Int): VotingDetail? = parliament.voting(term, sitting, number)?.toDto()
}
