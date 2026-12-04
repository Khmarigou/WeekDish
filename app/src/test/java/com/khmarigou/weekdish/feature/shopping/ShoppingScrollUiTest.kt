package com.khmarigou.weekdish.feature.shopping

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.units.MeasurementUnit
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ShoppingScrollUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `checking the top visible line does not scroll the list`() {
        val shopping = FakeShoppingRepository()
        runBlocking {
            (1..30).forEach { n ->
                shopping.addManualItem(LocalDate.of(2026, 11, 30), "Article %02d".format(n), 1.0, MeasurementUnit.PIECE)
            }
        }
        val recipeRepository = mockk<RecipeRepository> {
            every { observeRecipes() } returns flowOf(emptyList())
            every { observeAllTags() } returns flowOf(emptyList())
        }
        val pantry = FakePantryRepository()
        val viewModel = ShoppingViewModel(
            observeWeekShoppingList = ObserveWeekShoppingListUseCase(FakeMealPlanRepository(), recipeRepository, pantry, shopping),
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

        // Bring "Article 05" (index 4) to the top of the viewport, then check it.
        composeRule.onNodeWithTag(SHOPPING_LIST_TAG).performScrollToIndex(4)
        composeRule.onNodeWithText("Article 05").performClick()
        composeRule.waitForIdle()

        // Regression: the list used to follow the checked line down to the bottom.
        composeRule.onNodeWithText("Article 06").assertIsDisplayed()
        composeRule.onNodeWithText("Article 07").assertIsDisplayed()
        composeRule.onNodeWithTag(SHOPPING_LIST_TAG).performScrollToIndex(29)
        composeRule.onNodeWithText("Article 05").assertIsOn()
    }
}
