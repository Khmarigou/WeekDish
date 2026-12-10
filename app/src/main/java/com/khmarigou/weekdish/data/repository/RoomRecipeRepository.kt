package com.khmarigou.weekdish.data.repository

import androidx.room.withTransaction
import com.khmarigou.weekdish.data.local.WeekDishDatabase
import com.khmarigou.weekdish.data.local.dao.IngredientDao
import com.khmarigou.weekdish.data.local.dao.RecipeDao
import com.khmarigou.weekdish.data.local.entity.RecipeIngredientEntity
import com.khmarigou.weekdish.data.local.entity.RecipeStepEntity
import com.khmarigou.weekdish.data.local.entity.RecipeTagEntity
import com.khmarigou.weekdish.data.local.mapper.toDomain
import com.khmarigou.weekdish.data.local.mapper.toEntity
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomRecipeRepository(
    private val database: WeekDishDatabase,
    private val recipeDao: RecipeDao,
    private val ingredientDao: IngredientDao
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
                    val ingredientId = ingredientDao.resolveOrInsert(item.ingredient)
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
                .filter { it.instruction.isNotBlank() || it.imageUri != null }
                .mapIndexed { index, step ->
                    RecipeStepEntity(
                        recipeId = recipeId,
                        position = index + 1,
                        instruction = step.instruction.trim(),
                        imageUri = step.imageUri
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

    override suspend fun deleteRecipes(recipeIds: Collection<Long>) {
        if (recipeIds.isEmpty()) return
        // Chunked to stay under SQLite's limit on query parameters on older devices.
        database.withTransaction {
            recipeIds.distinct().chunked(MAX_QUERY_PARAMETERS).forEach { recipeDao.deleteRecipesByIds(it) }
        }
    }

    private companion object {
        const val MAX_QUERY_PARAMETERS = 900
    }
}
