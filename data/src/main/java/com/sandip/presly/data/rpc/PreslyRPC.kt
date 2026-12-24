/*
 *
 *  ******************************************************************
 *  *  * Copyright (C) 2022
 *  *  * KizzyRPC.kt is part of Kizzy
 *  *  *  and can not be copied and/or distributed without the express
 *  *  * permission of yzziK(Vaibhav)
 *  *  *****************************************************************
 *
 *
 */

package com.sandip.presly.data.rpc

import com.sandip.presly.domain.interfaces.Logger
import com.sandip.presly.domain.repository.PreslyRepository
import com.sandip.presly.preference.Prefs
import com.sandip.presly.preference.Prefs.CUSTOM_ACTIVITY_TYPE
import presly.gateway.DiscordWebSocket
import presly.gateway.entities.presence.Activity
import presly.gateway.entities.presence.Assets
import presly.gateway.entities.presence.Metadata
import presly.gateway.entities.presence.Party
import presly.gateway.entities.presence.Presence
import presly.gateway.entities.presence.Timestamps
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeout

class PreslyRPC(
    private val token: String,
    private val preslyRepository: PreslyRepository,
    private val discordWebSocket: DiscordWebSocket,
    private val logger: Logger
) {
    private lateinit var presence: Presence
    private var activityName: String? = null
    private var applicationIdNumber = Prefs[Prefs.CUSTOM_ACTIVITY_APPLICATION_ID, Constants.APPLICATION_ID]
    private var details: String? = null
    private var state: String? = null
    private var party: Party? = null
    private var largeImage: RpcImage? = null
    private var smallImage: RpcImage? = null
    private var largeText: String? = null
    private var smallText: String? = null
    private var status: String? = null
    private var startTimestamps: Long? = null
    private var stopTimestamps: Long? = null
    private var type: Int = 0
    private var platform: String? = null
    private var button1Text: String? = null
    private var button2Text: String? = null
    private var button1Url: String? = null
    private var button2Url: String? = null

    private fun configuredButtons(): List<Pair<String, String?>> =
        listOfNotNull(
            button1Text?.takeIf { it.isNotBlank() }?.let { it to button1Url?.takeIf(String::isNotBlank) },
            button2Text?.takeIf { it.isNotBlank() }?.let { it to button2Url?.takeIf(String::isNotBlank) }
        )
    private var url: String? = null

    fun closeRPC() {
        discordWebSocket.close()
    }

    fun isRpcRunning(): Boolean {
        return discordWebSocket.isWebSocketConnected()
    }

    /**
     * Use Regex to check if token are valid
     * @return true if token is valid else false
     *
     * source: [#token-structure](https://gist.github.com/aydynx/5d29e903417354fd25641b98efc9d437#token-structure)
     */
    private fun isUserTokenValid(): Boolean {
        /*val regex = Regex(
            "[a-z\\d]{24}\\.[a-z\\d]{6}\\.([\\w-]{107}|[\\w-]{38}|[\\w-]{27})|mfa\\.[\\w-]{84}",
            RegexOption.IGNORE_CASE
        )
        return regex.matches(token)*/
        return token.isNotBlank()
    }

    /**
     * Activity Name of Rpc
     *
     * @param activity_name
     * @return
     */
    fun setName(activity_name: String?): PreslyRPC {
        this.activityName = activity_name
        return this
    }

    /**
     * Details of Rpc
     *
     * @param details
     * @return
     */
    fun setDetails(details: String?): PreslyRPC {
        this.details = details
        return this
    }

    /**
     * Rpc State
     *
     * @param state
     * @return
     */
    fun setState(state: String?): PreslyRPC {
        this.state = state
        return this
    }

    /**
     * Party of Rpc
     *
     * @param current Current party size
     * @param max Max party size
     * @return
     */
    fun setPartySize(current: Int?, max: Int?): PreslyRPC {
        this.party = if (current != null && max != null) {
            Party(id = "presly", size = arrayOf(current, max))
        } else {
            null
        }
        return this
    }

    /**
     * Large image on rpc
     * How to get Image ?
     * Upload image to any discord chat and copy its media link it should look like "https://media.discordapp.net/attachments/90202992002/xyz.png" now just use the image link from attachments part
     * so it would look like: .setLargeImage("attachments/90202992002/xyz.png")
     * @param large_image
     * @return
     */
    fun setLargeImage(large_image: RpcImage?, large_text: String? = null): PreslyRPC {
        this.largeText = large_text.takeIf { !it.isNullOrEmpty() }
        this.largeImage = large_image
        return this
    }

    /**
     * Small image on Rpc
     *
     * @param small_image
     * @return
     */
    fun setSmallImage(small_image: RpcImage?, small_text: String? = null): PreslyRPC {
        this.smallText = small_text.takeIf { !it.isNullOrEmpty() }
        this.smallImage = small_image
        return this
    }

    /**
     * start timestamps
     *
     * @param start_timestamps
     * @return
     */
    fun setStartTimestamps(start_timestamps: Long?): PreslyRPC {
        this.startTimestamps = start_timestamps
        return this
    }

    /**
     * stop timestamps
     *
     * @param stop_timestamps
     * @return
     */
    fun setStopTimestamps(stop_timestamps: Long?): PreslyRPC {
        this.stopTimestamps = stop_timestamps
        return this
    }

    /**
     * Activity Types
     * 0: Playing
     * 1: Streaming
     * 2: Listening
     * 3: Watching
     * 5: Competing
     *
     * @param type
     * @return
     */

    fun setType(type: Int): PreslyRPC {
        if (type in 0..5)
            this.type = type
        else this.type = 0
        return this
    }

    /** Status type for profile online,idle,dnd
     *
     * @param status
     * @return
     */
    fun setStatus(status: String?): PreslyRPC {
        this.status = status
        return this
    }

    /** Platform type for profile xbox,playstation,pc,ios,android etc.
     *
     * @param platform
     * @return
     */
    fun setPlatform(platform: String?): PreslyRPC {
        this.platform = platform
        return this
    }

    /**
     * Button1 text
     * @param button1_Text
     * @return
     */
    fun setButton1(button1_Text: String?): PreslyRPC {
        button1Text = button1_Text
        return this
    }

    /**
     * Button2 text
     * @param button2_text
     * @return
     */
    fun setButton2(button2_text: String?): PreslyRPC {
        button2Text = button2_text
        return this
    }

    /**
     * Button1 url
     * @param url
     * @return
     */
    fun setButton1URL(url: String?): PreslyRPC {
        button1Url = url
        return this
    }

    /**
     * Button2 url
     * @param url
     * @return
     */
    fun setButton2URL(url: String?): PreslyRPC {
        button2Url = url
        return this
    }
    /**
     * Streaming Url
     * @param url The streaming type currently only supports Twitch and YouTube.
     * Only https://twitch.tv/ and https://youtube.com/ urls will work
     */
    fun setStreamUrl(url: String?): PreslyRPC {
        this.url = url
        return this
    }

    private fun String.sanitize(): String {
        return if (this.length > 128) {
            this.substring(0, 128)
        } else {
            this
        }
    }

    /**
     * An image problem (image service down or slow, a bad icon) must never stop the presence. Resolve the image with a time limit
     * and, if that fails, send the presence without it. The reason goes to the in-app Logs.
     */
    private suspend fun RpcImage?.safeResolve(): String? {
        if (this == null) return null
        return try {
            val result = withTimeout(IMAGE_TIMEOUT_MS) { resolveImage(preslyRepository) }
            if (result == null) {
                logger.w("PreslyRPC", "The image service did not return an image, sending the presence without it")
            }
            result
        } catch (e: TimeoutCancellationException) {
            logger.w("PreslyRPC", "Image took longer than ${IMAGE_TIMEOUT_MS / 1000}s, sending the presence without it")
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.w("PreslyRPC", "Image failed (${e.message ?: e::class.simpleName}), sending the presence without it")
            null
        }
    }

    suspend fun build() {
        val buttonEntries = configuredButtons()
        presence = Presence(
            activities = listOf(
                Activity(
                    name = activityName,
                    state = state?.sanitize(),
                    details = details?.sanitize(),
                    party = party.takeIf { party != null },
                    type = type,
                    platform = platform?.sanitize(),
                    timestamps = Timestamps(
                        start = startTimestamps,
                        end = stopTimestamps
                    ).takeIf { startTimestamps != null || stopTimestamps != null },
                    assets = Assets(
                        largeImage = largeImage.safeResolve(),
                        smallImage = smallImage.safeResolve(),
                        largeText = largeText?.sanitize(),
                        smallText = smallText?.sanitize()
                    ).takeIf { largeImage != null || smallImage != null },
                    buttons = buttonEntries.map { it.first }.takeIf { it.isNotEmpty() },
                    metadata = Metadata(buttonUrls = buttonEntries.map { it.second })
                        .takeIf { buttonEntries.any { entry -> entry.second != null } },
                    applicationId = applicationIdNumber.takeIf { it.isNotEmpty() } ?: Constants.APPLICATION_ID,
                    url = url
                )
            ),
            afk = true,
            since = startTimestamps.takeIf { startTimestamps != null }?: System.currentTimeMillis(),
            status = status
        )
        connectToWebSocket()
    }
    private suspend fun connectToWebSocket() {
        if (!isUserTokenValid()) {
            logger.e(
                tag = "PreslyRPC",
                event = "Discord session token is missing; log in again before starting Custom RPC"
            )
            throw IllegalStateException("Discord session token is missing. Log in again.")
        }
        discordWebSocket.connect()
        discordWebSocket.sendActivity(presence)
    }

    suspend fun updateRPC(commonRpc: CommonRpc, enableTimestamps: Boolean? = true) {
        if (!discordWebSocket.isActive) return
        var time = Timestamps(start = startTimestamps)
        if (commonRpc.time != null)
            Timestamps(end = commonRpc.time.end, start = commonRpc.time.start).also { time = it }
        val commonParty = if (commonRpc.partyCurrentSize != null && commonRpc.partyMaxSize != null) {
            Party(id = "presly", size = arrayOf(commonRpc.partyCurrentSize, commonRpc.partyMaxSize))
        } else {
            null
        }
        val buttonEntries = configuredButtons()
        discordWebSocket.sendActivity(
            Presence(
                activities = listOf(
                    Activity(
                        name = commonRpc.name,
                        details = commonRpc.details?.takeIf { it.isNotEmpty() }?.sanitize(),
                        state = commonRpc.state?.takeIf { it.isNotEmpty() }?.sanitize(),
                        type = commonRpc.type ?: Prefs[CUSTOM_ACTIVITY_TYPE, 0],
                        platform = commonRpc.platform?.sanitize(),
                        timestamps = time.takeIf { enableTimestamps == true },
                        assets = Assets(
                                largeImage = commonRpc.largeImage.safeResolve(),
                                smallImage = commonRpc.smallImage.safeResolve(),
                                largeText = commonRpc.largeText?.sanitize(),
                                smallText = commonRpc.smallText?.sanitize()
                            ).takeIf { commonRpc.largeImage != null || commonRpc.smallImage != null },
                        party = commonParty,
                        buttons = buttonEntries.map { it.first }.takeIf { it.isNotEmpty() },
                        metadata = Metadata(buttonUrls = buttonEntries.map { it.second })
                            .takeIf { buttonEntries.any { entry -> entry.second != null } },
                        applicationId = applicationIdNumber.takeIf { it.isNotEmpty() } ?: Constants.APPLICATION_ID

                    )
                ),
                afk = true,
                since = startTimestamps,
                status = this.status
            )
        )
    }
}

private const val IMAGE_TIMEOUT_MS = 12_000L
