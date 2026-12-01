package com.khmarigou.weekdish.feature.recipes.websearch

import com.khmarigou.weekdish.data.remote.PendingRecipeImportStore
import com.khmarigou.weekdish.domain.model.AppSettings
import com.khmarigou.weekdish.domain.model.ImportFailureReason
import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import com.khmarigou.weekdish.domain.model.RecipeImportResult
import com.khmarigou.weekdish.domain.repository.WebRecipeImporter
import com.khmarigou.weekdish.feature.settings.FakeAppSettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import java.net.URLDecoder

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeWebSearchViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val importer = mockk<WebRecipeImporter>()
    private val importStore = PendingRecipeImportStore()
    private val recipePage = "https://www.marmiton.org/recettes/recette_gratin.aspx"

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(sites: List<String> = listOf("marmiton.org", "750g.com")) =
        RecipeWebSearchViewModel(
            query = "gratin",
            settingsRepository = FakeAppSettingsRepository(AppSettings(customRecipeSearchSites = sites)),
            webRecipeImporter = importer,
            pendingImportStore = importStore
        )

    @Test
    fun `search url uses the sites from the settings`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val url = requireNotNull(viewModel.uiState.value.searchUrl)
        val query = URLDecoder.decode(url.substringAfter("q=").substringBefore("&"), Charsets.UTF_8.name())
        assertEquals("gratin (site:marmiton.org OR site:750g.com)", query)
    }

    @Test
    fun `import is offered on recipe pages only`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.canImport)

        viewModel.onPageChanged("https://www.google.com/search?q=gratin")
        assertFalse(viewModel.uiState.value.canImport)
        viewModel.onImportCurrentPage()
        advanceUntilIdle()
        coVerify(exactly = 0) { importer.importFromUrl(any()) }

        viewModel.onPageChanged(recipePage)
        assertTrue(viewModel.uiState.value.canImport)
    }

    @Test
    fun `importing the current page hands the draft to the preview`() = runTest {
        val draft = ImportedRecipeDraft(title = "Gratin", sourceUrl = recipePage)
        coEvery { importer.importFromUrl(recipePage) } returns RecipeImportResult.Success(draft)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onPageChanged(recipePage)
        viewModel.onImportCurrentPage()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.navigateToPreview)
        assertFalse(viewModel.uiState.value.isImporting)
        assertEquals(draft, importStore.consume())

        viewModel.onPreviewNavigated()
        assertFalse(viewModel.uiState.value.navigateToPreview)
    }

    @Test
    fun `a failed import shows the reason and keeps browsing`() = runTest {
        coEvery { importer.importFromUrl(recipePage) } returns RecipeImportResult.Failure(ImportFailureReason.NO_RECIPE_FOUND)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onPageChanged(recipePage)
        viewModel.onImportCurrentPage()
        advanceUntilIdle()

        assertEquals(ImportFailureReason.NO_RECIPE_FOUND, viewModel.uiState.value.importError)
        assertFalse(viewModel.uiState.value.navigateToPreview)
        viewModel.onImportErrorShown()
        assertNull(viewModel.uiState.value.importError)
    }
}
