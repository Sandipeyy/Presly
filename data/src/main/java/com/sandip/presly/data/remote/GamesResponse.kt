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
        "wii" -> "Nintendo Wii"
        "wii-u" -> Constants.WII_U
        "nintendo-3ds" -> Constants.NINTENDO_3DS
        "nintendo-ds" -> "Nintendo DS"
        "gamecube" -> "Nintendo GameCube"
        "game-boy-advance" -> "Game Boy Advance"
        "xbox", "xbox-one", "xbox-series-x", "xbox-series-s" -> Constants.XBOX
        "xbox-360" -> "Xbox 360"
        "playstation-2" -> "PlayStation 2"
        "playstation-3" -> "PlayStation 3"
        "playstation-4", "ps4" -> "PlayStation 4"
        "playstation-5", "ps5" -> "PlayStation 5"
        "psp" -> "PlayStation Portable"
        "playstation-vita" -> "PlayStation Vita"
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
        "wii-u" -> Constants.WII_U_LINK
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
