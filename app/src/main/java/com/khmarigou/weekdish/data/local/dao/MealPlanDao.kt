package com.khmarigou.weekdish.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.khmarigou.weekdish.data.local.entity.MealPlanWeekEntity
import com.khmarigou.weekdish.data.local.entity.PlannedMealEntity
import com.khmarigou.weekdish.data.local.relation.PlannedMealWithRecipe
import kotlinx.coroutines.flow.Flow

@Dao
interface MealPlanDao {
    @Query("SELECT * FROM meal_plan_weeks WHERE weekStartEpochDay = :weekStartEpochDay LIMIT 1")
    fun observeWeek(weekStartEpochDay: Long): Flow<MealPlanWeekEntity?>

    @Query("SELECT * FROM meal_plan_weeks WHERE weekStartEpochDay = :weekStartEpochDay LIMIT 1")
    suspend fun getWeek(weekStartEpochDay: Long): MealPlanWeekEntity?

    @Query(
        """
        SELECT planned_meals.*, recipes.title AS recipeTitle, recipes.imageUri AS recipeImageUri
        FROM planned_meals
        INNER JOIN recipes ON recipes.id = planned_meals.recipeId
        WHERE planned_meals.weekStartEpochDay = :weekStartEpochDay
        ORDER BY planned_meals.dayOfWeek ASC, planned_meals.mealType DESC
        """
    )
    fun observeMeals(weekStartEpochDay: Long): Flow<List<PlannedMealWithRecipe>>

    @Upsert
    suspend fun upsertWeek(week: MealPlanWeekEntity)

    @Query("DELETE FROM planned_meals WHERE weekStartEpochDay = :weekStartEpochDay AND locked = 0")
    suspend fun deleteUnlockedMeals(weekStartEpochDay: Long)

    @Query("DELETE FROM planned_meals WHERE weekStartEpochDay = :weekStartEpochDay")
    suspend fun deleteMeals(weekStartEpochDay: Long)

    @Query(
        """
        DELETE FROM planned_meals
        WHERE weekStartEpochDay = :weekStartEpochDay AND dayOfWeek = :dayOfWeek AND mealType = :mealType
        """
    )
    suspend fun deleteMealAt(weekStartEpochDay: Long, dayOfWeek: Int, mealType: String)

    @Insert
    suspend fun insertMeals(meals: List<PlannedMealEntity>)

    @Query("UPDATE planned_meals SET locked = :locked WHERE id = :mealId")
    suspend fun setLocked(mealId: Long, locked: Boolean)

    @Query("UPDATE planned_meals SET servingsOverride = :servings WHERE id = :mealId")
    suspend fun setServingsOverride(mealId: Long, servings: Int?)

    @Query("DELETE FROM planned_meals WHERE id = :mealId")
    suspend fun deleteMeal(mealId: Long)
}
