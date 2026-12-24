package presly.gateway

/**
 * The small, pure decisions behind the gateway's reconnect behaviour. Kept apart from the socket code so they can be unit tested.
 *
 * Design follows the gateway resilience work in Kizzy Enhanced (himyjan), which in turn follows YuuzuTH/Kizzy.
 */
internal object GatewayRules {
    /** Close codes after which retrying can never work (bad token, bad version, ...). Stop and tell the user. */
    val FATAL_CLOSE_CODES = setOf(4004, 4010, 4011, 4012, 4013, 4014)

    /** Close codes after which the old session can no longer be resumed: invalid sequence, session timed out. */
    val FRESH_SESSION_CLOSE_CODES = setOf(4007, 4009)

    /** After this many failed attempts in a row, stop trying to resume and log in from scratch. */
    const val FAILURES_BEFORE_FRESH_IDENTIFY = 3

    /** Discord allows about 5 presence updates per 20 seconds. */
    const val MIN_PRESENCE_GAP_MS = 4_000L

    fun isFatal(code: Int?): Boolean = code != null && code in FATAL_CLOSE_CODES

    /** A heartbeat interval must be positive; zero would create a tight send loop. */
    fun isValidHeartbeatInterval(interval: Long?): Boolean = interval != null && interval > 0L

    /** A second heartbeat without an ACK means the connection should be restarted. */
    fun shouldReconnectForMissedHeartbeat(awaitingAck: Boolean): Boolean = awaitingAck

    fun needsFreshSession(code: Int?, failures: Int): Boolean =
        (code != null && code in FRESH_SESSION_CLOSE_CODES) || failures >= FAILURES_BEFORE_FRESH_IDENTIFY

    /** 1s, 2s, 4s, 8s ... capped at 60s. */
    fun backoffMs(failures: Int): Long =
        if (failures <= 0) 0L else minOf(60_000L, 1_000L shl minOf(failures - 1, 6))

    fun describeFatal(code: Int): String = when (code) {
        4004 -> "Discord rejected the token (4004). It is invalid or expired: sign in again."
        4010, 4011 -> "Discord refused the session ($code)."
        4012 -> "Discord does not support this gateway version (4012)."
        4013, 4014 -> "Discord refused the requested intents ($code)."
        else -> "Discord closed the connection for good ($code)."
    }
}
