package pl.panstworp.persistence.database

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction

/** Transakcja w korutynie na wątku IO: JDBC blokuje, więc nie zajmujemy wątków Ktora ani `Dispatchers.Default`. */
internal suspend fun <T> Database.dbQuery(block: suspend JdbcTransaction.() -> T): T =
    withContext(Dispatchers.IO) { suspendTransaction(this@dbQuery) { block() } }

suspend fun Database.isUp(): Boolean = try {
    dbQuery { exec("SELECT 1") }
    true
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    false
}
