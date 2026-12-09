package com.khmarigou.weekdish.core.print

import android.content.res.Resources
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.ui.formatIngredientEditableLine
import com.khmarigou.weekdish.core.ui.unitLabel
import com.khmarigou.weekdish.domain.print.PrintedIngredient
import com.khmarigou.weekdish.domain.print.RecipePrintContent
import java.util.Locale

/** The printed recipe as plain text, without its photo, to paste in a message or a note. */
object RecipePlainText {

    fun format(content: RecipePrintContent, res: Resources): String = buildString {
        appendLine(content.title)
        append(printedDetailsLine(content, res))
        if (content.ingredients.isNotEmpty()) {
            append("\n\n").appendLine(res.getString(R.string.recipe_detail_ingredients_section))
            append(content.ingredients.joinToString("\n") { "$BULLET ${printedIngredientLine(it, res)}" })
        }
        if (content.steps.isNotEmpty()) {
            append("\n\n").appendLine(res.getString(R.string.recipe_detail_steps_section))
            append(
                content.steps.withIndex().joinToString("\n") { (index, step) ->
                    "${stepMarker(index)} $step"
                }
            )
        }
    }

    /** Several recipes one after the other, set apart by a line, for one message. */
    fun formatAll(contents: List<RecipePrintContent>, res: Resources): String =
        contents.joinToString(separator = "\n\n$RECIPE_SEPARATOR\n\n") { format(it, res) }

    private const val RECIPE_SEPARATOR = "————————"
}

internal const val BULLET = "•"

/** "For 6 people · Prep: 20 min · Cook: 35 min", zero times left out. */
internal fun printedDetailsLine(content: RecipePrintContent, res: Resources): String = buildList {
    add(res.getQuantityString(R.plurals.recipe_print_servings, content.servings, content.servings))
    if (content.prepTimeMinutes > 0) {
        add(res.getString(R.string.recipe_detail_prep_time, content.prepTimeMinutes))
    }
    if (content.cookTimeMinutes > 0) {
        add(res.getString(R.string.recipe_detail_cook_time, content.cookTimeMinutes))
    }
}.joinToString("  ·  ")

internal fun printedIngredientLine(item: PrintedIngredient, res: Resources): String =
    formatIngredientEditableLine(
        quantity = item.quantity,
        unit = item.unit,
        unitLabel = res.unitLabel(item.unit, item.quantity),
        name = item.name,
        note = item.note
    )

internal fun stepMarker(index: Int): String = String.format(Locale.getDefault(), "%d.", index + 1)
