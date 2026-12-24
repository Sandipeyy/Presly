package presly.gateway

import com.sandip.presly.domain.interfaces.Logger
import com.sandip.presly.domain.interfaces.NoOpLogger
import com.sandip.presly.domain.status.GatewayState
import com.sandip.presly.domain.status.RpcStatus
import io.ktor.client.*
import io.ktor.client.plugins.websocket.*
import io.ktor.websocket.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import presly.gateway.entities.Heartbeat
import presly.gateway.entities.Identify.Companion.toIdentifyPayload
import presly.gateway.entities.OutgoingPayload
import presly.gateway.entities.Payload
import presly.gateway.entities.PayloadData
import presly.gateway.entities.Ready
import presly.gateway.entities.Resume
import presly.gateway.entities.SessionReplaceEntry
import presly.gateway.entities.op.OpCode
import presly.gateway.entities.op.OpCode.*
import presly.gateway.entities.presence.Presence
import kotlin.coroutines.CoroutineContext
import kotlin.random.Random

/**
 * Discord gateway client with self-healing:
 *
 *  - reconnects with exponential backoff after ANY disconnect, and resumes the session when it can
 *  - falls back to a fresh login after 3 failed attempts in a row
 *  - stops (and says why in the log) on codes where retrying is pointless, such as a rejected token
 *  - notices a dead connection (no heartbeat ACK) and reconnects
 *  - keeps the last presence and sends it again after every (re)login, and if Discord clears it
 *  - never waits forever: [sendActivity] saves the presence and returns
 *
 * Design follows Kizzy Enhanced (himyjan) and YuuzuTH/Kizzy; see [GatewayRules].
 */
