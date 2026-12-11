package pl.panstworp.persistence.repositories

/** Strona wyników: [items] z [total] pasujących do zapytania. */
data class Page<T>(val items: List<T>, val total: Long)
