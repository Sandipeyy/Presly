package presly.gateway.test

import com.sandip.presly.domain.interfaces.Logger
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import presly.gateway.DiscordWebSocketImpl
import kotlin.time.Duration.Companion.seconds

class DiscordGatewayTest {

    @Test
    fun `connects to the Discord gateway when a test token is configured`() = runBlocking {
        val token = System.getenv("DISCORD_TOKEN")
        assumeTrue("Set DISCORD_TOKEN to run this live integration test.", !token.isNullOrBlank())

        val logger = object : Logger {
            override fun clear() = Unit
            override fun i(tag: String, event: String) { println("[$tag] : $event") }
            override fun e(tag: String, event: String) { println("[$tag] : $event") }
            override fun d(tag: String, event: String) { println("[$tag] : $event") }
            override fun w(tag: String, event: String) { println("[$tag] : $event") }
        }

        val gateway = DiscordWebSocketImpl(token!!, logger)
        try {
            gateway.connect()
            val connected = withTimeoutOrNull(15.seconds) {
                while (!gateway.isWebSocketConnected()) delay(100)
                true
            } ?: false
            assertTrue("Gateway did not become ready within 15 seconds.", connected)
        } finally {
            gateway.close()
        }
    }
}
