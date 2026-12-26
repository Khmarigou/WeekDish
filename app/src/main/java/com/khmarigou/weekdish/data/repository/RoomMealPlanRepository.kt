package com.khmarigou.weekdish.data.repository

import androidx.room.withTransaction
import com.khmarigou.weekdish.data.local.WeekDishDatabase
import com.khmarigou.weekdish.data.local.dao.MealPlanDao
import com.khmarigou.weekdish.data.local.entity.MealPlanWeekEntity
import com.khmarigou.weekdish.data.local.mapper.encodeSlots
import com.khmarigou.weekdish.data.local.mapper.newPlannedMealEntity
import com.khmarigou.weekdish.data.local.mapper.toWeekPlan
import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.WeekPlan
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import com.khmarigou.weekdish.domain.repository.MealPlanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class RoomMealPlanRepository(
    private val database: WeekDishDatabase,
    private val mealPlanDao: MealPlanDao,
    private val settingsRepository: AppSettingsRepository
) : MealPlanRepository {

    override fun observeWeek(weekStart: LocalDate): Flow<WeekPlan> {
        val epochDay = weekStart.toEpochDay()
        return combine(
            mealPlanDao.observeWeek(epochDay),
            mealPlanDao.observeMeals(epochDay),
            settingsRepository.observeSettings()
        ) { week, meals, settings -> toWeekPlan(weekStart, week, meals, settings.defaultServings) }
    }

    override suspend fun updateWeekSettings(
        weekStart: LocalDate,
        defaultServings: Int,
        selectedSlots: Set<MealSlot>
    ) {
        mealPlanDao.upsertWeek(
            MealPlanWeekEntity(
                weekStartEpochDay = weekStart.toEpochDay(),
                defaultServings = defaultServings.coerceIn(MIN_SERVINGS, MAX_SERVINGS),
                selectedSlots = encodeSlots(selectedSlots)
            )
        )
    }

    override suspend fun applyGeneration(
        weekStart: LocalDate,
        selectedSlots: Set<MealSlot>,
        assignments: Map<MealSlot, Long>
    ) {
        val fallbackServings = settingsRepository.observeSettings().first().defaultServings
        database.withTransaction {
            val epochDay = weekStart.toEpochDay()
            val currentServings = mealPlanDao.getWeek(epochDay)?.defaultServings ?: fallbackServings
            updateWeekSettings(weekStart, currentServings, selectedSlots)
            mealPlanDao.deleteUnlockedMeals(epochDay)
            if (assignments.isNotEmpty()) {
                mealPlanDao.insertMeals(
                    assignments.map { (slot, recipeId) -> newPlannedMealEntity(weekStart, slot, recipeId) }
                )
            }
        }
    }

    override suspend fun saveWeek(plan: WeekPlan) {
        database.withTransaction {
            updateWeekSettings(plan.weekStart, plan.defaultServings, plan.selectedSlots)
            mealPlanDao.deleteMeals(plan.weekStart.toEpochDay())
            mealPlanDao.insertMeals(
                plan.meals.map { meal ->
                    newPlannedMealEntity(plan.weekStart, meal.slot, meal.recipeId).copy(
                        id = meal.id,
                        servingsOverride = meal.servingsOverride,
                        locked = meal.locked
                    )
                }
            )
        }
    }

    override suspend fun setMeal(
        weekStart: LocalDate,
        slot: MealSlot,
        recipeId: Long,
        locked: Boolean,
        servingsOverride: Int?
    ) {
        database.withTransaction {
            val epochDay = weekStart.toEpochDay()
            mealPlanDao.deleteMealAt(epochDay, slot.day.value, slot.mealType.name)
            mealPlanDao.insertMeals(
                listOf(
                    newPlannedMealEntity(weekStart, slot, recipeId).copy(
                        locked = locked,
                        servingsOverride = servingsOverride?.coerceIn(MIN_SERVINGS, MAX_SERVINGS)
                    )
                )
            )
        }
    }

    override suspend fun setMealLocked(mealId: Long, locked: Boolean) {
        mealPlanDao.setLocked(mealId, locked)
    }

    override suspend fun setMealServings(mealId: Long, servings: Int?) {
        mealPlanDao.setServingsOverride(mealId, servings?.coerceIn(MIN_SERVINGS, MAX_SERVINGS))
    }

    override suspend fun removeMeal(mealId: Long) {
        mealPlanDao.deleteMeal(mealId)
    }

    companion object {
        const val MIN_SERVINGS = 1
        const val MAX_SERVINGS = 50
    }
}
