package com.khmarigou.weekdish.feature.shopping

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.AppSettings
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.MealType
import com.khmarigou.weekdish.domain.model.OptionalTab
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeIngredient
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.domain.shopping.ObserveWeekShoppingListUseCase
import com.khmarigou.weekdish.domain.shopping.StorePurchasesUseCase
import com.khmarigou.weekdish.feature.pantry.FakePantryRepository
import com.khmarigou.weekdish.feature.planner.FakeMealPlanRepository
import com.khmarigou.weekdish.feature.settings.FakeAppSettingsRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC)
    private val week = LocalDate.of(2026, 11, 30)

    private val crepes = Recipe(
        id = 1L,
        title = "Crêpes",
        baseServings = 4,
        ingredients = listOf(
            RecipeIngredient(ingredient = Ingredient(name = "Farine"), quantity = 250.0, unit = MeasurementUnit.GRAM),
            RecipeIngredient(ingredient = Ingredient(name = "Oeufs"), quantity = 4.0, unit = MeasurementUnit.PIECE),
            RecipeIngredient(ingredient = Ingredient(name = "Sel"), quantity = null, unit = MeasurementUnit.NONE)
        )
    )

    private class Fixture(
        val viewModel: ShoppingViewModel,
        val mealPlan: FakeMealPlanRepository,
        val pantry: FakePantryRepository,
        val shopping: FakeShoppingRepository,
        val settings: FakeAppSettingsRepository
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.createFixture(settings: FakeAppSettingsRepository = FakeAppSettingsRepository()): Fixture {
        val recipeRepository = mockk<RecipeRepository> {
            every { observeRecipes() } returns MutableStateFlow(listOf(crepes))
            every { observeAllTags() } returns flowOf(emptyList())
        }
        val mealPlan = FakeMealPlanRepository(mapOf(1L to "Crêpes"))
        val pantry = FakePantryRepository()
        val shopping = FakeShoppingRepository()
        val viewModel = ShoppingViewModel(
            observeWeekShoppingList = ObserveWeekShoppingListUseCase(mealPlan, recipeRepository, pantry, shopping),
            shoppingRepository = shopping,
            storePurchases = StorePurchasesUseCase(pantry, shopping),
            clock = clock,
            settingsRepository = settings
        )
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        return Fixture(viewModel, mealPlan, pantry, shopping, settings)
    }

    @Test
    fun `picking a date shows its week and the shortcut comes back to the current one`() = runTest {
        val viewModel = createFixture().viewModel
        assertEquals(LocalDate.of(2026, 12, 2), viewModel.uiState.value.today)

        viewModel.onDateSelected(LocalDate.of(2027, 1, 17))
        advanceUntilIdle()
        assertEquals(LocalDate.of(2027, 1, 11), viewModel.uiState.value.weekStart)
        assertFalse(viewModel.uiState.value.isCurrentWeek)

        viewModel.onGoToCurrentWeek()
        advanceUntilIdle()
        assertEquals(week, viewModel.uiState.value.weekStart)
        assertTrue(viewModel.uiState.value.isCurrentWeek)
    }

    @Test
    fun `hidden planner and pantry tabs leave the plan and the stock out, and count again once shown`() = runTest {
        val fixture = createFixture(FakeAppSettingsRepository(AppSettings(hiddenTabs = setOf(OptionalTab.PLANNER))))
        val state = fixture.viewModel.uiState
        fixture.mealPlan.setMeal(week, MealSlot(DayOfWeek.MONDAY, MealType.DINNER), 1L, locked = false)
        fixture.pantry.addItem(PantryItem(ingredient = Ingredient(name = "Sel"), quantity = null, unit = MeasurementUnit.NONE))
        advanceUntilIdle()
        assertFalse(state.value.usesPlanner)
        assertFalse(state.value.hasPlannedMeals)
        assertTrue(state.value.rows.isEmpty())

        fixture.settings.setTabVisible(OptionalTab.PLANNER, visible = true)
        advanceUntilIdle()
        assertEquals(listOf("Farine", "Oeufs"), state.value.rows.map { it.name })

        fixture.settings.setTabVisible(OptionalTab.PANTRY, visible = false)
        advanceUntilIdle()
        assertFalse(state.value.usesPantry)
        assertEquals(listOf("Farine", "Oeufs", "Sel"), state.value.rows.map { it.name })
    }

    @Test
    fun `without the pantry tab, checked items are cleared from the list instead of stored`() = runTest {
        val fixture = createFixture(FakeAppSettingsRepository(AppSettings(hiddenTabs = setOf(OptionalTab.PANTRY))))
        val state = fixture.viewModel.uiState
        fixture.mealPlan.setMeal(week, MealSlot(DayOfWeek.MONDAY, MealType.DINNER), 1L, locked = false)
        fixture.viewModel.onNewItemTextChange("2 citrons")
        fixture.viewModel.onAddManualItem()
        advanceUntilIdle()
        fixture.viewModel.onToggleRow(state.value.rows.first { it.name == "Farine" })
        fixture.viewModel.onToggleRow(state.value.rows.first { it.name == "citrons" })
        advanceUntilIdle()

        fixture.viewModel.onStorePurchases()
        advanceUntilIdle()

        assertEquals(listOf("Oeufs", "Sel"), state.value.rows.map { it.name })
        assertEquals(ShoppingMessage.Cleared(2), state.value.message)
        assertTrue(fixture.pantry.items.value.isEmpty())

        // More servings bring the flour back, not already checked.
        fixture.mealPlan.updateWeekSettings(week, 4, emptySet())
        advanceUntilIdle()
        assertFalse(state.value.rows.first { it.name == "Farine" }.checked)
    }

    @Test
    fun `computes the week list from planned meals and updates with plan and stock`() = runTest {
        val fixture = createFixture()
        val state = fixture.viewModel.uiState
        assertFalse(state.value.hasPlannedMeals)
        assertTrue(state.value.rows.isEmpty())

        fixture.mealPlan.setMeal(week, MealSlot(DayOfWeek.MONDAY, MealType.DINNER), 1L, locked = false, servingsOverride = 8)
        advanceUntilIdle()
        assertTrue(state.value.hasPlannedMeals)
        assertEquals(listOf("Farine", "Oeufs", "Sel"), state.value.rows.map { it.name })
        assertEquals(500.0, state.value.rows.first { it.name == "Farine" }.quantity)

        fixture.pantry.addItem(PantryItem(ingredient = Ingredient(name = "farine"), quantity = 1.0, unit = MeasurementUnit.KILOGRAM))
        fixture.pantry.addItem(PantryItem(ingredient = Ingredient(name = "Sel"), quantity = null, unit = MeasurementUnit.NONE))
        advanceUntilIdle()
        assertEquals(listOf("Oeufs"), state.value.rows.map { it.name })
    }

    @Test
    fun `checked lines go to the bottom and stay checked when quantities change`() = runTest {
        val fixture = createFixture()
        fixture.mealPlan.setMeal(week, MealSlot(DayOfWeek.MONDAY, MealType.DINNER), 1L, locked = false)
        advanceUntilIdle()
        val state = fixture.viewModel.uiState

        fixture.viewModel.onToggleRow(state.value.rows.first { it.name == "Farine" })
        advanceUntilIdle()
        assertEquals(listOf("Oeufs", "Sel", "Farine"), state.value.rows.map { it.name })
        assertTrue(state.value.rows.last().checked)

        // Doubling the servings recomputes the quantity without losing the check mark.
        fixture.mealPlan.updateWeekSettings(week, 4, emptySet())
        advanceUntilIdle()
        val flour = state.value.rows.first { it.name == "Farine" }
        assertEquals(250.0, flour.quantity)
        assertTrue(flour.checked)

        fixture.viewModel.onToggleRow(flour)
        advanceUntilIdle()
        assertFalse(state.value.rows.first { it.name == "Farine" }.checked)
    }

    @Test
    fun `manual items are parsed, toggled and deleted`() = runTest {
        val fixture = createFixture()
        val state = fixture.viewModel.uiState

        fixture.viewModel.onNewItemTextChange("   ")
        fixture.viewModel.onAddManualItem()
        advanceUntilIdle()
        assertTrue(state.value.rows.isEmpty())

        fixture.viewModel.onNewItemTextChange("2 citrons (bio)")
        fixture.viewModel.onAddManualItem()
        advanceUntilIdle()
        val lemon = state.value.rows.single()
        assertTrue(lemon.isManual)
        assertEquals("citrons (bio)", lemon.name)
        assertEquals(2.0, lemon.quantity)
        assertEquals("", state.value.newItemText)

        fixture.viewModel.onToggleRow(lemon)
        advanceUntilIdle()
        assertTrue(state.value.rows.single().checked)

        fixture.viewModel.onRemoveRow(state.value.rows.single())
        advanceUntilIdle()
        assertTrue(state.value.rows.isEmpty())
    }

    @Test
    fun `a recipe line can be removed, comes back with more servings and can be restored`() = runTest {
        val fixture = createFixture()
        val state = fixture.viewModel.uiState
        fixture.mealPlan.setMeal(week, MealSlot(DayOfWeek.MONDAY, MealType.DINNER), 1L, locked = false)
        advanceUntilIdle()

        fixture.viewModel.onRemoveRow(state.value.rows.first { it.name == "Farine" })
        advanceUntilIdle()
        assertEquals(listOf("Oeufs", "Sel"), state.value.rows.map { it.name })
        assertEquals(ShoppingMessage.Removed("Farine"), state.value.message)

        // More servings need more flour: the removed line comes back, then goes again with the servings.
        val servings = fixture.mealPlan.weeks.value.getValue(week).defaultServings
        fixture.mealPlan.updateWeekSettings(week, servings * 2, emptySet())
        advanceUntilIdle()
        assertEquals(listOf("Farine", "Oeufs", "Sel"), state.value.rows.map { it.name })
        fixture.mealPlan.updateWeekSettings(week, servings, emptySet())
        advanceUntilIdle()
        assertEquals(listOf("Oeufs", "Sel"), state.value.rows.map { it.name })

        fixture.viewModel.onUndoRemove()
        advanceUntilIdle()
        assertEquals(listOf("Farine", "Oeufs", "Sel"), state.value.rows.map { it.name })

        // Only the week where it was removed is affected.
        fixture.viewModel.onRemoveRow(state.value.rows.first { it.name == "Farine" })
        advanceUntilIdle()
        assertEquals(setOf(week to "farine|MASS"), fixture.shopping.removed.value.keys)
    }

    @Test
    fun `a removed line comes back when the recipe is planned again on another day`() = runTest {
        val fixture = createFixture()
        val state = fixture.viewModel.uiState
        fixture.mealPlan.setMeal(week, MealSlot(DayOfWeek.MONDAY, MealType.DINNER), 1L, locked = false)
        advanceUntilIdle()
        val removedFlour = state.value.rows.first { it.name == "Farine" }
        fixture.viewModel.onRemoveRow(removedFlour)
        advanceUntilIdle()
        fixture.viewModel.onRemoveRow(state.value.rows.first { it.name == "Sel" })
        advanceUntilIdle()
        assertEquals(listOf("Oeufs"), state.value.rows.map { it.name })

        fixture.mealPlan.setMeal(week, MealSlot(DayOfWeek.TUESDAY, MealType.DINNER), 1L, locked = false)
        advanceUntilIdle()

        val flour = state.value.rows.first { it.name == "Farine" }
        assertEquals(2 * (removedFlour.quantity ?: 0.0), flour.quantity ?: 0.0, 1e-6)
        // A line without quantity cannot be needed "more": it stays removed.
        assertEquals(listOf("Farine", "Oeufs"), state.value.rows.map { it.name })

        // Back to the need it was removed at: hidden again.
        fixture.mealPlan.removeMeal(fixture.mealPlan.weeks.value.getValue(week).meals.last().id)
        advanceUntilIdle()
        assertEquals(listOf("Oeufs"), state.value.rows.map { it.name })
    }

    @Test
    fun `removing every line shows an empty list instead of everything in stock`() = runTest {
        val fixture = createFixture()
        val state = fixture.viewModel.uiState
        fixture.mealPlan.setMeal(week, MealSlot(DayOfWeek.MONDAY, MealType.DINNER), 1L, locked = false)
        advanceUntilIdle()

        state.value.rows.toList().forEach {
            fixture.viewModel.onRemoveRow(it)
            advanceUntilIdle()
        }

        assertTrue(state.value.rows.isEmpty())
        assertTrue(state.value.hasRemovedNeeds)
    }

    @Test
    fun `a removed manual item can be restored`() = runTest {
        val fixture = createFixture()
        val state = fixture.viewModel.uiState
        fixture.viewModel.onNewItemTextChange("2 citrons")
        fixture.viewModel.onAddManualItem()
        advanceUntilIdle()

        fixture.viewModel.onRemoveRow(state.value.rows.single())
        advanceUntilIdle()
        assertTrue(state.value.rows.isEmpty())

        fixture.viewModel.onUndoRemove()
        advanceUntilIdle()
        val restored = state.value.rows.single()
        assertEquals("citrons", restored.name)
        assertEquals(2.0, restored.quantity)
    }

    @Test
    fun `each week keeps its own list`() = runTest {
        val fixture = createFixture()
        val state = fixture.viewModel.uiState
        fixture.viewModel.onNewItemTextChange("Café")
        fixture.viewModel.onAddManualItem()
        advanceUntilIdle()
        assertEquals(1, state.value.rows.size)

        fixture.viewModel.onNextWeek()
        advanceUntilIdle()
        assertEquals(week.plusWeeks(1), state.value.weekStart)
        assertFalse(state.value.isCurrentWeek)
        assertTrue(state.value.rows.isEmpty())

        fixture.viewModel.onGoToCurrentWeek()
        advanceUntilIdle()
        assertEquals(1, state.value.rows.size)
    }

    @Test
    fun `storing purchases moves checked lines into the pantry and clears them`() = runTest {
        val fixture = createFixture()
        fixture.mealPlan.setMeal(week, MealSlot(DayOfWeek.MONDAY, MealType.DINNER), 1L, locked = false, servingsOverride = 4)
        fixture.viewModel.onNewItemTextChange("2 citrons")
        fixture.viewModel.onAddManualItem()
        advanceUntilIdle()
        val state = fixture.viewModel.uiState
        assertEquals(listOf("Crêpes"), state.value.rows.first { it.name == "Farine" }.recipeTitles)

        fixture.viewModel.onToggleRow(state.value.rows.first { it.name == "Farine" })
        fixture.viewModel.onToggleRow(state.value.rows.first { it.name == "citrons" })
        fixture.viewModel.onToggleRow(state.value.rows.first { it.name == "Sel" })
        advanceUntilIdle()
        assertEquals(3, state.value.checkedCount)

        fixture.viewModel.onStorePurchases()
        advanceUntilIdle()

        // Flour and salt are now covered by the pantry, the manual lemons are gone: only eggs remain.
        assertEquals(listOf("Oeufs"), state.value.rows.map { it.name })
        assertEquals(0, state.value.checkedCount)
        assertEquals(ShoppingMessage.Stored(3), state.value.message)
        assertTrue(fixture.shopping.checks.value.isEmpty())

        val pantry = fixture.pantry.items.value
        assertEquals(setOf("Farine", "citrons", "Sel"), pantry.map { it.ingredient.name }.toSet())
        assertEquals(250.0, pantry.first { it.ingredient.name == "Farine" }.quantity)
        assertEquals(MeasurementUnit.GRAM, pantry.first { it.ingredient.name == "Farine" }.unit)

        fixture.viewModel.onMessageShown()
        advanceUntilIdle()
        assertEquals(null, state.value.message)
    }

    @Test
    fun `storing purchases merges with existing stock`() = runTest {
        val fixture = createFixture()
        fixture.pantry.addItem(PantryItem(ingredient = Ingredient(name = "Oeufs"), quantity = 1.0, unit = MeasurementUnit.PIECE))
        fixture.mealPlan.setMeal(week, MealSlot(DayOfWeek.MONDAY, MealType.DINNER), 1L, locked = false, servingsOverride = 4)
        advanceUntilIdle()
        val state = fixture.viewModel.uiState
        val eggs = state.value.rows.first { it.name == "Oeufs" }
        assertEquals(3.0, eggs.quantity)

        fixture.viewModel.onToggleRow(eggs)
        advanceUntilIdle()
        fixture.viewModel.onStorePurchases()
        advanceUntilIdle()

        assertEquals(4.0, fixture.pantry.items.value.single { it.ingredient.name == "Oeufs" }.quantity)
        assertTrue(state.value.rows.none { it.name == "Oeufs" })
    }
}
