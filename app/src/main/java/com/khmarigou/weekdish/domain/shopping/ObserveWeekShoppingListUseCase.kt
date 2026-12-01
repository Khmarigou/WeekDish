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
 */
class ObserveWeekShoppingListUseCase(
    private val mealPlanRepository: MealPlanRepository,
    private val recipeRepository: RecipeRepository,
    private val pantryRepository: PantryRepository,
    private val shoppingRepository: ShoppingRepository
) {
    operator fun invoke(weekStart: LocalDate): Flow<WeekShoppingList> = combine(
        mealPlanRepository.observeWeek(weekStart),
        recipeRepository.observeRecipes(),
        pantryRepository.observePantry(),
        combine(shoppingRepository.observeCheckedKeys(weekStart), shoppingRepository.observeRemovedKeys(weekStart), ::Pair),
        shoppingRepository.observeManualItems(weekStart)
    ) { week, recipes, pantry, (checkedKeys, removedKeys), manualItems ->
        val recipesById = recipes.associateBy { it.id }
        val requirements = week.meals.mapNotNull { meal ->
            recipesById[meal.recipeId]?.let { recipe ->
                MealRequirement(recipe = recipe, servings = meal.servingsOverride ?: week.defaultServings)
            }
        }
        // A removed line stays removed for the week, even if the plan later needs more of it.
        val (removed, needs) = ShoppingListCalculator.compute(requirements, pantry).partition { it.key in removedKeys }
        WeekShoppingList(
            hasPlannedMeals = requirements.isNotEmpty(),
            needs = needs,
            hasRemovedNeeds = removed.isNotEmpty(),
            checkedKeys = checkedKeys,
            manualItems = manualItems
        )
    }
}
