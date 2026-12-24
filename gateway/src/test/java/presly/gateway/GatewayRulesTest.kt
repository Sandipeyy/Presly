package presly.gateway

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GatewayRulesTest {

    @Test
    fun `bad token and other permanent codes are fatal`() {
        listOf(4004, 4010, 4011, 4012, 4013, 4014).forEach { assertTrue(GatewayRules.isFatal(it)) }
    }

    @Test
    fun `ordinary disconnects are not fatal`() {
        listOf(null, 1000, 1001, 1006, 4000, 4007, 4009).forEach { assertFalse(GatewayRules.isFatal(it)) }
    }

    @Test
    fun `backoff doubles from one second and stops at one minute`() {
        assertEquals(0L, GatewayRules.backoffMs(0))
        assertEquals(1_000L, GatewayRules.backoffMs(1))
        assertEquals(2_000L, GatewayRules.backoffMs(2))
        assertEquals(4_000L, GatewayRules.backoffMs(3))
        assertEquals(32_000L, GatewayRules.backoffMs(6))
        assertEquals(60_000L, GatewayRules.backoffMs(7))
        assertEquals(60_000L, GatewayRules.backoffMs(50))
    }

    @Test
    fun `session is kept for the first two failures and dropped on the third`() {
        assertFalse(GatewayRules.needsFreshSession(1006, 1))
        assertFalse(GatewayRules.needsFreshSession(1006, 2))
        assertTrue(GatewayRules.needsFreshSession(1006, 3))
    }

    @Test
    fun `invalid sequence and session timeout always start fresh`() {
        assertTrue(GatewayRules.needsFreshSession(4007, 1))
        assertTrue(GatewayRules.needsFreshSession(4009, 1))
    }

    @Test
    fun `heartbeat interval must be positive`() {
        assertFalse(GatewayRules.isValidHeartbeatInterval(null))
        assertFalse(GatewayRules.isValidHeartbeatInterval(0L))
        assertFalse(GatewayRules.isValidHeartbeatInterval(-1L))
        assertTrue(GatewayRules.isValidHeartbeatInterval(1L))
        assertTrue(GatewayRules.isValidHeartbeatInterval(45_000L))
    }

    @Test
    fun `missed heartbeat acknowledgement triggers reconnect`() {
        assertFalse(GatewayRules.shouldReconnectForMissedHeartbeat(false))
        assertTrue(GatewayRules.shouldReconnectForMissedHeartbeat(true))
    }

    @Test
    fun `fatal codes have a readable explanation`() {
        assertTrue(GatewayRules.describeFatal(4004).contains("sign in again"))
    }
}
