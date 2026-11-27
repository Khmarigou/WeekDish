package com.khmarigou.weekdish.data.repository

import androidx.room.withTransaction
import com.khmarigou.weekdish.data.local.WeekDishDatabase
import com.khmarigou.weekdish.data.local.dao.RecipeDao
import com.khmarigou.weekdish.data.local.entity.IngredientEntity
import com.khmarigou.weekdish.data.local.entity.RecipeIngredientEntity
import com.khmarigou.weekdish.data.local.entity.RecipeStepEntity
import com.khmarigou.weekdish.data.local.entity.RecipeTagEntity
import com.khmarigou.weekdish.data.local.mapper.toDomain
import com.khmarigou.weekdish.data.local.mapper.toEntity
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.normalizeIngredientName
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomRecipeRepository(
    private val database: WeekDishDatabase,
    private val recipeDao: RecipeDao
) : RecipeRepository {

    override fun observeRecipes(): Flow<List<Recipe>> =
        recipeDao.observeAllRecipesWithDetails().map { list ->
            list.map { it.toDomain() }
        }

    override fun observeAllTags(): Flow<List<String>> =
        recipeDao.observeAllTags()

    override fun observeRecipe(recipeId: Long): Flow<Recipe?> =
        recipeDao.observeRecipeWithDetails(recipeId).map { it?.toDomain() }

    override suspend fun saveRecipe(recipe: Recipe): Long {
        return database.withTransaction {
            val entity = recipe.toEntity()
            val recipeId = if (entity.id == 0L) {
                recipeDao.insertRecipe(entity)
            } else {
                recipeDao.updateRecipe(entity)
                recipeDao.deleteRecipeIngredients(entity.id)
                recipeDao.deleteRecipeSteps(entity.id)
                recipeDao.deleteRecipeTags(entity.id)
                entity.id
            }

            val ingredientEntities = recipe.ingredients
                .filter { it.ingredient.name.isNotBlank() }
                .mapIndexed { index, item ->
                    val ingredientId = resolveOrInsertIngredient(item.ingredient)
                    RecipeIngredientEntity(
                        recipeId = recipeId,
                        ingredientId = ingredientId,
                        quantity = item.quantity,
                        unit = item.unit,
                        note = item.note?.trim()?.takeIf { it.isNotEmpty() },
                        position = index
                    )
                }
            if (ingredientEntities.isNotEmpty()) {
                recipeDao.insertRecipeIngredients(ingredientEntities)
            }

            val stepEntities = recipe.steps
                .filter { it.instruction.isNotBlank() }
                .mapIndexed { index, step ->
                    RecipeStepEntity(
                        recipeId = recipeId,
                        position = index + 1,
                        instruction = step.instruction.trim()
                    )
                }
            if (stepEntities.isNotEmpty()) {
                recipeDao.insertRecipeSteps(stepEntities)
            }

            val tagEntities = recipe.tags
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .map { tag ->
                    RecipeTagEntity(recipeId = recipeId, tag = tag)
                }
            if (tagEntities.isNotEmpty()) {
                recipeDao.insertRecipeTags(tagEntities)
            }

            recipeId
        }
    }

    override suspend fun deleteRecipe(recipeId: Long) {
        recipeDao.deleteRecipeById(recipeId)
    }

    private suspend fun resolveOrInsertIngredient(ingredient: Ingredient): Long {
        val displayName = ingredient.name.trim()
        val normalized = normalizeIngredientName(displayName)
        val existing = recipeDao.findIngredientByNormalizedName(normalized)
        if (existing != null) {
            return existing.id
        }
        return recipeDao.insertIngredient(
            IngredientEntity(
                name = displayName,
                normalizedName = normalized,
                defaultUnit = ingredient.defaultUnit
            )
        )
    }
}
