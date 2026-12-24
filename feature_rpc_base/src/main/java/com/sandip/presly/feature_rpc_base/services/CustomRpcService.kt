/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * CustomRpcService.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.feature_rpc_base.services

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.PowerManager.WakeLock
import android.os.SystemClock
import com.sandip.presly.data.rpc.PreslyRPC
import com.sandip.presly.data.utils.toRpcImage
import com.sandip.presly.domain.model.rpc.RpcConfig
import com.sandip.presly.domain.status.GatewayState
import com.sandip.presly.domain.status.RpcStatus
import com.sandip.presly.feature_rpc_base.Constants
import com.sandip.presly.feature_rpc_base.setLargeIcon
import com.sandip.presly.resources.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.net.URI
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class CustomRpcService : Service() {
    private var rpcData: RpcConfig? = null
    private var wakeLock: WakeLock? = null

    @Inject
    lateinit var preslyRPC: PreslyRPC

    // ServiceComponent provides a separate scope for this service instance.
    @Inject
    lateinit var scope: CoroutineScope

    @Inject
    lateinit var notificationBuilder: Notification.Builder

    @Inject
    lateinit var notificationManager: NotificationManager

    @Suppress("DEPRECATION")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == Constants.ACTION_STOP_SERVICE) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val config = intent?.getStringExtra("RPC")?.let { raw ->
            runCatching { Json.decodeFromString<RpcConfig>(raw) }.getOrNull()
        }

        val validatedConfig = config?.validatedForPresence()
        if (validatedConfig == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        rpcData = validatedConfig

        // A new start replaces the previous configuration; do not leave two
        // presence builds running against the same Discord connection.
        scope.coroutineContext.cancelChildren()
        preslyRPC.closeRPC()

        val stopIntent = Intent(this, CustomRpcService::class.java).apply {
            action = Constants.ACTION_STOP_SERVICE
        }
        val pendingIntent = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = notificationBuilder
            .setContentTitle(getString(R.string.custom_rpc_running))
            .setContentText(validatedConfig.name)
            .setSmallIcon(R.drawable.ic_rpc_placeholder)
            .addAction(R.drawable.ic_rpc_placeholder, getString(R.string.exit), pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            startForeground(Constants.NOTIFICATION_ID, notification)
        } else {
            startForeground(
                Constants.NOTIFICATION_ID,
                notification,
                FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        }

        acquireWakeLock()

        scope.launch {
            try {
                notificationManager.notify(
                    Constants.NOTIFICATION_ID,
                    notificationBuilder
                        .setLargeIcon(
                            rpcImage = validatedConfig.largeImg.toRpcImage(),
                            context = this@CustomRpcService
                        )
                        .build()
                )

                preslyRPC.apply {
                    setName(validatedConfig.name)
                    setDetails(validatedConfig.details.ifEmpty { null })
                    setState(validatedConfig.state.ifEmpty { null })
                    setPartySize(
                        validatedConfig.partyCurrentSize.toIntOrNull(),
                        validatedConfig.partyMaxSize.toIntOrNull()
                    )
                    setStatus(validatedConfig.status.ifEmpty { "online" })
                    setType(validatedConfig.type.toIntOrNull() ?: 0)
                    setPlatform(validatedConfig.platform.ifEmpty { null })
                    setStartTimestamps(validatedConfig.timestampsStart.toLongOrNull())
                    setStopTimestamps(validatedConfig.timestampsStop.toLongOrNull())
                    setButton1(validatedConfig.button1.ifEmpty { null })
                    setButton1URL(validatedConfig.button1link.ifEmpty { null })
                    setButton2(validatedConfig.button2.ifEmpty { null })
                    setButton2URL(validatedConfig.button2link.ifEmpty { null })
                    setLargeImage(validatedConfig.largeImg.toRpcImage(), validatedConfig.largeText)
                    setSmallImage(validatedConfig.smallImg.toRpcImage(), validatedConfig.smallText)
                    setStreamUrl(validatedConfig.url.ifEmpty { null })
                    build()
                }

                // A rejected Discord session cannot recover by retrying. Stop the
                // foreground service instead of renewing its wake lock indefinitely.
                var lastWakeLockRenewal = SystemClock.elapsedRealtime()
                while (isActive) {
                    delay(GATEWAY_STATUS_CHECK_INTERVAL_MS)
                    if (RpcStatus.gateway.value == GatewayState.REJECTED) {
                        stopSelf(startId)
                        return@launch
                    }
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastWakeLockRenewal >= WAKELOCK_RENEW_INTERVAL_MS) {
                        renewWakeLock()
                        lastWakeLockRenewal = now
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                stopSelf(startId)
            }
        }

        return START_NOT_STICKY
    }


    private fun RpcConfig.validatedForPresence(): RpcConfig? {
        val activityName = name.trim().take(128)
        if (activityName.isBlank()) return null

        val currentParty = partyCurrentSize.toIntOrNull()
        val maximumParty = partyMaxSize.toIntOrNull()
        val hasValidParty = currentParty != null && maximumParty != null &&
            currentParty > 0 && maximumParty > 0 && currentParty <= maximumParty

        return copy(
            name = activityName,
            details = details.trim().take(128),
            state = state.trim().take(128),
            status = status.trim().lowercase(Locale.ROOT)
                .takeIf { it in setOf("online", "idle", "dnd", "invisible") } ?: "online",
            type = type.toIntOrNull()?.takeIf { it in 0..5 }?.toString() ?: "0",
            platform = platform.trim().take(128),
            timestampsStart = timestampsStart.toLongOrNull()?.takeIf { it > 0L }?.toString().orEmpty(),
            timestampsStop = timestampsStop.toLongOrNull()?.takeIf { it > 0L }?.toString().orEmpty(),
            partyCurrentSize = if (hasValidParty) currentParty.toString() else "",
            partyMaxSize = if (hasValidParty) maximumParty.toString() else "",
            button1 = button1.trim().take(32),
            button1link = button1link.safeWebUrl().orEmpty().takeIf { button1.isNotBlank() }.orEmpty(),
            button2 = button2.trim().take(32),
            button2link = button2link.safeWebUrl().orEmpty().takeIf { button2.isNotBlank() }.orEmpty(),
            largeText = largeText.trim().take(128),
            smallText = smallText.trim().take(128),
            url = url.safeStreamingUrl().orEmpty()
        )
    }

    private fun String.safeWebUrl(): String? {
        val value = trim()
        if (value.isBlank()) return null
        val uri = runCatching { URI(value) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme !in setOf("http", "https") || uri.host.isNullOrBlank()) return null
        return uri.toASCIIString()
    }

    private fun String.safeStreamingUrl(): String? {
        val safeUrl = safeWebUrl() ?: return null
        val host = URI(safeUrl).host.lowercase(Locale.ROOT)
        val supported = listOf("twitch.tv", "youtube.com", "youtu.be")
        return safeUrl.takeIf { supported.any { domain -> host == domain || host.endsWith(".$domain") } }
    }

    private fun acquireWakeLock() {
        if (wakeLock == null) {
            val powerManager = getSystemService(POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                WAKELOCK
            ).apply {
                setReferenceCounted(false)
            }
        }

        renewWakeLock()
    }

    private fun renewWakeLock() {
        wakeLock?.let { lock ->
            if (lock.isHeld) lock.release()
            lock.acquire(WAKELOCK_TIMEOUT_MS)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        preslyRPC.closeRPC()
        wakeLock?.let { lock ->
            if (lock.isHeld) lock.release()
        }
        wakeLock = null
        rpcData = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val WAKELOCK = "presly:CustomRPC"
        private const val WAKELOCK_TIMEOUT_MS = 10 * 60 * 1000L
        private const val GATEWAY_STATUS_CHECK_INTERVAL_MS = 1_000L
        private const val WAKELOCK_RENEW_INTERVAL_MS = 8 * 60 * 1000L
    }
}
