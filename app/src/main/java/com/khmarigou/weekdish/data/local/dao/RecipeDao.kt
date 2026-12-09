package com.khmarigou.weekdish.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.khmarigou.weekdish.data.local.entity.RecipeEntity
import com.khmarigou.weekdish.data.local.entity.RecipeIngredientEntity
import com.khmarigou.weekdish.data.local.entity.RecipeStepEntity
import com.khmarigou.weekdish.data.local.entity.RecipeTagEntity
import com.khmarigou.weekdish.data.local.relation.RecipeWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
    @Transaction
    @Query("SELECT * FROM recipes ORDER BY title COLLATE NOCASE ASC")
    fun observeAllRecipesWithDetails(): Flow<List<RecipeWithDetails>>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :recipeId LIMIT 1")
    fun observeRecipeWithDetails(recipeId: Long): Flow<RecipeWithDetails?>

    @Query("SELECT DISTINCT tag FROM recipe_tags ORDER BY tag COLLATE NOCASE ASC")
    fun observeAllTags(): Flow<List<String>>

    @Query("SELECT * FROM recipe_tags")
    fun observeRecipeTags(): Flow<List<RecipeTagEntity>>

    @Query("SELECT DISTINCT tag FROM recipe_tags")
    suspend fun distinctTags(): List<String>

    @Query("DELETE FROM recipe_tags WHERE tag = :tag")
    suspend fun deleteTag(tag: String)

    /** A recipe that already carries [to] keeps a single row. */
    @Query("UPDATE OR REPLACE recipe_tags SET tag = :to WHERE tag = :from")
    suspend fun renameTag(from: String, to: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRecipe(recipe: RecipeEntity): Long

    @Update
    suspend fun updateRecipe(recipe: RecipeEntity)

    @Query("DELETE FROM recipes WHERE id = :recipeId")
    suspend fun deleteRecipeById(recipeId: Long)

    @Query("DELETE FROM recipes WHERE id IN (:recipeIds)")
    suspend fun deleteRecipesByIds(recipeIds: List<Long>)

    @Insert
    suspend fun insertRecipeIngredients(ingredients: List<RecipeIngredientEntity>)

    @Query("DELETE FROM recipe_ingredients WHERE recipeId = :recipeId")
    suspend fun deleteRecipeIngredients(recipeId: Long)

    @Insert
    suspend fun insertRecipeSteps(steps: List<RecipeStepEntity>)

    @Query("DELETE FROM recipe_steps WHERE recipeId = :recipeId")
    suspend fun deleteRecipeSteps(recipeId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRecipeTags(tags: List<RecipeTagEntity>)

    @Query("DELETE FROM recipe_tags WHERE recipeId = :recipeId")
    suspend fun deleteRecipeTags(recipeId: Long)
}
