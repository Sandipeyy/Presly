package com.sandip.presly.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionTest {

    @Test
    fun `compares patch components numerically`() {
        assertTrue(Version("1.2.10") > Version("1.2.9"))
        assertTrue(Version("1.10.0") > Version("1.9.99"))
        assertFalse(Version("2.0.0") < Version("1.99.99"))
    }

    @Test
    fun `treats missing components as zero`() {
        assertEquals(0, Version("1.2").compareTo(Version("1.2.0")))
        assertEquals(0, Version("1").compareTo(Version("1.0.0")))
    }

    @Test
    fun `accepts a leading v and ignores release metadata`() {
        assertEquals(0, Version("v2.4.1").compareTo(Version("2.4.1")))
        assertEquals(0, Version("2.4.1+build.12").compareTo(Version("2.4.1")))
        assertEquals(0, Version("2.4.1-rc.1").compareTo(Version("2.4.1")))
    }

    @Test
    fun `detects updates only when the candidate is newer`() {
        assertTrue(Version("1.1.0").whetherNeedUpdate(Version("1.0.9")))
        assertFalse(Version("1.0.9").whetherNeedUpdate(Version("1.1.0")))
        assertFalse(Version("1.1").whetherNeedUpdate(Version("1.1.0")))
    }

    @Test
    fun `handles null and blank versions safely`() {
        assertEquals(0, Version(null).compareTo(Version("0.0")))
        assertEquals(0, Version("   ").compareTo(Version("0.0")))
    }
}
