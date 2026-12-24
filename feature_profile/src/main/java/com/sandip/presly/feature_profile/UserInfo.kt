package com.sandip.presly.feature_profile

import com.sandip.presly.preference.Prefs
import com.sandip.presly.preference.Prefs.USER_BIO
import com.sandip.presly.preference.Prefs.USER_ID
import com.sandip.presly.preference.Prefs.USER_NITRO
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import presly.gateway.DiscordWebSocketImpl
import presly.gateway.entities.Payload

/**
 * Waits for Discord to confirm the session with READY before treating a login as successful.
 * Tokens and gateway payloads are never written to the log.
 */
suspend fun getUserInfo(token: String) {
    require(token.isNotBlank()) { "Discord did not return a session token. Please sign in again." }

    val ready = CompletableDeferred<Unit>()
    val gateway = object : DiscordWebSocketImpl(token) {
        override val reportsStatus: Boolean get() = false

        override fun Payload.handleDispatch(jsonString: String) {
            if (t.toString() != "READY" || ready.isCompleted) return
            val user = decodeReady(jsonString)?.user
            if (user == null) {
                ready.completeExceptionally(
                    IllegalStateException("Discord signed in, but Presly could not read the account details.")
                )
                return
            }
            Prefs[USER_ID] = user.id
            Prefs[USER_BIO] = user.bio
            Prefs[USER_NITRO] = user.premiumType in 1..3
            ready.complete(Unit)
        }

        override fun onConnectionRejected(code: Int?) {
            val message = when (code) {
                4004 -> "Discord rejected this session (4004). Please sign in again and make sure you use the correct Discord account."
                4010, 4011, 4012, 4013, 4014 ->
                    "Discord refused the connection (code $code). Please update Presly and try again."
                else -> "Discord rejected the login session. Please sign in again."
            }
            ready.completeExceptionally(IllegalStateException(message))
        }
    }

    try {
        gateway.connect()
        withTimeout(30_000L) { ready.await() }
    } catch (error: kotlinx.coroutines.TimeoutCancellationException) {
        throw IllegalStateException(
            "Discord did not confirm the login in time. Check your connection and try signing in again.",
            error
        )
    } finally {
        gateway.close()
    }
}
