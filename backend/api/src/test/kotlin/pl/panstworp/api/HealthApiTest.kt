package pl.panstworp.api

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import pl.panstworp.persistence.DbConfig
import org.testcontainers.postgresql.PostgreSQLContainer
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class HealthApiTest {
    private val postgres = PostgreSQLContainer("postgres:19").apply { start() }

    @AfterTest
    fun stop() = postgres.stop()

    @Test
    fun `health reports app and database up, matching the contract`() = testApplication {
        application { module(DbConfig(postgres.jdbcUrl, postgres.username, postgres.password)) }

        val response = client.get("/api/health")
        val body = response.bodyAsText()

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("""{"status":"ok","database":"up"}""", body)
        Contract.assertResponseMatches("GET", "/api/health", response.status.value, body)
    }

    @Test
    fun `health reports database down with 503, matching the contract`() = testApplication {
        application { module(DbConfig(postgres.jdbcUrl, postgres.username, postgres.password)) }
        startApplication()
        postgres.stop()

        val response = client.get("/api/health")
        val body = response.bodyAsText()

        assertEquals(HttpStatusCode.ServiceUnavailable, response.status)
        assertEquals("""{"status":"degraded","database":"down"}""", body)
        Contract.assertResponseMatches("GET", "/api/health", response.status.value, body)
    }
}
