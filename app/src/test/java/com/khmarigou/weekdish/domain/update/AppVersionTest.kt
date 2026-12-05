package com.khmarigou.weekdish.domain.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionTest {

    private fun version(text: String) = requireNotNull(AppVersion.parse(text)) { text }

    @Test
    fun `parts are compared as numbers`() {
        assertTrue(version("1.10") > version("1.9"))
        assertTrue(version("2.0.0") > version("1.99.99"))
        assertTrue(version("1.2.1") < version("1.3"))
    }

    @Test
    fun `tag prefix, build suffix and missing parts are ignored`() {
        assertEquals(version("1.2.1"), version("v1.2.1"))
        assertEquals(version("1.2.1"), version("1.2.1-debug"))
        assertEquals(version("1.2"), version("1.2.0"))
    }

    @Test
    fun `text that is not a version is refused`() {
        assertNull(AppVersion.parse(""))
        assertNull(AppVersion.parse("latest"))
        assertNull(AppVersion.parse("1..2"))
    }
}
