package pl.panstworp.api.services

import pl.panstworp.api.models.ProcessDetail
import pl.panstworp.api.models.ProcessKindDto
import pl.panstworp.api.models.ProcessPage
import pl.panstworp.api.models.ProjectStatusDto
import pl.panstworp.api.models.toDto
import pl.panstworp.domain.ProjectStatus
import pl.panstworp.persistence.repositories.ProcessRepository
import java.time.Clock
import java.time.LocalDate

/** Procesy legislacyjne dla API; [clock] wyznacza „dziś” dla etykiety ustawy (w mocy / czeka na wejście w życie). */
class ProcessService(private val processes: ProcessRepository, private val clock: Clock) {
    suspend fun search(query: String?, kind: ProcessKindDto?, status: ProjectStatusDto?, page: PageRequest): ProcessPage {
        val law = kind?.let { it == ProcessKindDto.LAW }
        val result = processes.search(query, law, status?.let { ProjectStatus.valueOf(it.name) }, page.offset, page.pageSize)
        val today = LocalDate.now(clock)
        return ProcessPage(result.items.map { it.toDto(today) }, result.total, page.page, page.pageSize)
    }

    suspend fun get(term: Int, number: String): ProcessDetail? = processes.get(term, number)?.toDto(LocalDate.now(clock))
}
