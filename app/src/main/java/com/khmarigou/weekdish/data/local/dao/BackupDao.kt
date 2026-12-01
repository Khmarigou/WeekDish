package com.khmarigou.weekdish.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.khmarigou.weekdish.data.local.entity.IngredientEntity
import com.khmarigou.weekdish.data.local.entity.MealPlanWeekEntity
import com.khmarigou.weekdish.data.local.entity.PantryItemEntity
import com.khmarigou.weekdish.data.local.entity.PlannedMealEntity
import com.khmarigou.weekdish.data.local.entity.RecipeEntity
import com.khmarigou.weekdish.data.local.entity.RecipeIngredientEntity
import com.khmarigou.weekdish.data.local.entity.RecipeStepEntity
import com.khmarigou.weekdish.data.local.entity.RecipeTagEntity
import com.khmarigou.weekdish.data.local.entity.ShoppingCheckEntity
import com.khmarigou.weekdish.data.local.entity.ShoppingRemovedEntity
import com.khmarigou.weekdish.data.local.entity.ShoppingManualItemEntity

/** Whole-table reads and writes used only by backup export and restore. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM ingredients") suspend fun ingredients(): List<IngredientEntity>
    @Query("SELECT * FROM recipes") suspend fun recipes(): List<RecipeEntity>
    @Query("SELECT * FROM recipe_ingredients") suspend fun recipeIngredients(): List<RecipeIngredientEntity>
    @Query("SELECT * FROM recipe_steps") suspend fun recipeSteps(): List<RecipeStepEntity>
    @Query("SELECT * FROM recipe_tags") suspend fun recipeTags(): List<RecipeTagEntity>
    @Query("SELECT * FROM pantry_items") suspend fun pantryItems(): List<PantryItemEntity>
    @Query("SELECT * FROM meal_plan_weeks") suspend fun mealPlanWeeks(): List<MealPlanWeekEntity>
    @Query("SELECT * FROM planned_meals") suspend fun plannedMeals(): List<PlannedMealEntity>
    @Query("SELECT * FROM shopping_checks") suspend fun shoppingChecks(): List<ShoppingCheckEntity>
    @Query("SELECT * FROM shopping_manual_items") suspend fun shoppingManualItems(): List<ShoppingManualItemEntity>
    @Query("SELECT * FROM shopping_removed") suspend fun shoppingRemoved(): List<ShoppingRemovedEntity>

    @Insert suspend fun insertIngredients(items: List<IngredientEntity>)
    @Insert suspend fun insertRecipes(items: List<RecipeEntity>)
    @Insert suspend fun insertRecipeIngredients(items: List<RecipeIngredientEntity>)
    @Insert suspend fun insertRecipeSteps(items: List<RecipeStepEntity>)
    @Insert suspend fun insertRecipeTags(items: List<RecipeTagEntity>)
    @Insert suspend fun insertPantryItems(items: List<PantryItemEntity>)
    @Insert suspend fun insertMealPlanWeeks(items: List<MealPlanWeekEntity>)
    @Insert suspend fun insertPlannedMeals(items: List<PlannedMealEntity>)
    @Insert suspend fun insertShoppingChecks(items: List<ShoppingCheckEntity>)
    @Insert suspend fun insertShoppingManualItems(items: List<ShoppingManualItemEntity>)
    @Insert suspend fun insertShoppingRemoved(items: List<ShoppingRemovedEntity>)

    @Query("DELETE FROM shopping_removed") suspend fun clearShoppingRemoved()
    @Query("DELETE FROM shopping_manual_items") suspend fun clearShoppingManualItems()
    @Query("DELETE FROM shopping_checks") suspend fun clearShoppingChecks()
    @Query("DELETE FROM planned_meals") suspend fun clearPlannedMeals()
    @Query("DELETE FROM meal_plan_weeks") suspend fun clearMealPlanWeeks()
    @Query("DELETE FROM pantry_items") suspend fun clearPantryItems()
    @Query("DELETE FROM recipe_tags") suspend fun clearRecipeTags()
    @Query("DELETE FROM recipe_steps") suspend fun clearRecipeSteps()
    @Query("DELETE FROM recipe_ingredients") suspend fun clearRecipeIngredients()
    @Query("DELETE FROM recipes") suspend fun clearRecipes()
    @Query("DELETE FROM ingredients") suspend fun clearIngredients()
}
