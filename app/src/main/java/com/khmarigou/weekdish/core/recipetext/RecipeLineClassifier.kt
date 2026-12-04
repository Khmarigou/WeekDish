package com.khmarigou.weekdish.core.recipetext

import com.khmarigou.weekdish.core.units.IngredientParser
import com.khmarigou.weekdish.core.units.MeasurementUnit

/**
 * How much a line looks like an ingredient or like a step. [strongIngredient] is set by a clue that a
 * sentence of description never has: a quantity, a unit or a known ingredient name.
 */
internal data class LineEvidence(
    val ingredientScore: Int,
    val stepScore: Int,
    val strongIngredient: Boolean,
    /** A quantity or a unit is written: a dish name ("Poulet au curry") never has one. */
    val quantified: Boolean,
    val startsLikeStep: Boolean
) {
    val balance: Int get() = ingredientScore - stepScore
}

internal object RecipeLineClassifier {

    private val leadingQuantityRegex = Regex("^(?:\\d|[½¼¾⅓⅔])")
    private val durationOrTemperatureRegex = Regex(
        "\\d+\\s*(?:min(?:utes?)?|mn|h\\b|heures?|hours?|secondes?|seconds?|°|degr[ée]s?|degrees?|th\\.?\\s*\\d)",
        RegexOption.IGNORE_CASE
    )
    private val sentenceEndRegex = Regex("[.!?…]\\s*\\)?$")

    fun evaluate(line: CleanLine, knownIngredients: Set<String>): LineEvidence {
        val text = line.text
        val words = text.split(' ').count { it.isNotBlank() }
        val parsed = IngredientParser.parseLine(text)
        val hasUnit = parsed != null && parsed.unit != MeasurementUnit.NONE && parsed.unit != MeasurementUnit.PIECE
        val leadingQuantity = leadingQuantityRegex.containsMatchIn(text)
        val trailingQuantity = !leadingQuantity && parsed?.quantity != null
        val known = parsed != null && RecipeTextLexicon.isKnownIngredient(parsed.name, knownIngredients)
        val quantityWord = RecipeTextLexicon.startsWithQuantityWord(text)
        val stepStart = RecipeTextLexicon.startsLikeStep(text)

        var ingredient = 0
        var step = 0
        if (leadingQuantity) ingredient += 3
        if (trailingQuantity) ingredient += 3
        if (hasUnit) ingredient += 2
        if (known) ingredient += 2
        if (quantityWord) ingredient += 2
        when {
            words <= 6 -> ingredient += 1
            words > 12 -> step += 2
            else -> step += 1
        }
        if (stepStart) step += 4
        if (line.numbered) step += 2
        if (sentenceEndRegex.containsMatchIn(text)) step += 1
        if (durationOrTemperatureRegex.containsMatchIn(text) && !leadingQuantity) step += 2

        val quantified = leadingQuantity || trailingQuantity || hasUnit || quantityWord
        val strong = !stepStart && (quantified || known)
        return LineEvidence(ingredient, step, strong, quantified, stepStart)
    }

    /**
     * Ingredients come before steps: returns how many of the [balances] (ingredient score minus step
     * score, in reading order) belong to the ingredients so that the fewest lines go against their clues.
     */
    fun bestCut(balances: List<Int>): Int {
        var running = -balances.sum()
        var best = running
        var cut = 0
        balances.forEachIndexed { index, balance ->
            running += 2 * balance
            if (running > best) {
                best = running
                cut = index + 1
            }
        }
        return cut
    }
}