open class DiscordWebSocketImpl(
    private val token: String,
    private val logger: Logger = NoOpLogger
) : DiscordWebSocket {
    private val gatewayUrl = "wss://gateway.discord.gg/?v=10&encoding=json"

    @Volatile private var job: CompletableJob = SupervisorJob()
    override val coroutineContext: CoroutineContext
        get() = job + Dispatchers.Default

    @Volatile private var websocket: DefaultClientWebSocketSession? = null
    @Volatile private var sequence = 0
    @Volatile private var sessionId: String? = null
    @Volatile private var resumeGatewayUrl: String? = null
    @Volatile private var connected = false          // true between READY/RESUMED and the next disconnect
    @Volatile private var closedForGood = false
    @Volatile private var awaitingAck = false
    @Volatile private var failures = 0               // failed attempts in a row since the last READY/RESUMED
    @Volatile private var lastPresence: Presence? = null   // what the app wants shown
    @Volatile private var lastSent: Presence? = null       // what this session is already showing
    @Volatile private var lastSentAt = 0L
    @Volatile private var lastDropResendAt = 0L
    private var heartbeatJob: Job? = null
    private var connectionJob: Job? = null
    private val sendMutex = Mutex()
    private val connectionLock = Any()

    /** The profile screen's one-off socket turns this off so it does not overwrite the status of the real presence connection. */
    protected open val reportsStatus: Boolean get() = true
    /** Called when Discord closes the socket with a non-recoverable authentication/session error. */
    protected open fun onConnectionRejected(code: Int?) {}
    private fun status(state: GatewayState, note: String = "") { if (reportsStatus) RpcStatus.setGateway(state, note) }

    private val client: HttpClient = HttpClient {
        install(WebSockets)
    }
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // ---------------------------------------------------------------- connection

    override suspend fun connect() {
        synchronized(connectionLock) {
            if (job.isCancelled) job = SupervisorJob()   // an instance can be used again after close()
            closedForGood = false
            if (connectionJob?.isActive == true) return  // already running
            connectionJob = launch { runConnectionLoop() }
        }
    }

    private suspend fun runConnectionLoop() {
        while (currentCoroutineContext().isActive && !closedForGood) {
            val url = resumeGatewayUrl ?: gatewayUrl
            var closeCode: Int? = null
            try {
                logger.i("Gateway", "Connecting (attempt ${failures + 1})")
                status(if (failures == 0) GatewayState.CONNECTING else GatewayState.RECONNECTING, "Attempt ${failures + 1}")
                val session = client.webSocketSession(url)
                websocket = session
                awaitingAck = false
                for (frame in session.incoming) {
                    if (frame is Frame.Text) onMessage(frame.readText())
                }
                closeCode = withTimeoutOrNull(1_000) {
                    runCatching { session.closeReason.await()?.code?.toInt() }.getOrNull()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.e("Gateway", "Connection error: ${e.message ?: e::class.simpleName}")
            }

            heartbeatJob?.cancel()
            connected = false
            websocket = null
            lastSent = null // A resumed session must re-apply the app's desired presence.
            if (closedForGood) break

            logger.w("Gateway", "Disconnected (code: $closeCode)")
            if (GatewayRules.isFatal(closeCode)) {
                logger.e("Gateway", GatewayRules.describeFatal(closeCode!!))
                status(GatewayState.REJECTED, GatewayRules.describeFatal(closeCode))
                onConnectionRejected(closeCode)
                closedForGood = true
                break
            }
            failures++
            if (GatewayRules.needsFreshSession(closeCode, failures)) clearSession()
            val wait = GatewayRules.backoffMs(failures)
            logger.i("Gateway", "Reconnecting in ${wait / 1000}s (failed attempts: $failures)")
            status(GatewayState.RECONNECTING, "Retrying in ${wait / 1000}s (code: $closeCode)")
            delay(wait)
        }
        logger.i("Gateway", "Connection loop finished")
    }

    private fun clearSession() {
        sessionId = null
        resumeGatewayUrl = null
        sequence = 0
    }

    // ---------------------------------------------------------------- incoming messages

    private suspend fun onMessage(jsonString: String) {
        val payload = runCatching { json.decodeFromString<Payload>(jsonString) }.getOrElse {
            logger.w("Gateway", "Ignored a message that could not be read: ${it.message}")
            return
        }
        logger.d("Gateway", "Received op:${payload.op}, seq:${payload.s}, event :${payload.t}")
        payload.s?.let { sequence = it }
        when (payload.op) {
            DISPATCH -> {
                handleInternalDispatch(payload, jsonString)
                payload.handleDispatch(jsonString)
            }
            HEARTBEAT -> sendHeartBeat()
            HEARTBEAT_ACK -> awaitingAck = false
            RECONNECT -> {
                logger.i("Gateway", "Discord asked us to reconnect")
                websocket?.close(CloseReason(4000, "Attempting to reconnect"))
            }
            INVALID_SESSION -> handleInvalidSession(jsonString)
            HELLO -> handleHello(jsonString)
            else -> {}
        }
    }

    /** Hook for subclasses (for example the profile screen reads the user from READY). Called after the built-in handling. */
    open fun Payload.handleDispatch(jsonString: String) {}

    private fun handleInternalDispatch(payload: Payload, jsonString: String) {
        when (payload.t.toString()) {
            "READY" -> {
                val ready = decodeReady(jsonString)
                sessionId = ready?.sessionId
                resumeGatewayUrl = ready?.resumeGatewayUrl?.let { "$it/?v=10&encoding=json" }
                logger.i("Gateway", "Logged in, session_id updated to $sessionId")
                connected = true
                failures = 0
                status(GatewayState.CONNECTED)
                lastSent = null              // a brand-new session shows nothing yet
                launch { flushPresence() }
            }
            "RESUMED" -> {
                logger.i("Gateway", "Session resumed")
                connected = true
                failures = 0
                status(GatewayState.CONNECTED)
                launch { flushPresence() }
            }
            "SESSIONS_REPLACE" -> handleSessionsReplace(jsonString)
        }
    }

    /** Discord tells us what every session of the account shows. If our activity is missing, put it back. */
    private fun handleSessionsReplace(jsonString: String) {
        val mine = lastSent?.activities?.firstOrNull() ?: return   // nothing of ours should be showing
        val sessions = runCatching {
            json.decodeFromString<PayloadData<List<SessionReplaceEntry>>>(jsonString).d
        }.getOrNull() ?: return
        val present = sessions.any { s ->
            s.activities.any { a ->
                a.type != CUSTOM_STATUS_TYPE &&
                    ((mine.applicationId != null && a.applicationId == mine.applicationId) ||
                        (mine.name != null && a.name == mine.name))
            }
        }
        val now = System.currentTimeMillis()
        if (!present && now - lastDropResendAt > 15_000) {
            logger.w("Gateway", "Discord cleared our activity, sending it again")
            lastDropResendAt = now
            lastSent = null
            launch { delay(1_000); flushPresence() }
        }
    }

    private suspend fun handleInvalidSession(jsonString: String) {
        val resumable = runCatching { decodePayloadData<Boolean>(jsonString) }.getOrNull() == true
        logger.i("Gateway", "Invalid session (resumable: $resumable)")
        delay(1_000L + Random.nextLong(0, 2_000))      // Discord asks for a short random pause
        if (resumable && !sessionId.isNullOrBlank()) {
            sendResume()
        } else {
            clearSession()
            sendIdentify()
        }
    }

    private suspend fun handleHello(jsonString: String) {
        val interval = decodePayloadData<Heartbeat>(jsonString)?.heartbeatInterval
        if (!GatewayRules.isValidHeartbeatInterval(interval)) {
            logger.e("Gateway", "Discord sent an invalid heartbeat interval; reconnecting")
            websocket?.close(CloseReason(4000, "Invalid heartbeat interval"))
            return
        }
        logger.i("Gateway", "Setting heartbeatInterval= $interval")
        if (sequence > 0 && !sessionId.isNullOrBlank()) sendResume() else sendIdentify()
        startHeartbeatJob(interval!!)
    }

    protected fun decodeReady(jsonString: String): Ready? {
        return decodePayloadData(jsonString)
    }

    private inline fun <reified T> decodePayloadData(jsonString: String): T? {
        return json.decodeFromString<PayloadData<T>>(jsonString).d
    }

    // ---------------------------------------------------------------- outgoing messages

    private suspend fun sendHeartBeat() {
        logger.i("Gateway", "Sending $HEARTBEAT with seq: $sequence")
        send(op = HEARTBEAT, d = sequence.takeIf { it > 0 })
    }

    private suspend fun sendIdentify() {
        logger.i("Gateway", "Sending $IDENTIFY")
        send(op = IDENTIFY, d = token.toIdentifyPayload())
    }

    private suspend fun sendResume() {
        logger.i("Gateway", "Sending $RESUME")
        send(op = RESUME, d = Resume(seq = sequence, sessionId = sessionId, token = token))
    }

    private fun startHeartbeatJob(interval: Long) {
        heartbeatJob?.cancel()
        heartbeatJob = launch {
            delay((interval * Random.nextDouble()).toLong())      // first beat after a random part of the interval
            while (isActive) {
                if (GatewayRules.shouldReconnectForMissedHeartbeat(awaitingAck)) {
                    logger.w("Gateway", "No heartbeat answer: the connection looks dead, reconnecting")
                    val ws = websocket
                    if (ws != null) {
                        withTimeoutOrNull(3_000) { ws.close(CloseReason(4000, "No heartbeat ACK")) } ?: ws.cancel()
                    }
                    return@launch
                }
                awaitingAck = true
                sendHeartBeat()
                delay(interval)
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class, DelicateCoroutinesApi::class)
    override fun isWebSocketConnected(): Boolean {
        return connected && websocket?.isActive == true && websocket?.outgoing?.isClosedForSend == false
    }

    private suspend inline fun <reified T> send(op: OpCode, d: T?): Boolean {
        val ws = websocket ?: return false
        if (!ws.isActive) return false
        return try {
            ws.send(Frame.Text(json.encodeToString(OutgoingPayload(op = op, d = d))))
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.e("Gateway", "Could not send $op: ${e.message}")
            false
        }
    }

    // ---------------------------------------------------------------- presence

    /**
     * Saves the presence and sends it as soon as the session is ready. It never blocks waiting for the connection:
     * if the socket is down, [connect] keeps retrying and the saved presence goes out after the next login.
     */
    override suspend fun sendActivity(presence: Presence) {
        lastPresence = presence
        if (connected && websocket?.isActive == true) {
            flushPresence()
        } else {
            logger.i("Gateway", "Not connected yet: presence saved, it will be sent when the session is ready")
        }
    }

    private suspend fun flushPresence() {
        sendMutex.withLock {
            if (lastPresence == null || !connected) return
            val gap = System.currentTimeMillis() - lastSentAt
            if (gap < GatewayRules.MIN_PRESENCE_GAP_MS) delay(GatewayRules.MIN_PRESENCE_GAP_MS - gap)   // stay under Discord's limit
            val latest = lastPresence ?: return                  // newest wins if several updates piled up
            if (!connected || latest == lastSent) return
            logger.i("Gateway", "Sending $PRESENCE_UPDATE")
            if (send(op = PRESENCE_UPDATE, d = latest)) {
                lastSent = latest
                lastSentAt = System.currentTimeMillis()
            }
        }
    }

    override fun close() {
        val ws = synchronized(connectionLock) {
            closedForGood = true
            heartbeatJob?.cancel()
            heartbeatJob = null
            connectionJob?.cancel()
            val activeSocket = websocket
            websocket = null
            connected = false
            awaitingAck = false
            clearSession()
            lastSent = null
            job.cancel()
            activeSocket
        }
        // Cancel immediately instead of blocking the caller while waiting for a close frame.
        // This method can be called from Android service/UI lifecycle callbacks.
        ws?.cancel()
        logger.i("Gateway", "Connection to gateway closed")
        status(GatewayState.IDLE)
    }

    private companion object {
        const val CUSTOM_STATUS_TYPE = 4
    }
}
