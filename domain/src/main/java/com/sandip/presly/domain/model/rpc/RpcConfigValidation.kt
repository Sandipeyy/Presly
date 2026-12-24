package com.sandip.presly.domain.model.rpc

import java.net.URI
import java.util.Locale

/**
 * Normalizes a saved RPC configuration before it is passed to Discord.
 *
 * Returns null when the activity has no usable name.
 */
fun RpcConfig.validatedForPresence(): RpcConfig? {
    val activityName = name.trim().take(MAX_ACTIVITY_TEXT_LENGTH)
    if (activityName.isBlank()) return null

    val currentParty = partyCurrentSize.toIntOrNull()
    val maximumParty = partyMaxSize.toIntOrNull()
    val hasValidParty = currentParty != null && maximumParty != null &&
        currentParty > 0 && maximumParty > 0 && currentParty <= maximumParty

    return copy(
        name = activityName,
        details = details.trim().take(MAX_ACTIVITY_TEXT_LENGTH),
        state = state.trim().take(MAX_ACTIVITY_TEXT_LENGTH),
        status = status.trim().lowercase(Locale.ROOT)
            .takeIf { it in VALID_STATUSES } ?: DEFAULT_STATUS,
        type = type.toIntOrNull()?.takeIf { it in VALID_ACTIVITY_TYPES }?.toString()
            ?: DEFAULT_ACTIVITY_TYPE.toString(),
        platform = platform.trim().take(MAX_ACTIVITY_TEXT_LENGTH),
        timestampsStart = timestampsStart.toLongOrNull()?.takeIf { it > 0L }?.toString().orEmpty(),
        timestampsStop = timestampsStop.toLongOrNull()?.takeIf { it > 0L }?.toString().orEmpty(),
        partyCurrentSize = if (hasValidParty) currentParty.toString() else "",
        partyMaxSize = if (hasValidParty) maximumParty.toString() else "",
        button1 = button1.trim().take(MAX_BUTTON_LABEL_LENGTH),
        button1link = button1link.safeWebUrl()
            .orEmpty().takeIf { button1.isNotBlank() }.orEmpty(),
        button2 = button2.trim().take(MAX_BUTTON_LABEL_LENGTH),
        button2link = button2link.safeWebUrl()
            .orEmpty().takeIf { button2.isNotBlank() }.orEmpty(),
        largeText = largeText.trim().take(MAX_ACTIVITY_TEXT_LENGTH),
        smallText = smallText.trim().take(MAX_ACTIVITY_TEXT_LENGTH),
        url = url.safeStreamingUrl().orEmpty()
    )
}

private fun String.safeWebUrl(): String? {
    val value = trim()
    if (value.isBlank()) return null
    val uri = runCatching { URI(value) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase(Locale.ROOT)
    if (scheme !in WEB_URL_SCHEMES || uri.host.isNullOrBlank()) return null
    return uri.toASCIIString()
}

private fun String.safeStreamingUrl(): String? {
    val safeUrl = safeWebUrl() ?: return null
    val host = URI(safeUrl).host.lowercase(Locale.ROOT)
    return safeUrl.takeIf {
        SUPPORTED_STREAMING_DOMAINS.any { domain ->
            host == domain || host.endsWith(".$domain")
        }
    }
}

private const val MAX_ACTIVITY_TEXT_LENGTH = 128
private const val MAX_BUTTON_LABEL_LENGTH = 32
private const val DEFAULT_STATUS = "online"
private const val DEFAULT_ACTIVITY_TYPE = 0
private val VALID_STATUSES = setOf("online", "idle", "dnd", "invisible")
private val VALID_ACTIVITY_TYPES = 0..5
private val WEB_URL_SCHEMES = setOf("http", "https")
private val SUPPORTED_STREAMING_DOMAINS = listOf("twitch.tv", "youtube.com", "youtu.be")
