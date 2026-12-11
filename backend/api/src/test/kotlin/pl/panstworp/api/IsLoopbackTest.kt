package pl.panstworp.api

import pl.panstworp.api.routes.isLoopback
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IsLoopbackTest {
    @Test
    fun `only loopback addresses may trigger an import`() {
        listOf("127.0.0.1", "::1", "0:0:0:0:0:0:0:1", "localhost").forEach { assertTrue(isLoopback(it), it) }
        listOf("10.0.0.5", "192.168.1.20", "2001:db8::1", "example.com", "").forEach { assertFalse(isLoopback(it), it) }
    }
}
