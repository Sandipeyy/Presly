/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * AppDetectionService.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

@file:Suppress("DEPRECATION")

package com.sandip.presly.feature_rpc_base.services

import android.app.AppOpsManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
import android.os.Build
import android.os.IBinder
import android.os.Process
import com.blankj.utilcode.util.AppUtils
import com.sandip.presly.data.rpc.PreslyRPC
import com.sandip.presly.data.rpc.RpcImage
import com.sandip.presly.domain.interfaces.Logger
import com.sandip.presly.domain.status.RpcStatus
import com.sandip.presly.domain.model.rpc.RpcButtons
import com.sandip.presly.feature_rpc_base.Constants
import com.sandip.presly.feature_rpc_base.setLargeIcon
import com.sandip.presly.preference.Prefs
import com.sandip.presly.resources.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject

@AndroidEntryPoint
class AppDetectionService : Service() {

    @Inject
    lateinit var preslyRPC: PreslyRPC

    @Inject
    lateinit var scope: CoroutineScope

    @Inject
    lateinit var notificationBuilder: Notification.Builder

    @Inject
    lateinit var notificationManager: NotificationManager

    @Inject
    lateinit var logger: Logger

    private lateinit var pendingIntent: PendingIntent

    private lateinit var restartPendingIntent: PendingIntent

