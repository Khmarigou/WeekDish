package com.khmarigou.weekdish.domain.print

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.core.units.UnitConverter
import com.khmarigou.weekdish.domain.model.Recipe

data class PrintedIngredient(
    val quantity: Double?,
    val unit: MeasurementUnit,
    val name: String,
    val note: String?
)

/** What goes on a printed recipe page, with quantities already scaled to [servings]. */
data class RecipePrintContent(
    val title: String,
    val servings: Int,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val ingredients: List<PrintedIngredient>,
    val steps: List<String>,
    val imageUri: String?
) {
    companion object {
        fun from(recipe: Recipe, servings: Int): RecipePrintContent {
            val target = servings.coerceAtLeast(1)
            return RecipePrintContent(
                title = recipe.title,
                servings = target,
                prepTimeMinutes = recipe.prepTimeMinutes.coerceAtLeast(0),
                cookTimeMinutes = recipe.cookTimeMinutes.coerceAtLeast(0),
                ingredients = recipe.ingredients.map { item ->
                    val scaled = UnitConverter.scale(
                        quantity = item.quantity,
                        unit = item.unit,
                        baseServings = recipe.baseServings,
                        targetServings = target
                    )
                    PrintedIngredient(
                        quantity = scaled.quantity,
                        unit = scaled.unit,
                        name = item.ingredient.name,
                        note = item.note?.takeIf { it.isNotBlank() }
                    )
                },
                steps = recipe.steps.sortedBy { it.position }.map { it.instruction.trim() }.filter { it.isNotEmpty() },
                imageUri = recipe.imageUri
            )
        }
    }
}
