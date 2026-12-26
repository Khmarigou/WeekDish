package com.khmarigou.weekdish.domain.planner

import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.MealType
import com.khmarigou.weekdish.domain.model.PlannedMeal
import com.khmarigou.weekdish.domain.model.WeekPlan
import com.khmarigou.weekdish.feature.planner.FakeMealPlanRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class CopyWeekUseCaseTest {

    private val sourceWeek = LocalDate.of(2026, 11, 30)
    private val targetWeek = LocalDate.of(2026, 12, 14)
    private val mondayDinner = MealSlot(DayOfWeek.MONDAY, MealType.DINNER)
    private val tuesdayDinner = MealSlot(DayOfWeek.TUESDAY, MealType.DINNER)
    private val saturdayLunch = MealSlot(DayOfWeek.SATURDAY, MealType.LUNCH)

    private val source = WeekPlan(
        weekStart = sourceWeek,
        defaultServings = 4,
        selectedSlots = setOf(mondayDinner, tuesdayDinner),
        meals = listOf(
            PlannedMeal(id = 1L, slot = mondayDinner, recipeId = 10L, locked = true),
            PlannedMeal(id = 2L, slot = tuesdayDinner, recipeId = 11L, servingsOverride = 6)
        )
    )
    private val target = WeekPlan(
        weekStart = targetWeek,
        defaultServings = 2,
        selectedSlots = setOf(saturdayLunch),
        meals = listOf(
            PlannedMeal(id = 3L, slot = mondayDinner, recipeId = 20L, locked = true),
            PlannedMeal(id = 4L, slot = saturdayLunch, recipeId = 21L)
        )
    )

    @Test
    fun `replacing drops every meal of the target and copies the dishes unlocked`() {
        val result = source.copiedOnto(target, CopyWeekMode.REPLACE)

        assertEquals(targetWeek, result.weekStart)
        assertEquals(4, result.defaultServings)
        assertEquals(source.selectedSlots, result.selectedSlots)
        assertEquals(
            listOf(
                PlannedMeal(slot = mondayDinner, recipeId = 10L),
                PlannedMeal(slot = tuesdayDinner, recipeId = 11L, servingsOverride = 6)
            ),
            result.meals
        )
    }

    @Test
    fun `filling keeps the target as it is and only adds meals in free slots`() {
        val result = source.copiedOnto(target, CopyWeekMode.FILL_FREE_SLOTS)

        assertEquals(2, result.defaultServings)
        assertEquals(target.selectedSlots, result.selectedSlots)
        assertEquals(
            listOf(
                target.meals[0],
                PlannedMeal(slot = tuesdayDinner, recipeId = 11L, servingsOverride = 6),
                target.meals[1]
            ),
            result.meals
        )
    }

    @Test
    fun `a filled meal keeps its number of people whatever the default of the target`() {
        fun copiedServings(targetDefault: Int): Int? {
            val free = target.copy(defaultServings = targetDefault, meals = emptyList())
            return source.copiedOnto(free, CopyWeekMode.FILL_FREE_SLOTS)
                .meals.first { it.slot == mondayDinner }.servingsOverride
        }

        assertEquals(4, copiedServings(targetDefault = 2))
        assertEquals(null, copiedServings(targetDefault = 4))
    }

    @Test
    fun `copying saves the target week and leaves the source untouched`() = runTest {
        val repository = FakeMealPlanRepository()
        repository.weeks.value = mapOf(sourceWeek to source)
        val copyWeek = CopyWeekUseCase(repository)

        copyWeek(sourceWeek, targetWeek, CopyWeekMode.REPLACE)

        assertEquals(source, repository.observeWeek(sourceWeek).first())
        val copied = repository.observeWeek(targetWeek).first()
        assertEquals(listOf(10L, 11L), copied.meals.map { it.recipeId })
        assertTrue(copied.meals.none { it.locked })
    }

    @Test
    fun `copying a week onto itself changes nothing`() = runTest {
        val repository = FakeMealPlanRepository()
        repository.weeks.value = mapOf(sourceWeek to source)

        CopyWeekUseCase(repository)(sourceWeek, sourceWeek, CopyWeekMode.REPLACE)

        assertEquals(source, repository.observeWeek(sourceWeek).first())
    }
}
