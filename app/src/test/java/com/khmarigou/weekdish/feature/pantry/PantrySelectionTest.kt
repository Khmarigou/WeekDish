package com.khmarigou.weekdish.feature.pantry

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.domain.planner.startOfWeek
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class PantrySelectionTest {

    private val items = listOf(
        PantryItem(1L, Ingredient(name = "farine"), 1.5, MeasurementUnit.KILOGRAM),
        PantryItem(2L, Ingredient(name = "lait"), 1.0, MeasurementUnit.LITER, LocalDate.of(2026, 12, 12)),
        PantryItem(3L, Ingredient(name = "riz"), null, MeasurementUnit.NONE)
    )
    private val pantry = FakePantryRepository(items)
    private val shopping = FakeShoppingRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `taps check or uncheck products and unchecking the last one ends the selection`() = runTest {
        val vm = pantryViewModel(pantry, shopping)
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()

        vm.onSelectionChange(setOf(1L))
        advanceUntilIdle()
        vm.onToggleSelection(2L)
        advanceUntilIdle()
        assertEquals(setOf(1L, 2L), vm.uiState.value.selectedItemIds)

        vm.onToggleSelection(1L)
        advanceUntilIdle()
        vm.onToggleSelection(2L)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSelectionMode)
    }

    @Test
    fun `starting a selection closes the open editor`() = runTest {
        val vm = pantryViewModel(pantry, shopping)
        vm.uiState.launchIn(backgroundScope)
        vm.onItemClick(items[0])
        vm.onSelectionChange(setOf(2L))
        advanceUntilIdle()
        assertNull(vm.uiState.value.editor)
    }

    @Test
    fun `select all follows the search and a product deleted elsewhere leaves the selection`() = runTest {
        val vm = pantryViewModel(pantry, shopping)
        vm.uiState.launchIn(backgroundScope)
        vm.onSearchQueryChange("r")
        advanceUntilIdle()
        vm.onSelectAll()
        advanceUntilIdle()
        assertEquals(setOf(1L, 3L), vm.uiState.value.selectedItemIds)

        pantry.deleteItem(1L)
        advanceUntilIdle()
        assertEquals(setOf(3L), vm.uiState.value.selectedItemIds)

        vm.onClearSelection()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSelectionMode)
    }

    @Test
    fun `deleting the selection can be undone`() = runTest {
        val vm = pantryViewModel(pantry, shopping)
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        vm.onSelectionChange(setOf(1L, 2L))
        advanceUntilIdle()

        vm.onDeleteSelection()
        advanceUntilIdle()
        assertEquals(listOf(items[2]), pantry.items.value)
        assertFalse(vm.uiState.value.isSelectionMode)
        val message = vm.uiState.value.message as PantryMessage.SelectionDeleted

        vm.onUndoDelete(message.items)
        advanceUntilIdle()
        assertEquals(items, pantry.items.value)
        assertFalse(vm.uiState.value.isSelectionMode)
    }

    @Test
    fun `a failed deletion keeps the selection and shows an error`() = runTest {
        val vm = pantryViewModel(pantry, shopping)
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        vm.onSelectionChange(setOf(1L, 2L))
        advanceUntilIdle()
        pantry.failNextWrite = true

        vm.onDeleteSelection()
        advanceUntilIdle()
        assertEquals(items, pantry.items.value)
        assertEquals(setOf(1L, 2L), vm.uiState.value.selectedItemIds)
        assertEquals(PantryMessage.Error, vm.uiState.value.message)
    }

    @Test
    fun `the selection goes on this week's shopping list, once even when tapped twice`() = runTest {
        val vm = pantryViewModel(pantry, shopping)
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        vm.onSelectionChange(setOf(1L, 3L))
        advanceUntilIdle()

        vm.onAddSelectionToShoppingList()
        vm.onAddSelectionToShoppingList()
        advanceUntilIdle()
        val listed = shopping.manualItems.value[LocalDate.now(testClock).startOfWeek()].orEmpty()
        assertEquals(listOf("farine", "riz"), listed.map { it.name })
        assertEquals(PantryMessage.SelectionAddedToShopping(added = 2, alreadyListed = 0), vm.uiState.value.message)
        assertFalse(vm.uiState.value.isSelectionMode)
        assertEquals(items, pantry.items.value)
    }
}
