package com.khmarigou.weekdish.domain.planner

import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.repository.MealPlanRepository
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/**
 * Regenerates the unlocked meals of a week: locked meals are kept, selected free slots are filled,
 * and unlocked meals outside the selection are cleared. Leaves the week untouched when no recipe matches.
 */
class GenerateWeekPlanUseCase(
    private val recipeRepository: RecipeRepository,
    private val mealPlanRepository: MealPlanRepository,
    private val generator: MealPlanGenerator
) {
    suspend operator fun invoke(
        weekStart: LocalDate,
        selectedSlots: Set<MealSlot>,
        filters: MealPlanFilters
    ): GenerationOutcome {
        val recipes = recipeRepository.observeRecipes().first()
        val week = mealPlanRepository.observeWeek(weekStart).first()
        val lockedMeals = week.meals.filter { it.locked }.associate { it.slot to it.recipeId }

        val result = generator.generate(
            recipes = recipes,
            slotsToFill = selectedSlots,
            lockedMeals = lockedMeals,
            filters = filters
        )
        if (result.outcome != GenerationOutcome.NO_MATCHING_RECIPE) {
            mealPlanRepository.applyGeneration(weekStart, selectedSlots, result.assignments)
        }
        return result.outcome
    }
}
