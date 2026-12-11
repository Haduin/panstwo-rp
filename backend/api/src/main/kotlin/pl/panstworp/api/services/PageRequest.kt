package pl.panstworp.api.services

/** Strona listy: [page] od 1, [pageSize] już przycięty do dozwolonego zakresu. */
data class PageRequest(val page: Int, val pageSize: Int) {
    init {
        require(page >= 1) { "Numer strony od 1: $page" }
        require(pageSize >= 1) { "Rozmiar strony od 1: $pageSize" }
    }

    val offset: Long get() = (page - 1L) * pageSize
}
