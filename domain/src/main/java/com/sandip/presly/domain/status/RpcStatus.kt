package com.sandip.presly.domain.status

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class GatewayState { IDLE, CONNECTING, CONNECTED, RECONNECTING, REJECTED }

/**
 * A live read-out of the chain behind a presence (detector -> Discord connection) so the app can show what is working
 * and what is not, instead of failing silently.
 */
object RpcStatus {
    private val _gateway = MutableStateFlow(GatewayState.IDLE)
    private val _gatewayNote = MutableStateFlow("")
    private val _foreground = MutableStateFlow<String?>(null)
    private val _detectionRunning = MutableStateFlow(false)

    val gateway: StateFlow<GatewayState> = _gateway
    val gatewayNote: StateFlow<String> = _gatewayNote
    val foreground: StateFlow<String?> = _foreground
    val detectionRunning: StateFlow<Boolean> = _detectionRunning

    fun setGateway(state: GatewayState, note: String = "") {
        _gateway.value = state
        _gatewayNote.value = note
    }

    fun setForeground(packageName: String?) { _foreground.value = packageName }

    fun setDetectionRunning(running: Boolean) {
        _detectionRunning.value = running
        if (!running) _foreground.value = null
    }
}
