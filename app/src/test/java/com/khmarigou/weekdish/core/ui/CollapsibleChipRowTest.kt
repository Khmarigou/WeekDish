package com.khmarigou.weekdish.core.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class CollapsibleChipRowTest {

    private fun visible(chips: List<Int>, maxWidth: Int = 100) =
        visibleChipCount(chips, toggleWidth = 30, trailingWidth = 10, maxWidth = maxWidth, spacing = 5, maxLines = 2)

    @Test
    fun `items wrap when the line is full, spacing included`() {
        assertEquals(listOf(listOf(0, 1), listOf(2)), wrapLines(listOf(45, 50, 10), maxWidth = 100, spacing = 5))
        assertEquals(listOf(listOf(0), listOf(1, 2)), wrapLines(listOf(46, 50, 10), maxWidth = 100, spacing = 5))
    }

    @Test
    fun `every chip shows when they fit with the add chip alone`() {
        assertEquals(0, visible(emptyList()))
        assertEquals(3, visible(listOf(45, 50, 85)))
    }

    @Test
    fun `chips make room for the toggle as soon as one is left out`() {
        // 45 + 50 on the first line, then 50 + toggle + add on the second.
        assertEquals(3, visible(listOf(45, 50, 50, 50)))
        assertEquals(2, visible(listOf(45, 50, 51, 50)))
    }

    @Test
    fun `the toggle and the add chip stay on the same line`() {
        // The toggle alone would fit after 60, but not followed by the add chip.
        assertEquals(1, visible(listOf(100, 60, 60)))
    }

    @Test
    fun `chips as wide as the screen still leave room for the toggle`() {
        assertEquals(1, visible(listOf(100, 100, 100)))
    }
}
