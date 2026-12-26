package com.khmarigou.weekdish.domain.planner

import com.khmarigou.weekdish.domain.model.WeekPlan
import com.khmarigou.weekdish.domain.repository.MealPlanRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate

enum class CopyWeekMode {
    /** The target week becomes the same as the source, even where its meals were locked. */
    REPLACE,

    /** Every meal and setting of the target week is kept; only its free slots are filled. */
    FILL_FREE_SLOTS
}

/** Copies the meals of a week onto another one. The source week is left untouched. */
class CopyWeekUseCase(private val mealPlanRepository: MealPlanRepository) {
    suspend operator fun invoke(from: LocalDate, to: LocalDate, mode: CopyWeekMode) {
        if (from == to) return
        val source = mealPlanRepository.observeWeek(from).first()
        val target = mealPlanRepository.observeWeek(to).first()
        mealPlanRepository.saveWeek(source.copiedOnto(target, mode))
    }
}

/** [target] once this week is copied onto it. Copied meals are unlocked and keep their number of people. */
fun WeekPlan.copiedOnto(target: WeekPlan, mode: CopyWeekMode): WeekPlan {
    val base = when (mode) {
        CopyWeekMode.REPLACE -> copy(weekStart = target.weekStart, meals = emptyList())
        CopyWeekMode.FILL_FREE_SLOTS -> target
    }
    val takenSlots = base.meals.map { it.slot }.toSet()
    val copied = meals.filter { it.slot !in takenSlots }.map { meal ->
        val servings = meal.servingsOverride ?: defaultServings
        meal.copy(
            id = 0L,
            locked = false,
            servingsOverride = servings.takeIf { it != base.defaultServings }
        )
    }
    return base.copy(meals = (base.meals + copied).sortedBy { it.slot })
}
