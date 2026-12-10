package com.khmarigou.weekdish.domain.steps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StepListTest {

    private val steps = listOf(StepDraft(1, "Préchauffer le four."), StepDraft(2, "Mélanger."))

    @Test
    fun `lines become one card each, blank lines dropped`() {
        assertEquals(
            listOf(StepDraft(1, "Couper."), StepDraft(2, "Cuire."), StepDraft(3, "Servir.")),
            StepList.fromLines(listOf(" Couper. ", "", "Cuire.\r\nServir."))
        )
    }

    @Test
    fun `no steps give one empty card`() {
        assertEquals(listOf(StepDraft(1, "")), StepList.fromLines(emptyList()))
        assertEquals(listOf(StepDraft(1, "")), StepList.fromLines(listOf("  ")))
    }

    @Test
    fun `typing without a line break only changes the card`() {
        val edit = StepList.changeText(steps, key = 2, text = "Mélanger bien.", cursor = 14)
        assertEquals(listOf(steps[0], StepDraft(2, "Mélanger bien.")), edit.steps)
        assertNull(edit.focus)
    }

    @Test
    fun `enter at the end adds an empty card after it and moves there`() {
        val edit = StepList.changeText(steps, key = 1, text = "Préchauffer le four.\n", cursor = 21)
        assertEquals(
            listOf(StepDraft(1, "Préchauffer le four."), StepDraft(3, ""), StepDraft(2, "Mélanger.")),
            edit.steps
        )
        assertEquals(StepFocus(3, 0), edit.focus)
    }

    @Test
    fun `enter in the middle sends the end of the text to the new card`() {
        val edit = StepList.changeText(steps, key = 2, text = "Mél\nanger.", cursor = 4)
        assertEquals(listOf(steps[0], StepDraft(2, "Mél"), StepDraft(3, "anger.")), edit.steps)
        assertEquals(StepFocus(3, 0), edit.focus)
    }

    @Test
    fun `enter at the start leaves an empty card above`() {
        val edit = StepList.changeText(steps, key = 1, text = "\nPréchauffer le four.", cursor = 1)
        assertEquals(listOf(StepDraft(1, ""), StepDraft(3, "Préchauffer le four."), steps[1]), edit.steps)
        assertEquals(StepFocus(3, 0), edit.focus)
    }

    @Test
    fun `enter in an empty card does nothing`() {
        val edit = StepList.changeText(listOf(StepDraft(4, "")), key = 4, text = "\n", cursor = 1)
        assertEquals(listOf(StepDraft(4, "")), edit.steps)
        assertEquals(StepFocus(4, 0), edit.focus)
    }

    @Test
    fun `a pasted text makes one card per line, the cursor stays after the paste`() {
        val edit = StepList.changeText(
            listOf(StepDraft(1, "")),
            key = 1,
            text = "Couper.\n\nCuire.\r\nServir.",
            cursor = 24
        )
        assertEquals(listOf(StepDraft(1, "Couper."), StepDraft(2, "Cuire."), StepDraft(3, "Servir.")), edit.steps)
        assertEquals(StepFocus(3, 7), edit.focus)
    }

    @Test
    fun `erasing at the start joins the card to the previous one`() {
        val edit = StepList.mergeIntoPrevious(steps, key = 2)
        assertEquals(listOf(StepDraft(1, "Préchauffer le four.Mélanger.")), edit.steps)
        assertEquals(StepFocus(1, 20), edit.focus)
    }

    @Test
    fun `erasing at the start of the first card does nothing`() {
        val edit = StepList.mergeIntoPrevious(steps, key = 1)
        assertEquals(steps, edit.steps)
        assertNull(edit.focus)
    }

    @Test
    fun `adding a step appends an empty card, or focuses the empty last one`() {
        val added = StepList.add(steps)
        assertEquals(steps + StepDraft(3, ""), added.steps)
        assertEquals(StepFocus(3, 0), added.focus)

        val again = StepList.add(added.steps)
        assertEquals(added.steps, again.steps)
        assertEquals(StepFocus(3, 0), again.focus)
    }

    @Test
    fun `moving a card puts it at the new place, the others close up`() {
        val three = steps + StepDraft(3, "Cuire.")
        assertEquals(listOf(three[1], three[2], three[0]), StepList.move(three, key = 1, toIndex = 2))
        assertEquals(listOf(three[2], three[0], three[1]), StepList.move(three, key = 3, toIndex = 0))
        assertEquals(three, StepList.move(three, key = 2, toIndex = 1))
        assertEquals(listOf(three[0], three[2], three[1]), StepList.move(three, key = 2, toIndex = 9))
        assertEquals(three, StepList.move(three, key = 7, toIndex = 0))
    }
}
