package com.khmarigou.weekdish.core.selection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DragSelectionTest {

    private val ids = listOf(10L, 20L, 30L, 40L, 50L)

    @Test
    fun `dragging selects every item between the start and the finger, both ways`() {
        assertEquals(setOf(20L), DragSelection.select(ids, 20L, 20L, emptySet()))
        assertEquals(setOf(20L, 30L, 40L), DragSelection.select(ids, 20L, 40L, emptySet()))
        assertEquals(setOf(20L, 30L, 40L), DragSelection.select(ids, 40L, 20L, emptySet()))
    }

    @Test
    fun `items selected before the gesture stay selected when dragging back over them`() {
        val before = setOf(30L, 50L)
        assertEquals(setOf(20L, 30L, 40L, 50L), DragSelection.select(ids, 20L, 40L, before))
        assertEquals(setOf(20L, 30L, 50L), DragSelection.select(ids, 20L, 20L, before))
    }

    @Test
    fun `an item gone from the list leaves the selection as it was`() {
        assertEquals(setOf(30L), DragSelection.select(ids, 99L, 20L, setOf(30L)))
        assertEquals(setOf(30L), DragSelection.select(ids, 20L, 99L, setOf(30L)))
    }

    @Test
    fun `the list scrolls faster closer to an edge and not at all in the middle`() {
        assertEquals(0f, DragSelection.autoScrollFraction(y = 500f, height = 1000f, edge = 100f), 0f)
        assertEquals(-0.5f, DragSelection.autoScrollFraction(y = 50f, height = 1000f, edge = 100f), 0.001f)
        assertEquals(0.5f, DragSelection.autoScrollFraction(y = 950f, height = 1000f, edge = 100f), 0.001f)
        assertEquals(1f, DragSelection.autoScrollFraction(y = 1500f, height = 1000f, edge = 100f), 0f)
        assertEquals(-1f, DragSelection.autoScrollFraction(y = -200f, height = 1000f, edge = 100f), 0f)
    }

    @Test
    fun `distance is zero inside the bounds and grows outside`() {
        val bounds = SelectableBounds(id = 1L, left = 10f, top = 10f, right = 20f, bottom = 20f)
        assertTrue(bounds.contains(15f, 15f))
        assertFalse(bounds.contains(15f, 21f))
        assertEquals(0f, bounds.squaredDistanceTo(15f, 15f), 0f)
        assertEquals(25f, bounds.squaredDistanceTo(23f, 24f), 0.001f)
    }
}
