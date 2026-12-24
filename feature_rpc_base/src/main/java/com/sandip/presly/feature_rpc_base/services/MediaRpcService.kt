/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * MediaRpcService.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.feature_rpc_base.services

import android.app.*
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import com.sandip.presly.data.get_current_data.media.GetCurrentPlayingMedia
import com.sandip.presly.data.rpc.PreslyRPC
import com.sandip.presly.domain.interfaces.Logger
import com.sandip.presly.domain.model.rpc.RpcButtons
import com.sandip.presly.feature_rpc_base.Constants
import com.sandip.presly.feature_rpc_base.setLargeIcon
import com.sandip.presly.preference.Prefs
import com.sandip.presly.preference.Prefs.MEDIA_RPC_ENABLE_TIMESTAMPS
import com.sandip.presly.preference.Prefs.TOKEN
import com.sandip.presly.resources.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import javax.inject.Inject

@AndroidEntryPoint
class MediaRpcService : Service() {

    @Inject
    lateinit var preslyRPC: PreslyRPC

    @Inject
    lateinit var scope: CoroutineScope

    @Inject
    lateinit var getCurrentPlayingMedia: GetCurrentPlayingMedia

    @Inject
    lateinit var logger: Logger

    private var presenceUpdateJob: Job? = null

    @Inject
    lateinit var notificationManager: NotificationManager

    @Inject
    lateinit var notificationBuilder: Notification.Builder

    private lateinit var mediaSessionManager: MediaSessionManager

    private var currentMediaController: MediaController? = null

    override fun onCreate() {
        super.onCreate()
        if (Prefs[TOKEN, ""].isEmpty()) {
            stopSelf()
            return
        }
        val intent = Intent(this, MediaRpcService::class.java)
        intent.action = Constants.ACTION_STOP_SERVICE
        val pendingIntent = PendingIntent.getService(
            this,
            0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val restartIntent = Intent(this, MediaRpcService::class.java)
        restartIntent.action = Constants.ACTION_RESTART_SERVICE
        val restartPendingIntent = PendingIntent.getService(
            this,
            0, restartIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val notification = notificationBuilder
            .setSmallIcon(R.drawable.ic_media_rpc)
            .addAction(R.drawable.ic_media_rpc, getString(R.string.restart), restartPendingIntent)
            .addAction(R.drawable.ic_media_rpc, getString(R.string.exit), pendingIntent)
            .setContentText(getString(R.string.idling_notification))
            .build()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(Constants.NOTIFICATION_ID, notification)
        } else {
            startForeground(Constants.NOTIFICATION_ID, notification, FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        }

        try {
            mediaSessionManager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
            mediaSessionManager.addOnActiveSessionsChangedListener(
                activeSessionsListener,
                ComponentName(this, NotificationListener::class.java)
            )
            onActiveSessionsChanged(null, false)
        } catch (e: SecurityException) {
            logger.e("MediaRPC", "Notification access is not available; stopping media presence.")
            stopSelf()
        }
    }

    suspend private fun updatePresence() {
        val enableTimestamps = Prefs[MEDIA_RPC_ENABLE_TIMESTAMPS, false]
        val playingMedia = getCurrentPlayingMedia()

        notificationManager.notify(
            Constants.NOTIFICATION_ID,
            notificationBuilder
                .setContentTitle(playingMedia.name.ifEmpty { getString(R.string.app_name) })
                .setContentText(
                    (playingMedia.details ?: "").ifEmpty { getString(R.string.idling_notification) }
                )
                .setLargeIcon(
                    rpcImage = playingMedia.largeImage,
                    context = this@MediaRpcService
                )
                .build()
        )

        val rpcButtonsString = Prefs[Prefs.RPC_BUTTONS_DATA, "{}"]
        val rpcButtons = Json.decodeFromString<RpcButtons>(rpcButtonsString)
        when (preslyRPC.isRpcRunning()) {
            true -> {
                if (playingMedia.name.isBlank()) {
                    logger.d("MediaRPC", "Updating RPC with empty data, stopping RPC")
                    preslyRPC.closeRPC()
                    return
                }
                preslyRPC.updateRPC(playingMedia, enableTimestamps)
            }
            false -> {
                if (playingMedia.name.isBlank()) {
                    logger.d("MediaRPC", "Skipping RPC update with empty data")
                    return
                }
                preslyRPC.apply {
                    setName(playingMedia.name)
                    setType(Prefs[Prefs.CUSTOM_ACTIVITY_TYPE, 0])
                    setDetails(playingMedia.details)
                    setState(playingMedia.state)
                    setStartTimestamps(if (enableTimestamps) playingMedia.time?.start else null)
                    setStopTimestamps(if (enableTimestamps) playingMedia.time?.end else null)
                    setStatus(Prefs[Prefs.CUSTOM_ACTIVITY_STATUS, "dnd"])
                    setLargeImage(playingMedia.largeImage, playingMedia.largeText)
                    setSmallImage(playingMedia.smallImage, playingMedia.smallText)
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
        }
    }

    private val mediaControllerCallback = MediaControllerCallback()

    private val activeSessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
            onActiveSessionsChanged(sessions)
        }

    private fun onActiveSessionsChanged(
        mediaSessions: List<MediaController>?,
        isEvent: Boolean = true
    ) {
        logger.d("MediaRPC", "Active sessions changed")
        schedulePresenceUpdate(if (isEvent) 1_500L else 0L, refreshSessions = true)
    }

    private fun schedulePresenceUpdate(delayMs: Long = 1_000L, refreshSessions: Boolean = false) {
        presenceUpdateJob?.cancel()
        presenceUpdateJob = scope.launch {
            try {
                if (delayMs > 0L) delay(delayMs)
                if (refreshSessions) {
                    val sessions = mediaSessionManager.getActiveSessions(
                        ComponentName(this@MediaRpcService, NotificationListener::class.java)
                    )
                    val nextController = sessions.firstOrNull()
                    currentMediaController?.unregisterCallback(mediaControllerCallback)
                    currentMediaController = nextController
                    currentMediaController?.registerCallback(mediaControllerCallback, Handler(Looper.getMainLooper()))
                }
                updatePresence()
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                logger.e("MediaRPC", "Notification access was revoked; stopping media presence.")
                preslyRPC.closeRPC()
                stopSelf()
            } catch (e: Exception) {
                logger.e("MediaRPC", "Could not update media presence: ${e.message ?: e::class.java.simpleName}")
            }
        }
    }

    private inner class MediaControllerCallback: MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            super.onPlaybackStateChanged(state)

            // Cancel all previous jobs and start new job to prevent conflict/spam
            schedulePresenceUpdate()
        }
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            super.onMetadataChanged(metadata)

            schedulePresenceUpdate()
        }
        override fun onSessionDestroyed() {
            super.onSessionDestroyed()

            schedulePresenceUpdate(0L)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (Prefs[TOKEN, ""].isEmpty()) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        when (intent?.action) {
            Constants.ACTION_STOP_SERVICE -> {
                stopSelf(startId)
                return START_NOT_STICKY
            }
            Constants.ACTION_RESTART_SERVICE -> {
                preslyRPC.closeRPC()
                schedulePresenceUpdate(0L, refreshSessions = true)
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        if (::mediaSessionManager.isInitialized) {
            mediaSessionManager.removeOnActiveSessionsChangedListener(activeSessionsListener)
        }
        currentMediaController?.unregisterCallback(mediaControllerCallback)
        presenceUpdateJob?.cancel()
        currentMediaController = null
        scope.cancel()
        preslyRPC.closeRPC()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
