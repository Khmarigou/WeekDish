package com.khmarigou.weekdish.feature.pantry

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.feature.shopping.FakeShoppingRepository
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.PantryItem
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class PantryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `adding a line parses it and merges with a compatible item`() = runTest {
        val repository = FakePantryRepository(
            listOf(
                PantryItem(
                    id = 1L,
                    ingredient = Ingredient(name = "Farine"),
                    quantity = 1.0,
                    unit = MeasurementUnit.KILOGRAM
                )
            )
        )
        val viewModel = PantryViewModel(repository, FakeShoppingRepository(), testClock)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onAddClick()
        viewModel.onEditorTextChange("200 g de farine")
        advanceUntilIdle()
        val preview = requireNotNull(viewModel.uiState.value.editor?.preview)
        assertEquals(200.0, requireNotNull(preview.quantity), 0.0)
        assertEquals(MeasurementUnit.GRAM, preview.unit)
        assertEquals("farine", preview.name)

        viewModel.onSave()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.editor)
        assertEquals(1, state.items.size)
        assertEquals(1.2, requireNotNull(state.items.single().quantity), 0.0001)
    }

    @Test
    fun `blank line shows an error and keeps the editor open`() = runTest {
        val viewModel = PantryViewModel(FakePantryRepository(), FakeShoppingRepository(), testClock)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onAddClick()
        viewModel.onEditorTextChange("   ")
        viewModel.onSave()
        advanceUntilIdle()

        val editor = requireNotNull(viewModel.uiState.value.editor)
        assertTrue(editor.showEmptyError)
        assertTrue(viewModel.uiState.value.items.isEmpty())
    }

    @Test
    fun `editing an item prefills the line and updates quantity and expiry`() = runTest {
        val milk = PantryItem(
            id = 4L,
            ingredient = Ingredient(name = "Lait"),
            quantity = 1.0,
            unit = MeasurementUnit.LITER
        )
        val repository = FakePantryRepository(listOf(milk))
        val viewModel = PantryViewModel(repository, FakeShoppingRepository(), testClock)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onItemClick(milk)
        advanceUntilIdle()
        val editor = requireNotNull(viewModel.uiState.value.editor)
        assertTrue(editor.isEditing)
        assertEquals("1 l Lait", editor.text)

        viewModel.onEditorTextChange("50 cl de lait (demi-écrémé)")
        viewModel.onExpiryDateChange(LocalDate.of(2026, 12, 15))
        viewModel.onSave()
        advanceUntilIdle()

        val updated = repository.items.value.single()
        assertEquals(4L, updated.id)
        assertEquals(50.0, requireNotNull(updated.quantity), 0.0)
        assertEquals(MeasurementUnit.CENTILITER, updated.unit)
        assertEquals("lait (demi-écrémé)", updated.ingredient.name)
        assertEquals(LocalDate.of(2026, 12, 15), updated.expiryDate)
    }

    @Test
    fun `delete removes the item and storage failure keeps the editor with an error`() = runTest {
        val rice = PantryItem(
            id = 2L,
            ingredient = Ingredient(name = "Riz"),
            quantity = 500.0,
            unit = MeasurementUnit.GRAM
        )
        val repository = FakePantryRepository(listOf(rice))
        val viewModel = PantryViewModel(repository, FakeShoppingRepository(), testClock)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onItemClick(rice)
        repository.failNextWrite = true
        viewModel.onDelete()
        advanceUntilIdle()
        val failedEditor = requireNotNull(viewModel.uiState.value.editor)
        assertTrue(failedEditor.showSaveError)
        assertFalse(failedEditor.isSaving)
        assertEquals(1, repository.items.value.size)

        viewModel.onDelete()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.editor)
        assertTrue(viewModel.uiState.value.items.isEmpty())
    }

    @Test
    fun `dismissing the editor closes it`() = runTest {
        val viewModel = PantryViewModel(FakePantryRepository(), FakeShoppingRepository(), testClock)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onAddClick()
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.editor)

        viewModel.onDismissEditor()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.editor)
    }

    @Test
    fun `search ignores case and accents and keeps the full pantry count`() = runTest {
        val repository = FakePantryRepository(
            listOf(
                PantryItem(id = 1L, ingredient = Ingredient(name = "Crème fraîche"), quantity = 20.0, unit = MeasurementUnit.CENTILITER),
                PantryItem(id = 2L, ingredient = Ingredient(name = "Farine"), quantity = 1.0, unit = MeasurementUnit.KILOGRAM)
            )
        )
        val viewModel = PantryViewModel(repository, FakeShoppingRepository(), testClock)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onSearchQueryChange("  CREME ")
        advanceUntilIdle()
        var state = viewModel.uiState.value
        assertEquals(listOf(1L), state.items.map { it.id })
        assertTrue(state.hasAnyItems)

        viewModel.onSearchQueryChange("chocolat")
        advanceUntilIdle()
        state = viewModel.uiState.value
        assertTrue(state.items.isEmpty())
        assertTrue(state.hasAnyItems)

        viewModel.onSearchQueryChange("")
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.items.size)
    }
}
