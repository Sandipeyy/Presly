/*
 * Copyright (C) 2022
 * Part of Presly.
 */

package com.sandip.presly.data.remote

import com.sandip.presly.data.rpc.Constants
import com.sandip.presly.domain.model.Game
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GamesResponse(
    @SerialName("label")
    val label: String,
    @SerialName("link")
    val link: String? = null,
    @SerialName("title")
    val title: String
)

fun GamesResponse.toGame(): Game {
    val normalizedLabel = label.trim().lowercase()

    val platform = when (normalizedLabel) {
        "nintendo", "nintendo-switch" -> Constants.NINTENDO
        "wii" -> Constants.WII_U
        "nintendo-3ds" -> Constants.NINTENDO_3DS
        "xbox", "xbox-one", "xbox-series-x", "xbox-series-s" -> Constants.XBOX
        "playstation-4", "ps4" -> "PlayStation 4"
        "playstation-5", "ps5" -> "PlayStation 5"
        else -> normalizedLabel
            .split('-', '_')
            .filter(String::isNotBlank)
            .joinToString(" ") { word ->
                word.replaceFirstChar { it.uppercase() }
            }
            .ifBlank { "Unknown platform" }
    }

    val platformIcon = when (normalizedLabel) {
        "nintendo", "nintendo-switch" -> Constants.NINTENDO_LINK
        "wii" -> Constants.WII_U_LINK
        "nintendo-3ds" -> Constants.N3DS_LINK
        "xbox", "xbox-one", "xbox-series-x", "xbox-series-s" -> Constants.XBOX_LINK
        else -> ""
    }

    return Game(
        platform = platform,
        small_image = platformIcon,
        large_image = link,
        game_title = title
    )
}
