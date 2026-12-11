package pl.panstworp.api

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import org.testcontainers.postgresql.PostgreSQLContainer
import pl.panstworp.persistence.database.DatabaseConfig
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class HealthApiTest {
    private val postgres = PostgreSQLContainer("postgres:19").apply { start() }
    private val dbConfig get() = DatabaseConfig(postgres.jdbcUrl, postgres.username, postgres.password)

    @AfterTest
    fun stop() = postgres.stop()

    @Test
    fun `health reports app and database up, matching the contract`() = testApplication {
        application { module(dbConfig) }

        val response = client.get("/api/health")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("""{"status":"ok","database":"up"}""", response.bodyAsText())
        Contract.assertResponseMatches(client, "GET", "/api/health", response)
    }

    @Test
    fun `health reports database down with 503, matching the contract`() = testApplication {
        application { module(dbConfig) }
        startApplication()
        postgres.stop()

        val response = client.get("/api/health")

        assertEquals(HttpStatusCode.ServiceUnavailable, response.status)
        assertEquals("""{"status":"degraded","database":"down"}""", response.bodyAsText())
        Contract.assertResponseMatches(client, "GET", "/api/health", response)
    }

    @Test
    fun `published openapi file matches the documented routes`() = testApplication {
        application { module(dbConfig) }

        Contract.assertSpecFileUpToDate(Contract.liveSpec(client))
    }
}
