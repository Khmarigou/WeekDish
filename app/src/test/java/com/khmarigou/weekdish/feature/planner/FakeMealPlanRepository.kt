package com.khmarigou.weekdish.feature.planner

import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.PlannedMeal
import com.khmarigou.weekdish.domain.model.WeekPlan
import com.khmarigou.weekdish.domain.repository.MealPlanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate

/** In-memory planner storage; [recipeTitles] stands in for the recipes join. */
class FakeMealPlanRepository(
    private val recipeTitles: Map<Long, String> = emptyMap()
) : MealPlanRepository {
    val weeks = MutableStateFlow<Map<LocalDate, WeekPlan>>(emptyMap())
    private var nextMealId = 1L

    private fun weekOf(weekStart: LocalDate, all: Map<LocalDate, WeekPlan>): WeekPlan =
        all[weekStart] ?: WeekPlan(weekStart, WeekPlan.DEFAULT_SERVINGS, WeekPlan.DEFAULT_SLOTS, emptyList())

    override fun observeWeek(weekStart: LocalDate): Flow<WeekPlan> = weeks.map { weekOf(weekStart, it) }

    override suspend fun updateWeekSettings(weekStart: LocalDate, defaultServings: Int, selectedSlots: Set<MealSlot>) {
        weeks.update { all ->
            all + (weekStart to weekOf(weekStart, all).copy(defaultServings = defaultServings, selectedSlots = selectedSlots))
        }
    }

    override suspend fun applyGeneration(
        weekStart: LocalDate,
        selectedSlots: Set<MealSlot>,
        assignments: Map<MealSlot, Long>
    ) {
        weeks.update { all ->
            val current = weekOf(weekStart, all)
            val kept = current.meals.filter { it.locked }
            val added = assignments.map { (slot, recipeId) ->
                PlannedMeal(
                    id = nextMealId++,
                    slot = slot,
                    recipeId = recipeId,
                    recipeTitle = recipeTitles[recipeId].orEmpty()
                )
            }
            all + (weekStart to current.copy(selectedSlots = selectedSlots, meals = (kept + added).sortedBy { it.slot }))
        }
    }

    override suspend fun saveWeek(plan: WeekPlan) {
        val meals = plan.meals.map { if (it.id == 0L) it.copy(id = nextMealId++) else it }
        weeks.update { all -> all + (plan.weekStart to plan.copy(meals = meals)) }
    }

    override suspend fun setMeal(
        weekStart: LocalDate,
        slot: MealSlot,
        recipeId: Long,
        locked: Boolean,
        servingsOverride: Int?
    ) {
        weeks.update { all ->
            val current = weekOf(weekStart, all)
            val meal = PlannedMeal(
                id = nextMealId++,
                slot = slot,
                recipeId = recipeId,
                recipeTitle = recipeTitles[recipeId].orEmpty(),
                servingsOverride = servingsOverride,
                locked = locked
            )
            val meals = (current.meals.filterNot { it.slot == slot } + meal).sortedBy { it.slot }
            all + (weekStart to current.copy(meals = meals))
        }
    }

    override suspend fun setMealLocked(mealId: Long, locked: Boolean) = updateMeals { meals ->
        meals.map { if (it.id == mealId) it.copy(locked = locked) else it }
    }

    override suspend fun setMealServings(mealId: Long, servings: Int?) = updateMeals { meals ->
        meals.map { if (it.id == mealId) it.copy(servingsOverride = servings) else it }
    }

    override suspend fun removeMeal(mealId: Long) = updateMeals { meals -> meals.filterNot { it.id == mealId } }

    private fun updateMeals(transform: (List<PlannedMeal>) -> List<PlannedMeal>) {
        weeks.update { all -> all.mapValues { (_, plan) -> plan.copy(meals = transform(plan.meals)) } }
    }
}
