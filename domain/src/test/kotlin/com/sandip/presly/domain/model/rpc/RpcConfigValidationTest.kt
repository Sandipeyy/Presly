package com.sandip.presly.domain.model.rpc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class RpcConfigValidationTest {

    @Test
    fun `rejects a blank activity name`() {
        assertNull(RpcConfig(name = "   ").validatedForPresence())
    }

    @Test
    fun `trims and limits activity text`() {
        val result = RpcConfig(
            name = "  " + "n".repeat(140) + "  ",
            details = "  " + "d".repeat(140) + "  ",
            state = " state ",
            platform = " android ",
            largeText = " large ",
            smallText = " small "
        ).validatedForPresence()

        assertNotNull(result)
        assertEquals(128, result!!.name.length)
        assertEquals(128, result.details.length)
        assertEquals("state", result.state)
        assertEquals("android", result.platform)
        assertEquals("large", result.largeText)
        assertEquals("small", result.smallText)
    }

    @Test
    fun `normalizes status and activity type with safe defaults`() {
        val valid = RpcConfig(name = "Game", status = " DND ", type = "5")
            .validatedForPresence()
        val invalid = RpcConfig(name = "Game", status = "busy", type = "9")
            .validatedForPresence()

        assertEquals("dnd", valid?.status)
        assertEquals("5", valid?.type)
        assertEquals("online", invalid?.status)
        assertEquals("0", invalid?.type)
    }

    @Test
    fun `keeps only positive timestamps`() {
        val result = RpcConfig(
            name = "Game",
            timestampsStart = "123",
            timestampsStop = "-1"
        ).validatedForPresence()

        assertEquals("123", result?.timestampsStart)
        assertEquals("", result?.timestampsStop)
    }

    @Test
    fun `keeps party values only when both are positive and ordered`() {
        val valid = RpcConfig(
            name = "Game",
            partyCurrentSize = "2",
            partyMaxSize = "5"
        ).validatedForPresence()
        val invalid = RpcConfig(
            name = "Game",
            partyCurrentSize = "6",
            partyMaxSize = "5"
        ).validatedForPresence()

        assertEquals("2", valid?.partyCurrentSize)
        assertEquals("5", valid?.partyMaxSize)
        assertEquals("", invalid?.partyCurrentSize)
        assertEquals("", invalid?.partyMaxSize)
    }

    @Test
    fun `keeps button links only for valid web URLs with labels`() {
        val result = RpcConfig(
            name = "Game",
            button1 = "  Visit  ",
            button1link = " https://example.com/path ",
            button2 = " ",
            button2link = "https://example.com"
        ).validatedForPresence()

        assertEquals("Visit", result?.button1)
        assertEquals("https://example.com/path", result?.button1link)
        assertEquals("", result?.button2link)

        val unsafe = RpcConfig(
            name = "Game",
            button1 = "Open",
            button1link = "javascript:alert(1)"
        ).validatedForPresence()
        assertEquals("", unsafe?.button1link)
    }

    @Test
    fun `limits button labels`() {
        val result = RpcConfig(
            name = "Game",
            button1 = "x".repeat(40)
        ).validatedForPresence()

        assertEquals(32, result?.button1?.length)
    }

    @Test
    fun `accepts supported streaming hosts and rejects lookalikes`() {
        val twitch = RpcConfig(name = "Stream", url = "https://www.twitch.tv/channel")
            .validatedForPresence()
        val youtube = RpcConfig(name = "Stream", url = "https://youtu.be/abc")
            .validatedForPresence()
        val lookalike = RpcConfig(name = "Stream", url = "https://twitch.tv.evil.example/channel")
            .validatedForPresence()
        val unsupported = RpcConfig(name = "Stream", url = "https://example.com/live")
            .validatedForPresence()

        assertEquals("https://www.twitch.tv/channel", twitch?.url)
        assertEquals("https://youtu.be/abc", youtube?.url)
        assertEquals("", lookalike?.url)
        assertEquals("", unsupported?.url)
    }

    @Test
    fun `rejects malformed and non web button urls`() {
        val result = RpcConfig(
            name = "Game",
            button1 = "Open",
            button1link = "not a url",
            button2 = "Open",
            button2link = "file:///tmp/test"
        ).validatedForPresence()

        assertEquals("", result?.button1link)
        assertEquals("", result?.button2link)
    }
}
