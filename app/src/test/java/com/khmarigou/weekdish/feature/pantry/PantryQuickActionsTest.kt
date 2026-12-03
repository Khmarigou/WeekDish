package com.khmarigou.weekdish.feature.pantry

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.feature.shopping.FakeShoppingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class PantryQuickActionsTest {

    private val testDispatcher = StandardTestDispatcher()
    private val flour = PantryItem(id = 1L, ingredient = Ingredient(name = "farine"), quantity = 1.5, unit = MeasurementUnit.KILOGRAM)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `an amount is added to the stored quantity and saved at once`() = runTest {
        val pantry = FakePantryRepository(listOf(flour))
        val viewModel = PantryViewModel(pantry, FakeShoppingRepository(), testClock)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onItemClick(flour)
        viewModel.onAddQuantityTextChange("500 g")
        viewModel.onAddQuantity()
        advanceUntilIdle()

        val updated = pantry.items.value.single()
        assertEquals(2.0, requireNotNull(updated.quantity), 0.0001)
        assertEquals(MeasurementUnit.KILOGRAM, updated.unit)
        assertNull(viewModel.uiState.value.editor)
        assertEquals(PantryMessage.QuantityAdded("farine", "2 kg"), viewModel.uiState.value.message)
    }

    @Test
    fun `spoons added to a product kept in grams are weighed first`() = runTest {
        val sugar = PantryItem(id = 4L, ingredient = Ingredient(name = "sucre"), quantity = 100.0, unit = MeasurementUnit.GRAM)
        val pantry = FakePantryRepository(listOf(sugar))
        val viewModel = PantryViewModel(pantry, FakeShoppingRepository(), testClock)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onItemClick(sugar)
        viewModel.onAddQuantityTextChange("2 c. à soupe")
        viewModel.onAddQuantity()
        advanceUntilIdle()

        val updated = pantry.items.value.single()
        assertEquals(125.0, requireNotNull(updated.quantity), 0.0001)
        assertEquals(MeasurementUnit.GRAM, updated.unit)
    }

    @Test
    fun `an amount without unit uses the product's unit`() = runTest {
        val eggs = PantryItem(id = 2L, ingredient = Ingredient(name = "œufs"), quantity = 4.0, unit = MeasurementUnit.PIECE)
        val pantry = FakePantryRepository(listOf(eggs))
        val viewModel = PantryViewModel(pantry, FakeShoppingRepository(), testClock)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onItemClick(eggs)
        viewModel.onAddQuantityTextChange("6")
        viewModel.onAddQuantity()
        advanceUntilIdle()

        assertEquals(10.0, requireNotNull(pantry.items.value.single().quantity), 0.0001)
    }

    @Test
    fun `a product without quantity takes the added amount`() = runTest {
        val salt = PantryItem(id = 3L, ingredient = Ingredient(name = "sel"), quantity = null, unit = MeasurementUnit.NONE)
        val pantry = FakePantryRepository(listOf(salt))
        val viewModel = PantryViewModel(pantry, FakeShoppingRepository(), testClock)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onItemClick(salt)
        viewModel.onAddQuantityTextChange("1 kg")
        viewModel.onAddQuantity()
        advanceUntilIdle()

        val updated = pantry.items.value.single()
        assertEquals(1.0, requireNotNull(updated.quantity), 0.0001)
        assertEquals(MeasurementUnit.KILOGRAM, updated.unit)
    }

    @Test
    fun `invalid or incompatible amounts keep the editor open with an error`() = runTest {
        val pantry = FakePantryRepository(listOf(flour))
        val viewModel = PantryViewModel(pantry, FakeShoppingRepository(), testClock)
        viewModel.uiState.launchIn(backgroundScope)
        viewModel.onItemClick(flour)

        viewModel.onAddQuantityTextChange("beaucoup")
        viewModel.onAddQuantity()
        advanceUntilIdle()
        assertEquals(AddQuantityError.INVALID, viewModel.uiState.value.editor?.addQuantityError)

        viewModel.onAddQuantityTextChange("2 sachets")
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.editor?.addQuantityError)
        viewModel.onAddQuantity()
        advanceUntilIdle()
        assertEquals(AddQuantityError.INCOMPATIBLE_UNIT, viewModel.uiState.value.editor?.addQuantityError)

        assertEquals(1.5, requireNotNull(pantry.items.value.single().quantity), 0.0001)
    }

    @Test
    fun `a product is put back on this week's shopping list`() = runTest {
        val shopping = FakeShoppingRepository()
        val viewModel = PantryViewModel(FakePantryRepository(listOf(flour)), shopping, testClock)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onItemClick(flour)
        viewModel.onAddToShoppingList()
        advanceUntilIdle()

        val added = shopping.manualItems.value.getValue(LocalDate.of(2026, 11, 30)).single()
        assertEquals("farine", added.name)
        assertNull(added.quantity)
        assertNull(viewModel.uiState.value.editor)
        assertEquals(PantryMessage.AddedToShopping("farine"), viewModel.uiState.value.message)

        viewModel.onMessageShown()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `typing the quantity after the name fills it in`() = runTest {
        val pantry = FakePantryRepository()
        val viewModel = PantryViewModel(pantry, FakeShoppingRepository(), testClock)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onAddClick()
        viewModel.onEditorTextChange("Farine 100g")
        viewModel.onSave()
        advanceUntilIdle()

        // Regression: it used to be saved as a product named "Farine 100g" without quantity.
        val saved = pantry.items.value.single()
        assertEquals("Farine", saved.ingredient.name)
        assertEquals(100.0, requireNotNull(saved.quantity), 0.0001)
        assertEquals(MeasurementUnit.GRAM, saved.unit)
    }

    @Test
    fun `a quantity to buy can be given, in any unit or in the product's one`() = runTest {
        val shopping = FakeShoppingRepository()
        val viewModel = PantryViewModel(FakePantryRepository(listOf(flour)), shopping, testClock)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onItemClick(flour)
        viewModel.onToggleShoppingForm()
        advanceUntilIdle()
        assertEquals(true, viewModel.uiState.value.editor?.showShoppingForm)
        viewModel.onShoppingQuantityTextChange("500 g")
        viewModel.onAddToShoppingList()
        advanceUntilIdle()

        viewModel.onItemClick(flour)
        viewModel.onShoppingQuantityTextChange("2")
        viewModel.onAddToShoppingList()
        advanceUntilIdle()

        val added = shopping.manualItems.value.getValue(LocalDate.of(2026, 11, 30))
        assertEquals(500.0, requireNotNull(added[0].quantity), 0.0001)
        assertEquals(MeasurementUnit.GRAM, added[0].unit)
        assertEquals(2.0, requireNotNull(added[1].quantity), 0.0001)
        assertEquals(MeasurementUnit.KILOGRAM, added[1].unit)
        assertEquals(PantryMessage.AddedToShopping("farine", "2 kg"), viewModel.uiState.value.message)
    }

    @Test
    fun `an unreadable quantity to buy keeps the form open with an error`() = runTest {
        val shopping = FakeShoppingRepository()
        val viewModel = PantryViewModel(FakePantryRepository(listOf(flour)), shopping, testClock)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onItemClick(flour)
        viewModel.onShoppingQuantityTextChange("un peu")
        viewModel.onAddToShoppingList()
        advanceUntilIdle()

        assertEquals(true, viewModel.uiState.value.editor?.showShoppingQuantityError)
        assertTrue(shopping.manualItems.value.isEmpty())
    }
}
