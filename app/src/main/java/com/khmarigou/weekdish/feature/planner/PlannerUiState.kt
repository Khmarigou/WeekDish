package com.khmarigou.weekdish.feature.planner

import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.PlannedMeal
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.WeekPlan
import java.time.LocalDate

data class PlannerUiState(
    val isLoading: Boolean = true,
    val hasRecipes: Boolean = false,
    val weekStart: LocalDate,
    val today: LocalDate,
    val isCurrentWeek: Boolean = true,
    val defaultServings: Int = WeekPlan.DEFAULT_SERVINGS,
    val selectedSlots: Set<MealSlot> = WeekPlan.DEFAULT_SLOTS,
    val meals: Map<MealSlot, PlannedMeal> = emptyMap(),
    val availableTags: List<String> = emptyList(),
    val generator: GeneratorSheetState? = null,
    val selectedMeal: PlannedMeal? = null,
    val picker: RecipePickerState? = null,
    val message: PlannerMessage? = null
) {
    fun servingsFor(meal: PlannedMeal): Int = meal.servingsOverride ?: defaultServings
}

data class RecipePickerState(
    val slot: MealSlot,
    val query: String = "",
    val results: List<Recipe> = emptyList()
)

data class GeneratorSheetState(
    val slots: Set<MealSlot>,
    val selectedTags: Set<String> = emptySet(),
    val excludedTags: Set<String> = emptySet(),
    val maxTotalMinutes: Int? = null,
    val isGenerating: Boolean = false,
    val showNoMatch: Boolean = false
)

enum class PlannerMessage {
    GENERATED,
    GENERATED_WITH_DUPLICATES,
    NO_RECIPES,
    NO_OTHER_RECIPE,
    ERROR
}
