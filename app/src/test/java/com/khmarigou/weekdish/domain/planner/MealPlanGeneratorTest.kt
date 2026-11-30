package com.khmarigou.weekdish.domain.planner

import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.MealType
import com.khmarigou.weekdish.domain.model.Recipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import kotlin.random.Random

class MealPlanGeneratorTest {

    private fun recipe(id: Long, tags: List<String> = emptyList(), prep: Int = 0, cook: Int = 0) =
        Recipe(id = id, title = "Recette $id", tags = tags, prepTimeMinutes = prep, cookTimeMinutes = cook)

    private val tenRecipes = (1L..10L).map { recipe(it) }

    @Test
    fun `fills every slot without duplicates when enough recipes exist`() {
        val result = MealPlanGenerator(Random(42)).generate(
            recipes = tenRecipes,
            slotsToFill = MealSlot.DINNERS,
            lockedMeals = emptyMap()
        )

        assertEquals(GenerationOutcome.FILLED, result.outcome)
        assertEquals(MealSlot.DINNERS, result.assignments.keys)
        assertEquals(7, result.assignments.values.toSet().size)
    }

    @Test
    fun `same seed gives the same plan`() {
        val first = MealPlanGenerator(Random(7)).generate(tenRecipes, MealSlot.ALL, emptyMap())
        val second = MealPlanGenerator(Random(7)).generate(tenRecipes, MealSlot.ALL, emptyMap())
        assertEquals(first, second)
    }

    @Test
    fun `locked meals are kept out of the fill and their recipes are not reused while possible`() {
        val mondayDinner = MealSlot(DayOfWeek.MONDAY, MealType.DINNER)
        val result = MealPlanGenerator(Random(1)).generate(
            recipes = tenRecipes,
            slotsToFill = MealSlot.DINNERS,
            lockedMeals = mapOf(mondayDinner to 3L)
        )

        assertEquals(6, result.assignments.size)
        assertTrue(mondayDinner !in result.assignments)
        assertTrue(3L !in result.assignments.values)
    }

    @Test
    fun `repeats recipes when short but never on adjacent slots`() {
        val twoRecipes = listOf(recipe(1L), recipe(2L))
        repeat(20) { seed ->
            val result = MealPlanGenerator(Random(seed)).generate(twoRecipes, MealSlot.ALL, emptyMap())
            assertEquals(GenerationOutcome.FILLED_WITH_DUPLICATES, result.outcome)
            assertEquals(14, result.assignments.size)
            val ordered = MealSlot.ALL.map { result.assignments.getValue(it) }
            ordered.zipWithNext().forEach { (a, b) -> assertNotEquals("seed $seed: $ordered", a, b) }
        }
    }

    @Test
    fun `a locked neighbour is not repeated next to itself`() {
        val mondayDinner = MealSlot(DayOfWeek.MONDAY, MealType.DINNER)
        val tuesdayLunch = MealSlot(DayOfWeek.TUESDAY, MealType.LUNCH)
        repeat(20) { seed ->
            val result = MealPlanGenerator(Random(seed)).generate(
                recipes = listOf(recipe(1L), recipe(2L)),
                slotsToFill = setOf(tuesdayLunch),
                lockedMeals = mapOf(mondayDinner to 1L)
            )
            assertEquals(2L, result.assignments[tuesdayLunch])
        }
    }

    @Test
    fun `single recipe fills everything with duplicates`() {
        val result = MealPlanGenerator(Random(3)).generate(listOf(recipe(9L)), MealSlot.DINNERS, emptyMap())
        assertEquals(GenerationOutcome.FILLED_WITH_DUPLICATES, result.outcome)
        assertEquals(setOf(9L), result.assignments.values.toSet())
    }

    @Test
    fun `filters require every tag and respect max time`() {
        val recipes = listOf(
            recipe(1L, tags = listOf("Rapide", "Végétarien"), prep = 10, cook = 10),
            recipe(2L, tags = listOf("rapide"), prep = 5),
            recipe(3L, tags = listOf("Rapide", "végétarien"), prep = 30, cook = 30),
            recipe(4L, tags = listOf("Végétarien", "Rapide"))
        )
        val result = MealPlanGenerator(Random(5)).generate(
            recipes = recipes,
            slotsToFill = MealSlot.DINNERS,
            lockedMeals = emptyMap(),
            filters = MealPlanFilters(requiredTags = setOf("rapide", "VÉGÉTARIEN"), maxTotalMinutes = 30)
        )

        // 1 matches; 2 lacks a tag; 3 is too long; 4 has no time set so it is accepted.
        assertEquals(setOf(1L, 4L), result.assignments.values.toSet())
    }

    @Test
    fun `excluded tags remove recipes even when other filters match`() {
        val recipes = listOf(
            recipe(1L, tags = listOf("Rapide")),
            recipe(2L, tags = listOf("Rapide", "Dessert")),
            recipe(3L, tags = listOf("dessert"))
        )
        val result = MealPlanGenerator(Random(9)).generate(
            recipes = recipes,
            slotsToFill = MealSlot.DINNERS,
            lockedMeals = emptyMap(),
            filters = MealPlanFilters(excludedTags = setOf("DESSERT"))
        )
        assertEquals(setOf(1L), result.assignments.values.toSet())

        val onlyDesserts = MealPlanGenerator(Random(9)).generate(
            recipes = recipes.drop(1),
            slotsToFill = MealSlot.DINNERS,
            lockedMeals = emptyMap(),
            filters = MealPlanFilters(excludedTags = setOf("Dessert"))
        )
        assertEquals(GenerationOutcome.NO_MATCHING_RECIPE, onlyDesserts.outcome)
    }

    @Test
    fun `reports no matching recipe and nothing to fill`() {
        val generator = MealPlanGenerator(Random(0))
        assertEquals(
            GenerationOutcome.NO_MATCHING_RECIPE,
            generator.generate(tenRecipes, MealSlot.DINNERS, emptyMap(), MealPlanFilters(requiredTags = setOf("Fête"))).outcome
        )
        assertEquals(
            GenerationOutcome.NO_MATCHING_RECIPE,
            generator.generate(emptyList(), MealSlot.DINNERS, emptyMap()).outcome
        )

        val mondayDinner = MealSlot(DayOfWeek.MONDAY, MealType.DINNER)
        val nothing = generator.generate(tenRecipes, setOf(mondayDinner), mapOf(mondayDinner to 1L))
        assertEquals(GenerationOutcome.NOTHING_TO_FILL, nothing.outcome)
        assertTrue(nothing.assignments.isEmpty())
    }
}
