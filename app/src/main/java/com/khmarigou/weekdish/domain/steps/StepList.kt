package com.khmarigou.weekdish.domain.steps

/** One step card of the recipe form. [key] follows the card while steps are split, merged or added. */
data class StepDraft(val key: Long, val text: String)

/** Card to focus, with the cursor at [cursor] in its text. */
data class StepFocus(val key: Long, val cursor: Int)

/** Steps after an edit, and the card that must take the focus, if it moves. */
data class StepEdit(val steps: List<StepDraft>, val focus: StepFocus? = null)

/**
 * Editing of the step cards: a line break splits a card, so that each line typed or pasted becomes a step,
 * and erasing at the start of a card joins it to the previous one. The form always shows one card at least.
 */
object StepList {

    private val lineBreak = Regex("\r\n|\r|\n")

    /** One card per non-blank line, or a single empty card. */
    fun fromLines(lines: List<String>): List<StepDraft> {
        val texts = lines.flatMap { it.split(lineBreak) }.map { it.trim() }.filter { it.isNotEmpty() }
        if (texts.isEmpty()) return listOf(StepDraft(key = 1L, text = ""))
        return texts.mapIndexed { index, text -> StepDraft(key = index + 1L, text = text) }
    }

    /**
     * New [text] of the card [key], with the cursor at [cursor]. Each line break starts a new card: the text
     * after the cursor follows it there. Blank lines of a paste are dropped, and a line break in an empty
     * card does nothing.
     */
    fun changeText(steps: List<StepDraft>, key: Long, text: String, cursor: Int): StepEdit {
        val index = steps.indexOfFirst { it.key == key }
        if (index < 0) return StepEdit(steps)
        val pieces = splitLines(text)
        if (pieces.size == 1) return StepEdit(steps.replaceAt(index, steps[index].copy(text = text)))
        if (pieces.all { it.text.isBlank() }) {
            return StepEdit(steps.replaceAt(index, steps[index].copy(text = "")), StepFocus(key, 0))
        }

        val cursorPiece = pieces.indexOfFirst { cursor <= it.end }.takeIf { it >= 0 } ?: pieces.lastIndex
        var nextKey = nextKey(steps)
        var focus = StepFocus(key, 0)
        val cards = pieces.withIndex()
            .filter { (i, piece) -> i == 0 || i == cursorPiece || piece.text.isNotBlank() }
            .map { (i, piece) ->
                val card = if (i == 0) StepDraft(key, piece.text) else StepDraft(nextKey++, piece.text)
                if (i == cursorPiece) focus = StepFocus(card.key, (cursor - piece.start).coerceIn(0, piece.text.length))
                card
            }
        return StepEdit(steps.subList(0, index) + cards + steps.subList(index + 1, steps.size), focus)
    }

    /** Erasing at the start of card [key] joins its text to the end of the previous card. */
    fun mergeIntoPrevious(steps: List<StepDraft>, key: Long): StepEdit {
        val index = steps.indexOfFirst { it.key == key }
        if (index <= 0) return StepEdit(steps)
        val previous = steps[index - 1]
        val merged = previous.copy(text = previous.text + steps[index].text)
        val result = steps.replaceAt(index - 1, merged).filterIndexed { i, _ -> i != index }
        return StepEdit(result, StepFocus(previous.key, previous.text.length))
    }

    /** Focuses the last card if it is still empty, or adds an empty card after it. */
    fun add(steps: List<StepDraft>): StepEdit {
        val last = steps.lastOrNull()
        if (last != null && last.text.isBlank()) return StepEdit(steps, StepFocus(last.key, last.text.length))
        val card = StepDraft(nextKey(steps), "")
        return StepEdit(steps + card, StepFocus(card.key, 0))
    }

    /** Moves the card [key] to [toIndex], the others closing up behind it. */
    fun move(steps: List<StepDraft>, key: Long, toIndex: Int): List<StepDraft> {
        val index = steps.indexOfFirst { it.key == key }
        if (index < 0) return steps
        val target = toIndex.coerceIn(0, steps.lastIndex)
        if (target == index) return steps
        return steps.toMutableList().apply { add(target, removeAt(index)) }
    }

    private fun nextKey(steps: List<StepDraft>): Long = (steps.maxOfOrNull { it.key } ?: 0L) + 1L

    private data class Piece(val text: String, val start: Int, val end: Int)

    /** Lines of [text], with where each one starts and ends in it. */
    private fun splitLines(text: String): List<Piece> {
        val pieces = mutableListOf<Piece>()
        var start = 0
        lineBreak.findAll(text).forEach { match ->
            pieces += Piece(text.substring(start, match.range.first), start, match.range.first)
            start = match.range.last + 1
        }
        pieces += Piece(text.substring(start), start, text.length)
        return pieces
    }

    private fun List<StepDraft>.replaceAt(index: Int, step: StepDraft): List<StepDraft> =
        mapIndexed { i, current -> if (i == index) step else current }
}
