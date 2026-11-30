package com.khmarigou.weekdish.domain.model

import java.time.DayOfWeek
import java.time.LocalDate

enum class MealType { LUNCH, DINNER }

data class MealSlot(
    val day: DayOfWeek,
    val mealType: MealType
) : Comparable<MealSlot> {

    /** Position in the week, from Monday lunch (0) to Sunday dinner (13). */
    val index: Int
        get() = (day.value - 1) * MealType.entries.size + mealType.ordinal

    override fun compareTo(other: MealSlot): Int = index.compareTo(other.index)

    companion object {
        val ALL: List<MealSlot> = DayOfWeek.entries.flatMap { day ->
            MealType.entries.map { MealSlot(day, it) }
        }
        val DINNERS: Set<MealSlot> = ALL.filter { it.mealType == MealType.DINNER }.toSet()
    }
}

data class PlannedMeal(
    val id: Long = 0L,
    val slot: MealSlot,
    val recipeId: Long,
    val recipeTitle: String = "",
    val recipeImageUri: String? = null,
    val servingsOverride: Int? = null,
    val locked: Boolean = false
)

/** [weekStart] is always a Monday. [selectedSlots] are the slots the user wants filled for this week. */
data class WeekPlan(
    val weekStart: LocalDate,
    val defaultServings: Int,
    val selectedSlots: Set<MealSlot>,
    val meals: List<PlannedMeal>
) {
    companion object {
        const val DEFAULT_SERVINGS = 2
        val DEFAULT_SLOTS: Set<MealSlot> = MealSlot.DINNERS
    }
}
