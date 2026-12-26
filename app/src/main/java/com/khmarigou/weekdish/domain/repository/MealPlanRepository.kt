package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.WeekPlan
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface MealPlanRepository {
    /** Emits the plan of the week starting on [weekStart], with defaults when nothing is stored yet. */
    fun observeWeek(weekStart: LocalDate): Flow<WeekPlan>

    suspend fun updateWeekSettings(weekStart: LocalDate, defaultServings: Int, selectedSlots: Set<MealSlot>)

    /**
     * Saves [selectedSlots], removes every unlocked meal of the week and inserts [assignments]
     * (slot to recipe id), atomically.
     */
    suspend fun applyGeneration(
        weekStart: LocalDate,
        selectedSlots: Set<MealSlot>,
        assignments: Map<MealSlot, Long>
    )

    /** Saves [plan] as its whole week, settings and meals, atomically. Meals missing from it are removed. */
    suspend fun saveWeek(plan: WeekPlan)

    /** Puts [recipeId] in [slot] of the week, replacing any meal already planned there. */
    suspend fun setMeal(
        weekStart: LocalDate,
        slot: MealSlot,
        recipeId: Long,
        locked: Boolean,
        servingsOverride: Int? = null
    )

    suspend fun setMealLocked(mealId: Long, locked: Boolean)

    /** [servings] overrides the week's default for this meal; null goes back to the default. */
    suspend fun setMealServings(mealId: Long, servings: Int?)

    suspend fun removeMeal(mealId: Long)
}
