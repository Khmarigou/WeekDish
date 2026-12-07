package com.khmarigou.weekdish.feature.recipes

import com.khmarigou.weekdish.data.remote.PendingRecipeImportStore
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailViewModel
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import com.khmarigou.weekdish.feature.tags.FakeTagRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeEditPhotoTest {

    private val testDispatcher = StandardTestDispatcher()
    private val imageStore = FakeRecipeImageStore()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun repository(existing: Recipe? = null) = mockk<RecipeRepository> {
        every { observeAllTags() } returns flowOf(emptyList())
        every { observeRecipe(any()) } returns MutableStateFlow(existing)
        coEvery { saveRecipe(any()) } returns 5L
        coEvery { deleteRecipe(any()) } returns Unit
    }

    private fun editViewModel(repository: RecipeRepository, recipeId: Long = 0L) = RecipeEditViewModel(
        recipeId = recipeId,
        fromImport = false,
        recipeRepository = repository,
        pendingImportStore = PendingRecipeImportStore(),
        imageStore = imageStore,
        tagRepository = FakeTagRepository()
    )

    @Test
    fun `a gallery photo is copied then saved with the recipe`() = runTest {
        val repository = repository()
        val viewModel = editViewModel(repository)

        viewModel.onImagePicked("content://media/picker/42")
        advanceUntilIdle()
        assertEquals(listOf("content://media/picker/42"), imageStore.imported)
        assertEquals("stored://1", viewModel.uiState.value.imageUri)

        viewModel.onTitleChange("Soupe")
        viewModel.onSave()
        advanceUntilIdle()

        coVerify { repository.saveRecipe(match { it.imageUri == "stored://1" }) }
        assertTrue(imageStore.deleted.isEmpty())
    }

    @Test
    fun `the camera writes into a target uri which is then imported`() = runTest {
        val viewModel = editViewModel(repository())

        viewModel.onTakePhoto()
        assertEquals("content://camera/capture.jpg", viewModel.uiState.value.cameraTargetUri)
        viewModel.onCameraLaunched()
        assertNull(viewModel.uiState.value.cameraTargetUri)

        viewModel.onCameraResult(success = true)
        advanceUntilIdle()

        assertEquals(listOf("content://camera/capture.jpg"), imageStore.imported)
        assertEquals("stored://1", viewModel.uiState.value.imageUri)
    }

    @Test
    fun `a cancelled camera keeps the current photo`() = runTest {
        val viewModel = editViewModel(repository())

        viewModel.onTakePhoto()
        viewModel.onCameraLaunched()
        viewModel.onCameraResult(success = false)
        advanceUntilIdle()

        assertTrue(imageStore.imported.isEmpty())
        assertNull(viewModel.uiState.value.imageUri)
    }

    @Test
    fun `replacing or removing an unsaved photo deletes its copy`() = runTest {
        val viewModel = editViewModel(repository())

        viewModel.onImagePicked("content://a")
        advanceUntilIdle()
        viewModel.onImagePicked("content://b")
        advanceUntilIdle()
        assertEquals(listOf("stored://1"), imageStore.deleted)
        assertEquals("stored://2", viewModel.uiState.value.imageUri)

        viewModel.onRemoveImage()
        assertEquals(listOf("stored://1", "stored://2"), imageStore.deleted)
        assertNull(viewModel.uiState.value.imageUri)
    }

    @Test
    fun `the saved photo is only deleted once its replacement is saved`() = runTest {
        val repository = repository(existing = Recipe(id = 3L, title = "Gratin", imageUri = "stored://old"))
        val viewModel = editViewModel(repository, recipeId = 3L)
        advanceUntilIdle()
        assertEquals("stored://old", viewModel.uiState.value.imageUri)

        viewModel.onImagePicked("content://new")
        advanceUntilIdle()
        assertTrue(imageStore.deleted.isEmpty())

        viewModel.onSave()
        advanceUntilIdle()

        coVerify { repository.saveRecipe(match { it.imageUri == "stored://1" }) }
        assertEquals(listOf("stored://old"), imageStore.deleted)
    }

    @Test
    fun `an unreadable photo shows an error and keeps the form as is`() = runTest {
        imageStore.failImports = true
        val viewModel = editViewModel(repository())

        viewModel.onImagePicked("content://broken")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showImageError)
        assertNull(viewModel.uiState.value.imageUri)
        viewModel.onImageErrorShown()
        assertTrue(!viewModel.uiState.value.showImageError)
    }

    @Test
    fun `deleting a recipe deletes its photo`() = runTest {
        val repository = repository(existing = Recipe(id = 8L, title = "Tarte", imageUri = "stored://tarte"))
        val viewModel = RecipeDetailViewModel(8L, 0, repository, imageStore, mockk(), mockk())

        viewModel.onConfirmDelete()
        advanceUntilIdle()

        coVerify { repository.deleteRecipe(8L) }
        assertEquals(listOf("stored://tarte"), imageStore.deleted)
    }
}
