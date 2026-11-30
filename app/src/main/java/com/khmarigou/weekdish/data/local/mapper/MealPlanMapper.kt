package com.khmarigou.weekdish.data.local.mapper

import com.khmarigou.weekdish.data.local.entity.MealPlanWeekEntity
import com.khmarigou.weekdish.data.local.entity.PlannedMealEntity
import com.khmarigou.weekdish.data.local.relation.PlannedMealWithRecipe
import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.MealType
import com.khmarigou.weekdish.domain.model.PlannedMeal
import com.khmarigou.weekdish.domain.model.WeekPlan
import java.time.DayOfWeek
import java.time.LocalDate

private const val SLOT_SEPARATOR = ","

fun MealSlot.toKey(): String = "${day.name}_${mealType.name}"

fun encodeSlots(slots: Set<MealSlot>): String =
    slots.sorted().joinToString(SLOT_SEPARATOR) { it.toKey() }

fun decodeSlots(raw: String): Set<MealSlot> =
    raw.split(SLOT_SEPARATOR)
        .mapNotNull { key -> MealSlot.ALL.firstOrNull { it.toKey() == key.trim() } }
        .toSet()

fun PlannedMealWithRecipe.toDomain(): PlannedMeal? {
    val mealType = runCatching { MealType.valueOf(meal.mealType) }.getOrNull() ?: return null
    if (meal.dayOfWeek !in 1..7) return null
    return PlannedMeal(
        id = meal.id,
        slot = MealSlot(DayOfWeek.of(meal.dayOfWeek), mealType),
        recipeId = meal.recipeId,
        recipeTitle = recipeTitle,
        recipeImageUri = recipeImageUri,
        servingsOverride = meal.servingsOverride,
        locked = meal.locked
    )
}

fun toWeekPlan(
    weekStart: LocalDate,
    week: MealPlanWeekEntity?,
    meals: List<PlannedMealWithRecipe>,
    fallbackServings: Int = WeekPlan.DEFAULT_SERVINGS
): WeekPlan = WeekPlan(
    weekStart = weekStart,
    defaultServings = week?.defaultServings ?: fallbackServings,
    selectedSlots = week?.let { decodeSlots(it.selectedSlots) } ?: WeekPlan.DEFAULT_SLOTS,
    meals = meals.mapNotNull { it.toDomain() }.sortedBy { it.slot }
)

fun newPlannedMealEntity(weekStart: LocalDate, slot: MealSlot, recipeId: Long): PlannedMealEntity =
    PlannedMealEntity(
        weekStartEpochDay = weekStart.toEpochDay(),
        dayOfWeek = slot.day.value,
        mealType = slot.mealType.name,
        recipeId = recipeId,
        servingsOverride = null,
        locked = false
    )
