package com.khmarigou.weekdish.feature.recipes

import com.khmarigou.weekdish.data.remote.PendingRecipeImportStore
import com.khmarigou.weekdish.data.share.IncomingRecipe
import com.khmarigou.weekdish.data.share.IncomingRecipeContent
import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.repository.InvalidSharedRecipeException
import com.khmarigou.weekdish.domain.repository.RecipeImageStore
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.domain.repository.RecipeSharing
import com.khmarigou.weekdish.domain.repository.TextFileReader
import com.khmarigou.weekdish.feature.settings.FakeAppSettingsRepository
import com.khmarigou.weekdish.feature.tags.FakeTagRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeFilesImportTest {

    private val testDispatcher = StandardTestDispatcher()
    private val saved = mutableListOf<Recipe>()
    private val tags = FakeTagRepository()
    private val imageStore = mockk<RecipeImageStore>(relaxed = true)

    private val repository = mockk<RecipeRepository> {
        every { observeRecipes() } returns flowOf(emptyList())
        every { observeAllTags() } returns flowOf(emptyList())
        coEvery { saveRecipe(any()) } answers {
            val recipe = firstArg<Recipe>()
            if (recipe.title == "Cassée") throw IllegalStateException("disk")
            saved += recipe
            saved.size.toLong()
        }
    }

    private val sharing = mockk<RecipeSharing> {
        coEvery { readShareFile("content://crepes") } returns
            ImportedRecipeDraft(title = "Crêpes", rawIngredientLines = listOf("250 g de farine"), tags = listOf("Dessert"))
        coEvery { readShareFile("content://gratin") } returns ImportedRecipeDraft(title = "Gratin", tags = listOf("Hiver"))
        coEvery { readShareFile("content://broken") } returns
            ImportedRecipeDraft(title = "Cassée", imageUri = "file:///copy.jpg")
        coEvery { readShareFile("content://junk") } throws InvalidSharedRecipeException("not a zip")
    }

    private val textFiles = mockk<TextFileReader> { coEvery { readText(any()) } returns null }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(incoming: IncomingRecipeContent = IncomingRecipeContent()) = RecipesViewModel(
        repository, mockk(), PendingRecipeImportStore(), FakeAppSettingsRepository(), sharing,
        incoming, textFiles, imageStore, tags, mockk(relaxed = true)
    )

    @Test
    fun `several received files are saved without preview and summed up once`() = runTest {
        val incoming = IncomingRecipeContent()
        val vm = viewModel(incoming)
        vm.uiState.launchIn(backgroundScope)
        vm.onScreenResumed()
        incoming.offer(IncomingRecipe.Files(listOf("content://crepes", "content://junk", "content://gratin")))
        advanceUntilIdle()

        assertEquals(listOf("Crêpes", "Gratin"), saved.map { it.title })
        assertEquals("farine", saved.first().ingredients.single().ingredient.name)
        assertEquals(listOf("Dessert", "Hiver"), tags.tags.value.map { it.name })
        val state = vm.uiState.value
        assertEquals(FilesImportSummary(imported = 2, unreadable = 1), state.filesImportSummary)
        assertFalse(state.navigateToImportedPreview)
        assertFalse(state.isImportingFile)

        vm.onFilesImportSummaryShown()
        vm.onScreenPaused()
        advanceUntilIdle()
        assertNull(vm.uiState.value.filesImportSummary)
    }

    @Test
    fun `a recipe that cannot be saved counts as unreadable and drops its photo copy`() = runTest {
        val vm = viewModel()
        vm.uiState.launchIn(backgroundScope)
        vm.onImportRecipeFiles(listOf("content://broken", "content://gratin"))
        advanceUntilIdle()

        assertEquals(listOf("Gratin"), saved.map { it.title })
        assertEquals(FilesImportSummary(imported = 1, unreadable = 1), vm.uiState.value.filesImportSummary)
        verify { imageStore.deleteIfOwned("file:///copy.jpg") }
    }
}
