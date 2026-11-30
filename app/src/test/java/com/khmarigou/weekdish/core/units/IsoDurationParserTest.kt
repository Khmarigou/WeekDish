package com.khmarigou.weekdish.core.units

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IsoDurationParserTest {

    @Test
    fun `parseMinutes handles minutes hours days and seconds`() {
        assertEquals(30, IsoDurationParser.parseMinutes("PT30M"))
        assertEquals(60, IsoDurationParser.parseMinutes("PT1H"))
        assertEquals(75, IsoDurationParser.parseMinutes("PT1H15M"))
        assertEquals(45, IsoDurationParser.parseMinutes("P0DT45M"))
        assertEquals(2, IsoDurationParser.parseMinutes("PT1M40S"))
    }

    @Test
    fun `parseMinutes returns null for blank zero or invalid strings`() {
        assertNull(IsoDurationParser.parseMinutes(null))
        assertNull(IsoDurationParser.parseMinutes(""))
        assertNull(IsoDurationParser.parseMinutes("PT0M"))
        assertNull(IsoDurationParser.parseMinutes("30 min"))
    }
}
