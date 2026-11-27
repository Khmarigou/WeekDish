package com.khmarigou.weekdish.feature.recipes.detail

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Recipe

data class ScaledIngredientUi(
    val name: String,
    val quantity: Double?,
    val unit: MeasurementUnit,
    val note: String?
)

data class RecipeDetailUiState(
    val isLoading: Boolean = true,
    val recipe: Recipe? = null,
    val desiredServings: Int = 4,
    val scaledIngredients: List<ScaledIngredientUi> = emptyList(),
    val showDeleteDialog: Boolean = false,
    val isDeleted: Boolean = false
)
