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
import com.sandip.presly.data.rpc.PreslyRPC
import com.sandip.presly.data.utils.toRpcImage
import com.sandip.presly.domain.model.rpc.RpcConfig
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

        if (config == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        rpcData = config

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
            .setContentText(config.name)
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
                            rpcImage = config.largeImg.toRpcImage(),
                            context = this@CustomRpcService
                        )
                        .build()
                )

                preslyRPC.apply {
                    setName(config.name)
                    setDetails(config.details.ifEmpty { null })
                    setState(config.state.ifEmpty { null })
                    setPartySize(
                        config.partyCurrentSize.toIntOrNull(),
                        config.partyMaxSize.toIntOrNull()
                    )
                    setStatus(config.status.ifEmpty { "online" })
                    setType(config.type.toIntOrNull() ?: 0)
                    setPlatform(config.platform.ifEmpty { null })
                    setStartTimestamps(config.timestampsStart.toLongOrNull())
                    setStopTimestamps(config.timestampsStop.toLongOrNull())
                    setButton1(config.button1.ifEmpty { null })
                    setButton1URL(config.button1link.ifEmpty { null })
                    setButton2(config.button2.ifEmpty { null })
                    setButton2URL(config.button2link.ifEmpty { null })
                    setLargeImage(config.largeImg.toRpcImage(), config.largeText)
                    setSmallImage(config.smallImg.toRpcImage(), config.smallText)
                    setStreamUrl(config.url.ifEmpty { null })
                    build()
                }

                // Keep the partial wake lock alive only while this service is
                // active, renewing it periodically instead of acquiring it
                // without a timeout.
                while (isActive) {
                    delay(WAKELOCK_RENEW_INTERVAL_MS)
                    renewWakeLock()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                stopSelf(startId)
            }
        }

        return START_NOT_STICKY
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
        private const val WAKELOCK_RENEW_INTERVAL_MS = 8 * 60 * 1000L
    }
}
