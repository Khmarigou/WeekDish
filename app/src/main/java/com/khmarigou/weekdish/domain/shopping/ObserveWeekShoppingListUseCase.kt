package com.khmarigou.weekdish.domain.shopping

import com.khmarigou.weekdish.domain.model.WeekShoppingList
import com.khmarigou.weekdish.domain.repository.MealPlanRepository
import com.khmarigou.weekdish.domain.repository.PantryRepository
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.domain.repository.ShoppingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

/**
 * Live shopping list of a week: recomputed whenever the plan, the recipes or the pantry change,
 * while check marks, removed lines and manual items are kept in their own storage.
 * When the user hides the planner or the pantry tab, [includePlan] / [includePantry] leave that data out
 * (it stays stored and counts again once the tab is back).
 */
class ObserveWeekShoppingListUseCase(
    private val mealPlanRepository: MealPlanRepository,
    private val recipeRepository: RecipeRepository,
    private val pantryRepository: PantryRepository,
    private val shoppingRepository: ShoppingRepository
) {
    operator fun invoke(
        weekStart: LocalDate,
        includePlan: Boolean = true,
        includePantry: Boolean = true
    ): Flow<WeekShoppingList> = combine(
        mealPlanRepository.observeWeek(weekStart),
        recipeRepository.observeRecipes(),
        pantryRepository.observePantry(),
        combine(shoppingRepository.observeCheckedKeys(weekStart), shoppingRepository.observeRemovedLines(weekStart), ::Pair),
        shoppingRepository.observeManualItems(weekStart)
    ) { week, recipes, pantry, (checkedKeys, removedLines), manualItems ->
        val recipesById = recipes.associateBy { it.id }
        val meals = if (includePlan) week.meals else emptyList()
        val requirements = meals.mapNotNull { meal ->
            recipesById[meal.recipeId]?.let { recipe ->
                MealRequirement(recipe = recipe, servings = meal.servingsOverride ?: week.defaultServings)
            }
        }
        val (removed, needs) = ShoppingListCalculator.compute(requirements, if (includePantry) pantry else emptyList())
            .partition { need -> RemovedShoppingLines.isHidden(need, removedLines) }
        WeekShoppingList(
            hasPlannedMeals = requirements.isNotEmpty(),
            needs = needs,
            hasRemovedNeeds = removed.isNotEmpty(),
            checkedKeys = checkedKeys,
            manualItems = manualItems
        )
    }
}
