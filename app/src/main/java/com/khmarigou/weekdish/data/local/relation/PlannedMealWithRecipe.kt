package com.khmarigou.weekdish.data.local.relation

import androidx.room.Embedded
import com.khmarigou.weekdish.data.local.entity.PlannedMealEntity

data class PlannedMealWithRecipe(
    @Embedded val meal: PlannedMealEntity,
    val recipeTitle: String,
    val recipeImageUri: String?
)
