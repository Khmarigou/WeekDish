package com.khmarigou.weekdish.feature.planner

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.MealType
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.planner.CopyWeekUseCase
import com.khmarigou.weekdish.domain.planner.GenerateWeekPlanUseCase
import com.khmarigou.weekdish.domain.planner.MealPlanGenerator
import com.khmarigou.weekdish.domain.planner.ReplaceMealUseCase
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PlannerScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `user generates the week then locks a meal`() {
        val recipes = (1L..7L).map { Recipe(id = it, title = "Plat $it") }
        val recipeRepository = mockk<RecipeRepository> {
            every { observeRecipes() } returns flowOf(recipes)
            every { observeAllTags() } returns flowOf(emptyList())
        }
        val mealPlanRepository = FakeMealPlanRepository(recipes.associate { it.id to it.title })
        val viewModel = PlannerViewModel(
            mealPlanRepository = mealPlanRepository,
            recipeRepository = recipeRepository,
            plannerPreferences = FakePlannerPreferencesRepository(),
            generateWeekPlan = GenerateWeekPlanUseCase(recipeRepository, mealPlanRepository, MealPlanGenerator(Random(2))),
            replaceMeal = ReplaceMealUseCase(recipeRepository, mealPlanRepository, FakePlannerPreferencesRepository(), MealPlanGenerator(Random(2))),
            copyWeek = CopyWeekUseCase(mealPlanRepository),
            clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC)
        )

        composeRule.setContent {
            WeekDishTheme {
                PlannerScreen(viewModel = viewModel)
            }
        }

        composeRule.onNodeWithContentDescription("Semaine du 30 novembre, Cette semaine").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Générer").performClick()
        composeRule.onNodeWithText("Générer la semaine").assertIsDisplayed()
        composeRule.onNodeWithText("Générer le planning").performScrollTo().performClick()
        composeRule.waitForIdle()

        val week = mealPlanRepository.weeks.value.getValue(LocalDate.of(2026, 11, 30))
        assertEquals(MealSlot.DINNERS, week.meals.map { it.slot }.toSet())

        composeRule.onAllNodesWithContentDescription("Verrouiller ce repas").onFirst().performClick()
        composeRule.waitForIdle()
        val mondayDinner = MealSlot(DayOfWeek.MONDAY, MealType.DINNER)
        assertTrue(
            mealPlanRepository.weeks.value.getValue(LocalDate.of(2026, 11, 30))
                .meals.first { it.slot == mondayDinner }.locked
        )
        composeRule.onNodeWithContentDescription("Déverrouiller ce repas").assertIsDisplayed()
    }

    @Test
    fun `user picks a dish by tapping an empty slot`() {
        val recipes = listOf(
            Recipe(id = 1L, title = "Gratin dauphinois"),
            Recipe(id = 2L, title = "Omelette aux herbes")
        )
        val recipeRepository = mockk<RecipeRepository> {
            every { observeRecipes() } returns flowOf(recipes)
            every { observeAllTags() } returns flowOf(emptyList())
        }
        val mealPlanRepository = FakeMealPlanRepository(recipes.associate { it.id to it.title })
        val viewModel = PlannerViewModel(
            mealPlanRepository = mealPlanRepository,
            recipeRepository = recipeRepository,
            plannerPreferences = FakePlannerPreferencesRepository(),
            generateWeekPlan = GenerateWeekPlanUseCase(recipeRepository, mealPlanRepository, MealPlanGenerator(Random(2))),
            replaceMeal = ReplaceMealUseCase(recipeRepository, mealPlanRepository, FakePlannerPreferencesRepository(), MealPlanGenerator(Random(2))),
            copyWeek = CopyWeekUseCase(mealPlanRepository),
            clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC)
        )
        composeRule.setContent {
            WeekDishTheme {
                PlannerScreen(viewModel = viewModel)
            }
        }

        // The first free slot is Monday lunch.
        composeRule.onAllNodesWithText("Libre").onFirst().performClick()
        composeRule.onNodeWithText("Choisir un plat").assertIsDisplayed()
        composeRule.onNodeWithText("Lundi · Déjeuner").assertIsDisplayed()
        composeRule.onNodeWithText("Omelette aux herbes").performClick()
        composeRule.waitForIdle()

        val meal = mealPlanRepository.weeks.value.getValue(LocalDate.of(2026, 11, 30)).meals.single()
        assertEquals(MealSlot(DayOfWeek.MONDAY, MealType.LUNCH), meal.slot)
        assertEquals(2L, meal.recipeId)
        assertTrue(meal.locked)
        composeRule.onNodeWithText("Omelette aux herbes").assertIsDisplayed()
    }

    @Test
    fun `user copies the week onto another one that already has a meal`() {
        val recipes = listOf(Recipe(id = 1L, title = "Gratin"), Recipe(id = 2L, title = "Omelette"))
        val recipeRepository = mockk<RecipeRepository> {
            every { observeRecipes() } returns flowOf(recipes)
            every { observeAllTags() } returns flowOf(emptyList())
        }
        val mondayDinner = MealSlot(DayOfWeek.MONDAY, MealType.DINNER)
        val source = LocalDate.of(2026, 11, 30)
        val target = LocalDate.of(2026, 12, 7)
        val mealPlanRepository = FakeMealPlanRepository(recipes.associate { it.id to it.title })
        runBlocking {
            mealPlanRepository.setMeal(source, mondayDinner, 1L, locked = false)
            mealPlanRepository.setMeal(target, mondayDinner, 2L, locked = false)
        }
        val viewModel = PlannerViewModel(
            mealPlanRepository = mealPlanRepository,
            recipeRepository = recipeRepository,
            plannerPreferences = FakePlannerPreferencesRepository(),
            generateWeekPlan = GenerateWeekPlanUseCase(recipeRepository, mealPlanRepository, MealPlanGenerator(Random(2))),
            replaceMeal = ReplaceMealUseCase(recipeRepository, mealPlanRepository, FakePlannerPreferencesRepository(), MealPlanGenerator(Random(2))),
            copyWeek = CopyWeekUseCase(mealPlanRepository),
            clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC)
        )
        composeRule.setContent {
            WeekDishTheme {
                PlannerScreen(viewModel = viewModel)
            }
        }

        composeRule.onNodeWithContentDescription("Copier cette semaine vers une autre").performClick()
        composeRule.onNodeWithText("Copier vers quelle semaine ?").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("mercredi 9 décembre 2026").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Copier vers quelle semaine ?").assertDoesNotExist()

        composeRule.onNodeWithText("Tout remplacer").performClick()
        composeRule.waitForIdle()

        assertEquals(1L, mealPlanRepository.weeks.value.getValue(target).meals.single().recipeId)
        composeRule.onNodeWithContentDescription("Semaine du 7 décembre").assertIsDisplayed()
        composeRule.onNodeWithText("Gratin").assertIsDisplayed()
    }
}
