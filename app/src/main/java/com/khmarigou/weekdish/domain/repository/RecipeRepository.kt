package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.domain.model.Recipe
import kotlinx.coroutines.flow.Flow

interface RecipeRepository {
    fun observeRecipes(): Flow<List<Recipe>>
    fun observeAllTags(): Flow<List<String>>
    fun observeRecipe(recipeId: Long): Flow<Recipe?>
    suspend fun saveRecipe(recipe: Recipe): Long
    suspend fun deleteRecipe(recipeId: Long)
}
