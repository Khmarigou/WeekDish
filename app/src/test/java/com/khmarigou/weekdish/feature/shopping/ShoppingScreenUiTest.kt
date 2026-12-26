package com.khmarigou.weekdish.feature.shopping

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.MealType
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeIngredient
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.domain.shopping.ObserveWeekShoppingListUseCase
import com.khmarigou.weekdish.domain.shopping.StorePurchasesUseCase
import com.khmarigou.weekdish.feature.settings.FakeAppSettingsRepository
import com.khmarigou.weekdish.feature.pantry.FakePantryRepository
import com.khmarigou.weekdish.feature.planner.FakeMealPlanRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ShoppingScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `user checks a computed line and adds a manual item`() {
        val gratin = Recipe(
            id = 1L,
            title = "Gratin",
            baseServings = 2,
            ingredients = listOf(
                RecipeIngredient(ingredient = Ingredient(name = "Pommes de terre"), quantity = 600.0, unit = MeasurementUnit.GRAM)
            )
        )
        val recipeRepository = mockk<RecipeRepository> {
            every { observeRecipes() } returns flowOf(listOf(gratin))
            every { observeAllTags() } returns flowOf(emptyList())
        }
        val mealPlan = FakeMealPlanRepository(mapOf(1L to "Gratin"))
        runBlocking {
            mealPlan.setMeal(LocalDate.of(2026, 11, 30), MealSlot(DayOfWeek.MONDAY, MealType.DINNER), 1L, locked = false)
        }
        val shopping = FakeShoppingRepository()
        val pantry = FakePantryRepository()
        val viewModel = ShoppingViewModel(
            observeWeekShoppingList = ObserveWeekShoppingListUseCase(mealPlan, recipeRepository, pantry, shopping),
            shoppingRepository = shopping,
            storePurchases = StorePurchasesUseCase(pantry, shopping),
            clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC),
            settingsRepository = FakeAppSettingsRepository()
        )

        composeRule.setContent {
            WeekDishTheme {
                ShoppingScreen(viewModel = viewModel)
            }
        }

        composeRule.onNodeWithContentDescription("Semaine du 30 novembre", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Pommes de terre").assertIsDisplayed()
        composeRule.onNodeWithText("600 g").assertIsDisplayed()

        composeRule.onNodeWithText("Pommes de terre").assertIsOff().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pommes de terre").assertIsOn()

        composeRule.onNodeWithContentDescription("Revenir à cette semaine").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Semaine suivante").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pommes de terre").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Revenir à cette semaine").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pommes de terre").assertIsOn()

        composeRule.onNode(hasSetTextAction()).performTextInput("1 l de lait")
        composeRule.onNodeWithContentDescription("Ajouter l’article à la liste").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("lait").assertIsDisplayed()
        composeRule.onNodeWithText("1 l").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Supprimer lait de la liste").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("lait").assertDoesNotExist()

        composeRule.onNodeWithText("Gratin").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Ranger les achats (1)").performClick()
        composeRule.waitForIdle()
        assertEquals(600.0, pantry.items.value.single().quantity)
        composeRule.onNodeWithText("Pommes de terre").assertDoesNotExist()
        composeRule.onNodeWithText("Tout est déjà en stock").assertIsDisplayed()
    }
}
