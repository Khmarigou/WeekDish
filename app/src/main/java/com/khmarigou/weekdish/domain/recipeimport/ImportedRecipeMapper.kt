package com.khmarigou.weekdish.domain.recipeimport

import com.khmarigou.weekdish.core.units.IngredientParser
import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeIngredient
import com.khmarigou.weekdish.domain.model.RecipeStep

/**
 * Turns a draft into a recipe to save, the way the recipe form does: ingredient lines are parsed, blank
 * steps dropped. Used by the form and by imports saved without a preview (several files received at once).
 */
fun ImportedRecipeDraft.toRecipe(id: Long = 0L): Recipe = Recipe(
    id = id,
    title = title.trim(),
    description = description.trim(),
    baseServings = baseServings.coerceAtLeast(1),
    prepTimeMinutes = prepTimeMinutes.coerceAtLeast(0),
    cookTimeMinutes = cookTimeMinutes.coerceAtLeast(0),
    tags = tags,
    ingredients = IngredientParser.parseLines(rawIngredientLines.joinToString("\n")).map { parsed ->
        RecipeIngredient(
            ingredient = Ingredient(name = parsed.name, defaultUnit = parsed.unit),
            quantity = parsed.quantity,
            unit = parsed.unit,
            note = parsed.note
        )
    },
    steps = steps.asSequence()
        .flatMap { it.lineSequence() }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapIndexed { index, instruction -> RecipeStep(position = index + 1, instruction = instruction) }
        .toList(),
    imageUri = imageUri,
    sourceUrl = sourceUrl
)
