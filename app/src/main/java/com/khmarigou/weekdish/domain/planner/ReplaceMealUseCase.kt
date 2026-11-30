package com.khmarigou.weekdish.domain.planner

import com.khmarigou.weekdish.domain.model.PlannedMeal
import com.khmarigou.weekdish.domain.repository.MealPlanRepository
import com.khmarigou.weekdish.domain.repository.PlannerPreferencesRepository
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/**
 * Swaps one planned meal for another random recipe, with the same rules as a full generation:
 * excluded tags are respected, recipes already in the week are avoided while possible and the
 * same recipe is never placed next to itself. The meal keeps its lock and servings.
 *
 * @return false when no other recipe is available.
 */
class ReplaceMealUseCase(
    private val recipeRepository: RecipeRepository,
    private val mealPlanRepository: MealPlanRepository,
    private val plannerPreferences: PlannerPreferencesRepository,
    private val generator: MealPlanGenerator
) {
    suspend operator fun invoke(weekStart: LocalDate, meal: PlannedMeal): Boolean {
        val candidates = recipeRepository.observeRecipes().first().filterNot { it.id == meal.recipeId }
        val otherMeals = mealPlanRepository.observeWeek(weekStart).first().meals
            .filterNot { it.slot == meal.slot }
            .associate { it.slot to it.recipeId }
        val excludedTags = plannerPreferences.observeExcludedTags().first()

        val result = generator.generate(
            recipes = candidates,
            slotsToFill = setOf(meal.slot),
            lockedMeals = otherMeals,
            filters = MealPlanFilters(excludedTags = excludedTags)
        )
        val recipeId = result.assignments[meal.slot] ?: return false
        mealPlanRepository.setMeal(
            weekStart = weekStart,
            slot = meal.slot,
            recipeId = recipeId,
            locked = meal.locked,
            servingsOverride = meal.servingsOverride
        )
        return true
    }
}
