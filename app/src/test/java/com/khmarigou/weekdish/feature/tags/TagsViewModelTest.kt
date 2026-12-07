package com.khmarigou.weekdish.feature.tags

import com.khmarigou.weekdish.domain.model.RecipeTag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TagsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val dessert = RecipeTag("Dessert", 12)
    private val party = RecipeTag("Fête")
    private val repository = FakeTagRepository(listOf(dessert, party), defaults = listOf("Fête"))

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.createViewModel(): TagsViewModel {
        val viewModel = TagsViewModel(repository)
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        return viewModel
    }

    private fun names() = repository.tags.value.map { it.name }

    @Test
    fun `adding cleans the name and empties the field`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.onInputChange("  Plat   froid ")
        viewModel.onAddTag()
        advanceUntilIdle()

        assertEquals(listOf("Dessert", "Fête", "Plat froid"), names())
        assertEquals("", viewModel.uiState.value.input)
    }

    @Test
    fun `a name already in the list is refused until it is changed`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.onInputChange("dessert")
        viewModel.onAddTag()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.inputAlreadyExists)
        assertEquals(2, names().size)

        viewModel.onInputChange("desserts")
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.inputAlreadyExists)
    }

    @Test
    fun `only a used tag asks before being deleted`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.onDeleteClick(party)
        advanceUntilIdle()
        assertEquals(listOf("Dessert"), names())
        assertTrue(viewModel.uiState.value.canRestoreDefaults)

        viewModel.onDeleteClick(dessert)
        advanceUntilIdle()
        assertEquals(dessert, viewModel.uiState.value.pendingDelete)
        assertEquals(listOf("Dessert"), names())

        viewModel.onConfirmDelete()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.pendingDelete)
        assertEquals(emptyList<String>(), names())
    }

    @Test
    fun `renaming onto another tag offers a merge, changing the case does not`() = runTest(testDispatcher) {
        val viewModel = createViewModel()

        viewModel.onRenameClick(party)
        viewModel.onRenameTextChange("FÊTE")
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.rename?.mergeInto)

        viewModel.onRenameTextChange(" dessert ")
        advanceUntilIdle()
        assertEquals("Dessert", viewModel.uiState.value.rename?.mergeInto)

        viewModel.onConfirmRename()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.rename)
        assertEquals(listOf("Dessert"), names())
    }

    @Test
    fun `a failure is reported`() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        repository.failure = IOException("disk full")

        viewModel.onDeleteClick(party)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showError)
    }
}
