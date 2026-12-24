package com.sandip.presly.data.remote

import com.sandip.presly.data.rpc.Constants
import org.junit.Assert.assertEquals
import org.junit.Test

class GamesResponseTest {

    @Test
    fun `known platform labels keep their existing names and icons`() {
        val cases = listOf(
            Triple("nintendo", Constants.NINTENDO, Constants.NINTENDO_LINK),
            Triple("wii", Constants.WII_U, Constants.WII_U_LINK),
            Triple("nintendo-3ds", Constants.NINTENDO_3DS, Constants.N3DS_LINK),
            Triple("xbox", Constants.XBOX, Constants.XBOX_LINK)
        )

        cases.forEach { (label, expectedPlatform, expectedIcon) ->
            val game = GamesResponse(label = label, title = "Example").toGame()
            assertEquals(expectedPlatform, game.platform)
            assertEquals(expectedIcon, game.small_image)
        }
    }

    @Test
    fun `new console labels map to Discord supported platform names`() {
        val cases = listOf(
            "nintendo-switch" to Constants.NINTENDO,
            "xbox-one" to Constants.XBOX,
            "xbox-series-x" to Constants.XBOX,
            "xbox-series-s" to Constants.XBOX,
            "playstation-4" to "PlayStation 4",
            "playstation-5" to "PlayStation 5"
        )

        cases.forEach { (label, expectedPlatform) ->
            val game = GamesResponse(label = label, title = "Example").toGame()
            assertEquals(expectedPlatform, game.platform)
        }
    }

    @Test
    fun `unknown platform does not become xbox`() {
        val game = GamesResponse(label = "playstation-5", title = "Example").toGame()

        assertEquals("PlayStation 5", game.platform)
        assertEquals("", game.small_image)
    }

    @Test
    fun `blank platform label uses a safe fallback`() {
        val game = GamesResponse(label = "  ", title = "Example").toGame()

        assertEquals("Unknown platform", game.platform)
        assertEquals("", game.small_image)
    }

    @Test
    fun `game artwork is preserved`() {
        val game = GamesResponse(
            label = "xbox",
            link = "https://example.com/cover.jpg",
            title = "Example"
        ).toGame()

        assertEquals("https://example.com/cover.jpg", game.large_image)
        assertEquals("Example", game.game_title)
    }
}
