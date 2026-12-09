package com.khmarigou.weekdish.feature.recipes

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.data.remote.PendingRecipeImportStore
import com.khmarigou.weekdish.data.share.IncomingRecipe
import com.khmarigou.weekdish.data.share.IncomingRecipeContent
import com.khmarigou.weekdish.domain.model.RecipeImportResult
import com.khmarigou.weekdish.domain.repository.TextFileReader
import com.khmarigou.weekdish.domain.repository.WebRecipeImporter
import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeIngredient
import com.khmarigou.weekdish.domain.print.RecipePrintContent
import com.khmarigou.weekdish.domain.repository.InvalidSharedRecipeException
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.domain.repository.RecipePdfExporter
import com.khmarigou.weekdish.domain.repository.RecipeSharing
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailViewModel
import com.khmarigou.weekdish.feature.recipes.detail.ShareFormat
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditViewModel
import com.khmarigou.weekdish.feature.settings.FakeAppSettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import com.khmarigou.weekdish.feature.tags.FakeTagRepository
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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeShareViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()
    private val draft = ImportedRecipeDraft(title = "Tarte de Léa", tags = listOf("Dessert"))

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val recipeRepository = mockk<RecipeRepository> {
        every { observeRecipes() } returns flowOf(emptyList())
        every { observeAllTags() } returns flowOf(emptyList())
        every { observeRecipe(any()) } returns MutableStateFlow(Recipe(id = 3L, title = "Gratin"))
    }

    private fun recipesViewModel(
        sharing: RecipeSharing,
        importStore: PendingRecipeImportStore = PendingRecipeImportStore(),
        incoming: IncomingRecipeContent = IncomingRecipeContent(),
        textFiles: TextFileReader = mockk { coEvery { readText(any()) } returns null },
        importer: WebRecipeImporter = mockk(),
        screenResumed: Boolean = true
    ) = RecipesViewModel(recipeRepository, importer, importStore, FakeAppSettingsRepository(), sharing, incoming, textFiles, mockk(relaxed = true), mockk(relaxed = true))
        .apply { if (screenResumed) onScreenResumed() }

    @Test
    fun `a recipe file opens the editable preview`() = runTest {
        val sharing = mockk<RecipeSharing> { coEvery { readShareFile("content://file") } returns draft }
        val importStore = PendingRecipeImportStore()
        val viewModel = recipesViewModel(sharing, importStore)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onImportRecipeFile("content://file")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.navigateToImportedPreview)
        assertEquals(draft, importStore.consume())
    }

    @Test
    fun `a file opened from another app is imported once`() = runTest {
        val sharing = mockk<RecipeSharing> { coEvery { readShareFile("content://whatsapp/1") } returns draft }
        val importStore = PendingRecipeImportStore()
        val incoming = IncomingRecipeContent().apply { offer(IncomingRecipe.File("content://whatsapp/1")) }
        val viewModel = recipesViewModel(sharing, importStore, incoming)
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.navigateToImportedPreview)
        assertNull(incoming.pending.value)
        assertEquals(draft, importStore.consume())
    }

    @Test
    fun `an invalid file shows an error and opens nothing`() = runTest {
        val sharing = mockk<RecipeSharing> {
            coEvery { readShareFile(any()) } throws InvalidSharedRecipeException("bad")
        }
        val viewModel = recipesViewModel(sharing)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onImportRecipeFile("content://photo.jpg")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showFileImportError)
        assertFalse(viewModel.uiState.value.navigateToImportedPreview)
        viewModel.onFileImportErrorShown()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.showFileImportError)
    }

    @Test
    fun `content received while the screen is paused waits for the screen in front`() = runTest {
        val incoming = IncomingRecipeContent()
        val background = recipesViewModel(mockk(), incoming = incoming)
        background.onScreenPaused()
        val importStore = PendingRecipeImportStore()
        val shown = recipesViewModel(mockk(), importStore, incoming, screenResumed = false)
        background.uiState.launchIn(backgroundScope)
        shown.uiState.launchIn(backgroundScope)

        incoming.offer(IncomingRecipe.Text("250 g de farine\nMélanger."))
        advanceUntilIdle()
        assertFalse(background.uiState.value.navigateToImportedPreview)
        assertTrue(incoming.pending.value != null)

        shown.onScreenResumed()
        advanceUntilIdle()
        assertTrue(shown.uiState.value.navigateToImportedPreview)
        assertNull(incoming.pending.value)
    }

    @Test
    fun `a text file that is not a WeekDish file is read as a recipe`() = runTest {
        val sharing = mockk<RecipeSharing> {
            coEvery { readShareFile(any()) } throws InvalidSharedRecipeException("not a zip")
        }
        val textFiles = mockk<TextFileReader> {
            coEvery { readText("content://notes/crepes.txt") } returns "Crêpes\n250 g de farine\n4 oeufs\nMélanger le tout."
        }
        val importStore = PendingRecipeImportStore()
        val viewModel = recipesViewModel(sharing, importStore, textFiles = textFiles)
        viewModel.uiState.launchIn(backgroundScope)

        viewModel.onImportRecipeFile("content://notes/crepes.txt")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.navigateToImportedPreview)
        val imported = importStore.consume()
        assertEquals("Crêpes", imported?.title)
        assertEquals(listOf("250 g de farine", "4 oeufs"), imported?.rawIngredientLines)
    }

    @Test
    fun `shared text is read as a recipe titled with its subject`() = runTest {
        val importStore = PendingRecipeImportStore()
        val incoming = IncomingRecipeContent().apply {
            offer(IncomingRecipe.Text("250 g de farine\n4 oeufs\nMélanger le tout.", subject = "Crêpes de mamie"))
        }
        val viewModel = recipesViewModel(mockk(), importStore, incoming)
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.navigateToImportedPreview)
        assertEquals("Crêpes de mamie", importStore.consume()?.title)
        assertNull(incoming.pending.value)
    }

    @Test
    fun `shared text that is not a recipe opens in the text dialog`() = runTest {
        val importStore = PendingRecipeImportStore()
        val incoming = IncomingRecipeContent().apply { offer(IncomingRecipe.Text("Tu viens dîner ce soir ?")) }
        val viewModel = recipesViewModel(mockk(), importStore, incoming)
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.showTextImportDialog)
        assertTrue(state.textImportNotRecognized)
        assertEquals("Tu viens dîner ce soir ?", state.importText)
        assertNull(importStore.consume())
    }

    @Test
    fun `a shared link goes through the web import`() = runTest {
        val importer = mockk<WebRecipeImporter> {
            coEvery { importFromUrl("https://example.com/tarte") } returns RecipeImportResult.Success(draft)
        }
        val importStore = PendingRecipeImportStore()
        val incoming = IncomingRecipeContent().apply {
            offer(IncomingRecipe.Text("Regarde cette recette : https://example.com/tarte"))
        }
        val viewModel = recipesViewModel(mockk(), importStore, incoming, importer = importer)
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.navigateToImportedPreview)
        assertEquals(draft, importStore.consume())
    }

    @Test
    fun `sharing a recipe prepares the file then hands it over once`() = runTest {
        val sharing = mockk<RecipeSharing> { coEvery { createShareFile(any()) } returns "content://shared/Gratin.weekdish" }
        val viewModel = RecipeDetailViewModel(3L, 0, recipeRepository, FakeRecipeImageStore(), sharing, mockk())
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()

        viewModel.onShare()
        advanceUntilIdle()
        assertEquals("content://shared/Gratin.weekdish", viewModel.share.value.fileUri)
        assertEquals("Gratin", viewModel.share.value.title)

        viewModel.onShareLaunched()
        assertNull(viewModel.share.value.fileUri)
    }

    @Test
    fun `a recipe shared as pdf is printed for the servings shown on screen`() = runTest {
        every { recipeRepository.observeRecipe(3L) } returns MutableStateFlow(
            Recipe(
                id = 3L,
                title = "Gratin",
                baseServings = 4,
                ingredients = listOf(
                    RecipeIngredient(ingredient = Ingredient(name = "pommes de terre"), quantity = 800.0, unit = MeasurementUnit.GRAM)
                )
            )
        )
        val printed = slot<RecipePrintContent>()
        val exporter = mockk<RecipePdfExporter> { coEvery { createPdf(capture(printed)) } returns "content://pdf/Gratin.pdf" }
        val viewModel = RecipeDetailViewModel(3L, 0, recipeRepository, FakeRecipeImageStore(), mockk(), exporter)
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        repeat(2) {
            viewModel.onIncrementServings()
            advanceUntilIdle()
        }

        viewModel.onShare(ShareFormat.PDF)
        advanceUntilIdle()

        assertEquals(ShareFormat.PDF, viewModel.share.value.format)
        assertEquals("content://pdf/Gratin.pdf", viewModel.share.value.fileUri)
        assertEquals(6, printed.captured.servings)
        assertEquals(1.2, requireNotNull(printed.captured.ingredients.single().quantity), 0.001)
        assertEquals(MeasurementUnit.KILOGRAM, printed.captured.ingredients.single().unit)
    }

    @Test
    fun `printing prepares the same pdf and remembers a failure was for printing`() = runTest {
        val exporter = mockk<RecipePdfExporter> { coEvery { createPdf(any()) } returns "content://pdf/Gratin.pdf" }
        val viewModel = RecipeDetailViewModel(3L, 0, recipeRepository, FakeRecipeImageStore(), mockk(), exporter)
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()

        viewModel.onShare(ShareFormat.PRINT)
        advanceUntilIdle()
        assertEquals(ShareFormat.PRINT, viewModel.share.value.format)
        assertEquals("content://pdf/Gratin.pdf", viewModel.share.value.fileUri)
        viewModel.onShareLaunched()

        coEvery { exporter.createPdf(any()) } throws IllegalStateException("disk full")
        viewModel.onShare(ShareFormat.PRINT)
        advanceUntilIdle()
        assertTrue(viewModel.share.value.showError)
        assertEquals(ShareFormat.PRINT, viewModel.share.value.format)
    }

    @Test
    fun `saving a pdf writes it where the user picked and confirms it`() = runTest {
        val exporter = mockk<RecipePdfExporter> {
            every { fileNameFor("Gratin") } returns "Gratin.pdf"
            coEvery { savePdf(any(), any()) } returns Unit
        }
        val viewModel = RecipeDetailViewModel(3L, 0, recipeRepository, FakeRecipeImageStore(), mockk(), exporter)
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()

        assertEquals("Gratin.pdf", viewModel.pdfFileName())
        viewModel.onSavePdf("content://downloads/Gratin.pdf")
        advanceUntilIdle()

        coVerify { exporter.savePdf(match { it.title == "Gratin" }, "content://downloads/Gratin.pdf") }
        assertTrue(viewModel.share.value.showPdfSaved)
        assertNull(viewModel.share.value.fileUri)
        viewModel.onPdfSavedShown()
        assertFalse(viewModel.share.value.showPdfSaved)

        coEvery { exporter.savePdf(any(), any()) } throws java.io.IOException("no space")
        viewModel.onSavePdf("content://downloads/Gratin.pdf")
        advanceUntilIdle()
        assertTrue(viewModel.share.value.showError)
        assertEquals(ShareFormat.SAVE_PDF, viewModel.share.value.format)
    }

    @Test
    fun `a failed share shows an error`() = runTest {
        val sharing = mockk<RecipeSharing> { coEvery { createShareFile(any()) } throws IllegalStateException("disk full") }
        val viewModel = RecipeDetailViewModel(3L, 0, recipeRepository, FakeRecipeImageStore(), sharing, mockk())
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()

        viewModel.onShare()
        advanceUntilIdle()

        assertTrue(viewModel.share.value.showError)
        assertNull(viewModel.share.value.fileUri)
    }

    @Test
    fun `a received recipe keeps its tags and drops its photo copy if removed`() = runTest {
        val imageStore = FakeRecipeImageStore()
        val importStore = PendingRecipeImportStore().apply {
            set(draft.copy(imageUri = "file:///data/recipe_images/received.jpg"))
        }
        val viewModel = RecipeEditViewModel(0L, true, recipeRepository, importStore, imageStore, FakeTagRepository())

        assertEquals(listOf("Dessert"), viewModel.uiState.value.selectedTags)
        assertEquals("file:///data/recipe_images/received.jpg", viewModel.uiState.value.imageUri)

        // The photo was copied for this preview only: removing it deletes the copy.
        viewModel.onRemoveImage()
        assertNull(viewModel.uiState.value.imageUri)
        assertEquals(listOf("file:///data/recipe_images/received.jpg"), imageStore.deleted)
    }
}
