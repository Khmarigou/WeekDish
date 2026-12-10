package com.khmarigou.weekdish.domain.model

import com.khmarigou.weekdish.core.units.MeasurementUnit

data class RecipeIngredient(
    val id: Long = 0L,
    val ingredient: Ingredient,
    val quantity: Double?,
    val unit: MeasurementUnit,
    val note: String? = null
)

data class RecipeStep(
    val id: Long = 0L,
    val position: Int,
    val instruction: String,
    val imageUri: String? = null
)

data class Recipe(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val baseServings: Int = 4,
    val prepTimeMinutes: Int = 0,
    val cookTimeMinutes: Int = 0,
    val tags: List<String> = emptyList(),
    val ingredients: List<RecipeIngredient> = emptyList(),
    val steps: List<RecipeStep> = emptyList(),
    val imageUri: String? = null,
    val sourceUrl: String? = null
) {
    val totalTimeMinutes: Int
        get() = prepTimeMinutes + cookTimeMinutes

    /** Every image of the recipe: its own photo, then those of its steps. */
    val imageUris: List<String>
        get() = listOfNotNull(imageUri) + steps.mapNotNull { it.imageUri }
}