    // What the detector remembers between polls
    private var lastHandledKey = ""            // "package:enabled", so we only act when something changes
    private var foregroundPackage: String? = null
    private var lastEventTime = 0L
    private var detectionJob: Job? = null
    private var quietPasses = 0                // passes in a row where Android reported no usage events at all
    private var usingFallback = false
    override fun onBind(intent: Intent): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            Constants.ACTION_STOP_SERVICE -> {
                stopSelf(startId)
                return START_NOT_STICKY
            }
            Constants.ACTION_RESTART_SERVICE -> {
                // Reinitialize the current instance; stopping and immediately
                // starting the same service can race with Android's teardown.
                handleAppDetection()
            }
            else -> handleAppDetection()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        RpcStatus.setDetectionRunning(false)
        scope.cancel()
        preslyRPC.closeRPC()
        super.onDestroy()
    }

    private fun handleAppDetection() {
        val stopIntent = createStopIntent()
        pendingIntent = createPendingIntent(stopIntent)

        val restartIntent = createRestartIntent()
        restartPendingIntent = PendingIntent.getService(
            this,
            0, restartIntent, PendingIntent.FLAG_IMMUTABLE
        )
        // Adding action to notification builder here to avoid having multiple Exit buttons
        // https://github.com/dead8309/Kizzy/issues/197
        notificationBuilder
            .setSmallIcon(R.drawable.ic_apps)
            .addAction(R.drawable.ic_apps, getString(R.string.restart), restartPendingIntent)
            .addAction(R.drawable.ic_apps, getString(R.string.exit), pendingIntent)


        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(Constants.NOTIFICATION_ID, createDefaultNotification())
        } else {
            startForeground(Constants.NOTIFICATION_ID, createDefaultNotification(), FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        }

        detectionJob?.cancel()
        lastHandledKey = ""
        foregroundPackage = null
        lastEventTime = System.currentTimeMillis() - INITIAL_LOOKBACK_MS
        quietPasses = 0
        usingFallback = false
        if (!hasUsageAccess()) {
            logger.e(
                "AppDetection",
                "Usage access is not granted. Enable Usage Access for Presly in Android settings, then start detection again."
            )
            RpcStatus.setDetectionRunning(false)
            stopSelf()
            return
        }
        logger.i("AppDetection", "Started, checking the foreground app every ${POLL_INTERVAL_MS / 1000}s")
        RpcStatus.setDetectionRunning(true)
        detectionJob = scope.launch {
            while (isActive) {
                try {
                    if (!hasUsageAccess()) {
                        logger.e(
                            "AppDetection",
                            "Usage access was revoked. Detection has stopped; enable Usage Access and start detection again."
                        )
                        stopSelf()
                        return@launch
                    }
                    val packageName = readForegroundPackage()
                    RpcStatus.setForeground(packageName)
                    if (packageName != null && packageName !in EXCLUDED_APPS) {
                        // lists are read on every pass, so changes in the app list apply without a restart
                        handleValidPackage(packageName, getEnabledPackages(), getRpcButtons())
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // one failed pass (network, image lookup, bad data) must never stop detection
                    logger.e("AppDetection", "Detection error, will retry: ${e.message ?: e::class.java.simpleName}")
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun getEnabledPackages(): List<String> {
        val apps = Prefs[Prefs.ENABLED_APPS, "[]"]
        return Json.decodeFromString(apps)
    }

    private fun getRpcButtons(): RpcButtons {
        val rpcButtonsString = Prefs[Prefs.RPC_BUTTONS_DATA, "{}"]
        return Json.decodeFromString(rpcButtonsString)
    }

    private fun hasUsageAccess(): Boolean = runCatching {
        val ops = getSystemService(APP_OPS_SERVICE) as AppOpsManager
        ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    /**
     * The app currently in front, read from Android's usage EVENTS (resumed / paused), not from the daily summary.
     * The old summary lookup returned nothing whenever only one app had been used in the last 10 seconds.
     * Returns null while no app is in front (for example the screen is off), so the last presence is left alone.
     */
    private fun readForegroundPackage(): String? {
        val usm = getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val events = usm.queryEvents(lastEventTime, now) ?: return foregroundPackage
        val event = UsageEvents.Event()
        var newest = lastEventTime
        var anyEvent = false
        while (events.hasNextEvent()) {
            anyEvent = true
            events.getNextEvent(event)
            if (event.timeStamp > newest) newest = event.timeStamp
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> foregroundPackage = event.packageName
                UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED ->
                    if (event.packageName == foregroundPackage) foregroundPackage = null
            }
        }
        // events can arrive a few seconds late, so keep a 30s overlap (re-reading them is harmless)
        lastEventTime = maxOf(newest, now - 30_000L)

        // Some phones (reported on Oppo, Huawei and others) hand out no usage events. If that goes on for a while and nothing is known,
        // fall back to the usage summary, as Kizzey does.
        quietPasses = if (!anyEvent && foregroundPackage == null) quietPasses + 1 else 0
        if (quietPasses >= QUIET_PASSES_BEFORE_FALLBACK) {
            fallbackFromUsageStats(now)?.let {
                if (!usingFallback) {
                    usingFallback = true
                    logger.w("AppDetection", "This phone reports no usage events, using the usage summary instead (less exact)")
                }
                return it
            }
        }
        return foregroundPackage
    }

    /** The app used most recently in the last 10 minutes, ignoring Presly and Discord. */
    private fun fallbackFromUsageStats(now: Long): String? = runCatching {
        val usm = getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager
        usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 10 * 60 * 1000L, now)
            ?.filter { it.packageName !in EXCLUDED_APPS && it.lastTimeUsed > 0 }
            ?.maxByOrNull { it.lastTimeUsed }
            ?.packageName
    }.getOrNull()

    private suspend fun handleValidPackage(
        packageName: String,
        enabledPackages: List<String>,
        rpcButtons: RpcButtons,
    ) {
        val enabled = packageName in enabledPackages
        val key = "$packageName:$enabled"
        if (key == lastHandledKey) return
        logger.i("AppDetection", "Foreground app: $packageName (${if (enabled) "enabled" else "not enabled"})")
        if (enabled) handleEnabledPackage(packageName, rpcButtons) else handleDisabledPackage()
        lastHandledKey = key   // only after success, so a failed attempt is retried on the next pass
    }

    private suspend fun handleEnabledPackage(packageName: String, rpcButtons: RpcButtons) {
        // Always rebuild: switching from one enabled app to another must update the presence too.
        run {
            preslyRPC.apply {
                setName(AppUtils.getAppName(packageName))
                setStartTimestamps(System.currentTimeMillis())
                setStatus(Prefs[Prefs.CUSTOM_ACTIVITY_STATUS, "dnd"])
                setLargeImage(RpcImage.ApplicationIcon(packageName, this@AppDetectionService))
                if (Prefs[Prefs.USE_RPC_BUTTONS, false]) {
                    with(rpcButtons) {
                        setButton1(button1.takeIf { it.isNotEmpty() })
                        setButton1URL(button1Url.takeIf { it.isNotEmpty() })
                        setButton2(button2.takeIf { it.isNotEmpty() })
                        setButton2URL(button2Url.takeIf { it.isNotEmpty() })
                    }
                }
                build()
            }
        }
        notificationManager.notify(
            Constants.NOTIFICATION_ID, notificationBuilder
                .setContentText(packageName)
                .setLargeIcon(
                    rpcImage = RpcImage.ApplicationIcon(packageName, this@AppDetectionService),
                    context = this@AppDetectionService
                )
                .build()
        )
    }

    private fun handleDisabledPackage() {
        if (preslyRPC.isRpcRunning()) {
            preslyRPC.closeRPC()
        }
        notificationManager.notify(Constants.NOTIFICATION_ID, createDefaultNotification())
    }

    private fun createDefaultNotification(): Notification {
        return Notification.Builder(this, Constants.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_apps)
            .setContentTitle(getString(R.string.service_enabled))
            .addAction(R.drawable.ic_apps, getString(R.string.exit), pendingIntent)
            .addAction(R.drawable.ic_apps, getString(R.string.restart), restartPendingIntent)
            .build()
    }

    private fun createStopIntent(): Intent {
        val stopIntent = Intent(this, AppDetectionService::class.java)
        stopIntent.action = Constants.ACTION_STOP_SERVICE
        return stopIntent
    }

    private fun createRestartIntent(): Intent {
        val restartIntent = Intent(this, AppDetectionService::class.java)
        restartIntent.action = Constants.ACTION_RESTART_SERVICE
        return restartIntent
    }

    private fun createPendingIntent(stopIntent: Intent): PendingIntent {
        return PendingIntent.getService(this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        val EXCLUDED_APPS = listOf("com.sandip.presly", "com.discord")
        private const val POLL_INTERVAL_MS = 2_000L
        private const val QUIET_PASSES_BEFORE_FALLBACK = 5
        private const val INITIAL_LOOKBACK_MS = 10 * 60 * 1000L
    }
}
