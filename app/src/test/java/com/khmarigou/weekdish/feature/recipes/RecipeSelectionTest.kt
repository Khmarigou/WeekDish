package com.khmarigou.weekdish.feature.recipes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.SELECTION_COUNT_TAG
import com.khmarigou.weekdish.data.remote.PendingRecipeImportStore
import com.khmarigou.weekdish.data.share.IncomingRecipeContent
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.repository.RecipeImageStore
import com.khmarigou.weekdish.domain.repository.RecipePdfExporter
import com.khmarigou.weekdish.domain.print.RecipePrintContent
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.domain.repository.RecipeSharing
import com.khmarigou.weekdish.feature.settings.FakeAppSettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import androidx.compose.ui.test.onRoot
import com.khmarigou.weekdish.domain.model.RecipeViewMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class RecipeSelectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()

    private val sample = listOf(
        Recipe(id = 1L, title = "Tarte", tags = listOf("Dessert"), imageUri = "file:///photos/tarte.jpg"),
        Recipe(id = 2L, title = "Riz cantonais"),
        Recipe(id = 3L, title = "Crumble", tags = listOf("Dessert"))
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        repository: RecipeRepository,
        imageStore: RecipeImageStore = mockk(relaxed = true),
        sharing: RecipeSharing = mockk(),
        pdfExporter: RecipePdfExporter = mockk()
    ) = RecipesViewModel(
        repository, mockk(), PendingRecipeImportStore(), FakeAppSettingsRepository(), sharing,
        IncomingRecipeContent(), mockk(), imageStore, mockk(relaxed = true), pdfExporter
    )

    private fun repository(recipes: MutableStateFlow<List<Recipe>> = MutableStateFlow(sample)) =
        mockk<RecipeRepository>(relaxUnitFun = true) {
            every { observeRecipes() } returns recipes
            every { observeAllTags() } returns flowOf(listOf("Dessert"))
        }

    @Test
    fun `a long press starts the selection and taps check or uncheck recipes`() = runTest {
        val vm = viewModel(repository())
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSelectionMode)

        vm.onRecipeSelectionChange(setOf(1L))
        vm.onToggleRecipeSelection(2L)
        advanceUntilIdle()
        assertEquals(setOf(1L, 2L), vm.uiState.value.selectedRecipeIds)

        vm.onToggleRecipeSelection(1L)
        vm.onToggleRecipeSelection(2L)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSelectionMode)
    }

    @Test
    fun `select all takes only the recipes shown by the filter`() = runTest {
        val vm = viewModel(repository())
        vm.uiState.launchIn(backgroundScope)
        vm.onTagSelected("Dessert")
        advanceUntilIdle()

        vm.onRecipeSelectionChange(setOf(1L))
        vm.onSelectAllRecipes()
        advanceUntilIdle()
        assertEquals(setOf(1L, 3L), vm.uiState.value.selectedRecipeIds)

        vm.onClearSelection()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.selectedRecipeIds.isEmpty())
    }

    @Test
    fun `a selected recipe deleted elsewhere leaves the selection`() = runTest {
        val recipes = MutableStateFlow(sample)
        val vm = viewModel(repository(recipes))
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        vm.onRecipeSelectionChange(setOf(1L, 2L))
        advanceUntilIdle()

        recipes.value = sample.drop(1)
        advanceUntilIdle()
        assertEquals(setOf(2L), vm.uiState.value.selectedRecipeIds)
    }

    @Test
    fun `deleting the selection asks first, then removes recipes and their photos`() = runTest {
        val recipes = MutableStateFlow(sample)
        val repository = repository(recipes)
        coEvery { repository.deleteRecipes(any()) } coAnswers {
            val ids = firstArg<Collection<Long>>()
            recipes.value = recipes.value.filterNot { it.id in ids }
        }
        val imageStore = mockk<RecipeImageStore>(relaxed = true)
        val vm = viewModel(repository, imageStore)
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        vm.onRecipeSelectionChange(setOf(1L, 3L))
        vm.onRequestDeleteSelection()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showDeleteSelectionDialog)

        vm.onConfirmDeleteSelection()
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.deleteRecipes(setOf(1L, 3L)) }
        verify { imageStore.deleteIfOwned("file:///photos/tarte.jpg") }
        val state = vm.uiState.value
        assertFalse(state.isSelectionMode)
        assertFalse(state.showDeleteSelectionDialog)
        assertEquals(setOf(1L, 3L), state.deletedRecipeIds)
        assertEquals(listOf("Riz cantonais"), state.recipes.map { it.title })

        vm.onDeletedRecipesShown()
        advanceUntilIdle()
        assertNull(vm.uiState.value.deletedRecipeIds)
    }

    @Test
    fun `a failed deletion keeps the selection and the photos`() = runTest {
        val repository = repository()
        coEvery { repository.deleteRecipes(any()) } throws IllegalStateException("disk full")
        val imageStore = mockk<RecipeImageStore>(relaxed = true)
        val vm = viewModel(repository, imageStore)
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        vm.onRecipeSelectionChange(setOf(1L))
        vm.onRequestDeleteSelection()
        vm.onConfirmDeleteSelection()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.showDeleteSelectionError)
        assertEquals(setOf(1L), vm.uiState.value.selectedRecipeIds)
        verify(exactly = 0) { imageStore.deleteIfOwned(any()) }
    }

    @Test
    fun `sharing files keeps the selection until an app is picked in the share sheet`() = runTest {
        val sharing = mockk<RecipeSharing>()
        coEvery { sharing.createShareFiles(any()) } returns listOf("content://a", "content://c")
        val vm = viewModel(repository(), sharing = sharing)
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        vm.onRecipeSelectionChange(setOf(3L))
        vm.onToggleRecipeSelection(1L)
        vm.onShareSelection(ShareFormat.WEEKDISH_FILE)
        advanceUntilIdle()

        coVerify { sharing.createShareFiles(listOf(sample[0], sample[2])) }
        assertEquals(
            SelectionShare(ShareFormat.WEEKDISH_FILE, listOf("content://a", "content://c")),
            vm.uiState.value.selectionShare
        )

        // The sheet opens, then is closed without choosing: the recipes stay selected.
        vm.onSelectionShareLaunched()
        advanceUntilIdle()
        assertNull(vm.uiState.value.selectionShare)
        assertEquals(setOf(1L, 3L), vm.uiState.value.selectedRecipeIds)

        vm.onShareTargetChosen()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSelectionMode)
    }

    @Test
    fun `sending or printing the selection puts every recipe in one PDF`() = runTest {
        val printed = mutableListOf<List<RecipePrintContent>>()
        val exporter = mockk<RecipePdfExporter> {
            coEvery { createRecipesPdf(capture(printed)) } returns "content://pdf/WeekDish - 2 recettes.pdf"
        }
        val vm = viewModel(repository(), pdfExporter = exporter)
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        vm.onRecipeSelectionChange(setOf(3L))
        vm.onToggleRecipeSelection(1L)

        vm.onShareSelection(ShareFormat.PDF)
        advanceUntilIdle()
        assertEquals(listOf("Tarte", "Crumble"), printed.single().map { it.title })
        assertEquals(ShareFormat.PDF, vm.uiState.value.selectionShare?.format)
        vm.onSelectionShareLaunched()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isSelectionMode)

        // The print screen is where the recipes go: the selection ends when it opens.
        vm.onShareSelection(ShareFormat.PRINT)
        advanceUntilIdle()
        vm.onSelectionShareLaunched()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSelectionMode)
    }

    @Test
    fun `saving the selection PDF ends the selection only once saved`() = runTest {
        val exporter = mockk<RecipePdfExporter> {
            every { fileNameFor(any<List<RecipePrintContent>>()) } returns "WeekDish - 2 recettes.pdf"
            coEvery { saveRecipesPdf(any(), any()) } throws java.io.IOException("no space") andThen Unit
        }
        val vm = viewModel(repository(), pdfExporter = exporter)
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        vm.onRecipeSelectionChange(setOf(1L))
        vm.onToggleRecipeSelection(2L)
        assertEquals("WeekDish - 2 recettes.pdf", vm.selectionPdfFileName())
        assertEquals(listOf("Tarte", "Riz cantonais"), vm.selectionTextContents().map { it.title })

        vm.onSaveSelectionPdf("content://downloads/recettes.pdf")
        advanceUntilIdle()
        assertEquals(ShareFormat.SAVE_PDF, vm.uiState.value.selectionShareError)
        assertEquals(setOf(1L, 2L), vm.uiState.value.selectedRecipeIds)

        vm.onSelectionShareErrorShown()
        vm.onSaveSelectionPdf("content://downloads/recettes.pdf")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showSelectionPdfSaved)
        assertFalse(vm.uiState.value.isSelectionMode)
        coVerify(exactly = 2) { exporter.saveRecipesPdf(match { it.size == 2 }, "content://downloads/recettes.pdf") }
    }

    @Test
    fun `a failed share keeps the selection and shows an error`() = runTest {
        val sharing = mockk<RecipeSharing>()
        coEvery { sharing.createShareFiles(any()) } throws java.io.IOException("full")
        val vm = viewModel(repository(), sharing = sharing)
        vm.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        vm.onRecipeSelectionChange(setOf(2L))
        vm.onShareSelection(ShareFormat.WEEKDISH_FILE)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(ShareFormat.WEEKDISH_FILE, state.selectionShareError)
        assertFalse(state.isPreparingSelectionShare)
        assertNull(state.selectionShare)
        assertEquals(setOf(2L), state.selectedRecipeIds)
    }

    @Test
    fun `the screen selects with a long press and toggles with taps instead of opening`() {
        var opened: Long? = null
        var confirmed = false
        var shared: ShareFormat? = null
        composeRule.setContent {
            var selected by remember { mutableStateOf(emptySet<Long>()) }
            var confirm by remember { mutableStateOf(false) }
            WeekDishTheme {
                RecipesScreenContent(
                    uiState = RecipesUiState(
                        hasAnyRecipes = true,
                        recipes = sample,
                        selectedRecipeIds = selected,
                        showDeleteSelectionDialog = confirm
                    ),
                    onSearchQueryChange = {},
                    onTagSelected = {},
                    onRecipeClick = { opened = it },
                    onAddRecipeClick = {},
                    onRecipeSelectionChange = { selected = it },
                    onToggleRecipeSelection = { selected = if (it in selected) selected - it else selected + it },
                    onRequestDeleteSelection = { confirm = true },
                    onShareSelection = { shared = it },
                    onConfirmDeleteSelection = { confirmed = true }
                )
            }
        }

        composeRule.onNodeWithText("Tarte").performTouchInput { longClick() }
        composeRule.onNodeWithTag(SELECTION_COUNT_TAG).assertTextEquals("1 sélectionnée")

        composeRule.onNodeWithText("Crumble").performClick()
        composeRule.onNodeWithTag(SELECTION_COUNT_TAG).assertTextEquals("2 sélectionnées")
        assertNull(opened)

        composeRule.onNodeWithContentDescription("Partager la sélection").performClick()
        composeRule.onNodeWithText("Envoyer en PDF").assertIsDisplayed()
        composeRule.onNodeWithText("Imprimer").performClick()
        assertEquals(ShareFormat.PRINT, shared)

        composeRule.onNodeWithContentDescription("Supprimer la sélection").performClick()
        composeRule.onNodeWithText("Supprimer 2 recettes ?").assertIsDisplayed()
        composeRule.onNodeWithText("Supprimer").performClick()
        assertTrue(confirmed)
    }

    @Test
    @Config(sdk = [34], qualifiers = "fr-w400dp-h800dp")
    fun `dragging over the grid selects recipes in reading order`() = assertDragSelects(RecipeViewMode.GRID)

    @Test
    @Config(sdk = [34], qualifiers = "fr-w400dp-h800dp")
    fun `dragging over the list selects the range`() = assertDragSelects(RecipeViewMode.LIST)

    private fun assertDragSelects(viewMode: RecipeViewMode) {
        val recipes = (1L..6L).map { Recipe(id = it, title = "Recette $it") }
        var selected by mutableStateOf(emptySet<Long>())
        var opened: Long? = null
        composeRule.setContent {
            WeekDishTheme {
                RecipesScreenContent(
                    uiState = RecipesUiState(
                        hasAnyRecipes = true,
                        recipes = recipes,
                        viewMode = viewMode,
                        selectedRecipeIds = selected
                    ),
                    onSearchQueryChange = {},
                    onTagSelected = {},
                    onRecipeClick = { opened = it },
                    onAddRecipeClick = {},
                    onRecipeSelectionChange = { selected = it }
                )
            }
        }
        fun centerOf(id: Long) = composeRule.onNodeWithText("Recette $id").fetchSemanticsNode().boundsInRoot.center
        val second = centerOf(2L)
        val third = centerOf(3L)
        val fourth = centerOf(4L)

        composeRule.onRoot().performTouchInput {
            down(second)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo(fourth)
        }
        composeRule.runOnIdle { assertEquals(setOf(2L, 3L, 4L), selected) }
        composeRule.onRoot().performTouchInput { moveTo(third) }
        composeRule.runOnIdle { assertEquals(setOf(2L, 3L), selected) }
        composeRule.onRoot().performTouchInput { up() }
        composeRule.runOnIdle {
            assertEquals(setOf(2L, 3L), selected)
            assertNull(opened)
        }
    }
}
