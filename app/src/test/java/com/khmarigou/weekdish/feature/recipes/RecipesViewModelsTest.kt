package com.khmarigou.weekdish.feature.recipes

import app.cash.turbine.test
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.data.remote.PendingRecipeImportStore
import com.khmarigou.weekdish.data.share.IncomingRecipeContent
import com.khmarigou.weekdish.domain.model.AppSettings
import com.khmarigou.weekdish.domain.model.ImportFailureReason
import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeImportResult
import com.khmarigou.weekdish.domain.model.RecipeIngredient
import com.khmarigou.weekdish.domain.model.RecipeViewMode
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.domain.repository.WebRecipeImporter
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailViewModel
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditViewModel
import com.khmarigou.weekdish.feature.settings.FakeAppSettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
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
class RecipesViewModelsTest {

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
    fun `RecipesViewModel filters by query and tag`() = runTest {
        val sampleRecipes = listOf(
            Recipe(
                id = 1L,
                title = "Salade César",
                tags = listOf("Rapide", "Healthy"),
                ingredients = listOf(
                    RecipeIngredient(ingredient = Ingredient(name = "Laitue"), quantity = 1.0, unit = MeasurementUnit.PIECE)
                )
            ),
            Recipe(
                id = 2L,
                title = "Gratin dauphinois",
                tags = listOf("Réconfortant"),
                ingredients = listOf(
                    RecipeIngredient(ingredient = Ingredient(name = "Pommes de terre"), quantity = 1.0, unit = MeasurementUnit.KILOGRAM)
                )
            )
        )
        val repository = mockk<RecipeRepository> {
            every { observeRecipes() } returns flowOf(sampleRecipes)
            every { observeAllTags() } returns flowOf(listOf("Healthy", "Rapide", "Réconfortant"))
        }
        val importer = mockk<WebRecipeImporter>()
        val importStore = PendingRecipeImportStore()

        val viewModel = RecipesViewModel(repository, importer, importStore, FakeAppSettingsRepository(), mockk(), IncomingRecipeContent(), mockk(), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))
        viewModel.uiState.test {
            skipItems(1)
            val initial = awaitItem()
            assertEquals(2, initial.recipes.size)
            assertEquals(2, initial.searchableCount)

            viewModel.onSearchQueryChange("pommes")
            val byIngredient = awaitItem()
            assertEquals(listOf("Gratin dauphinois"), byIngredient.recipes.map { it.title })
            assertEquals(2, byIngredient.searchableCount)

            viewModel.onSearchQueryChange("")
            awaitItem()

            viewModel.onTagSelected("Healthy")
            val byTag = awaitItem()
            assertEquals(listOf("Salade César"), byTag.recipes.map { it.title })
            assertEquals(1, byTag.searchableCount)
        }
    }

    @Test
    fun `RecipesViewModel shows every recipe again when the filtered tag disappears`() = runTest {
        val recipes = MutableStateFlow(listOf(Recipe(id = 1, title = "Tarte", tags = listOf("Dessert")), Recipe(id = 2, title = "Riz")))
        val tags = MutableStateFlow(listOf("Dessert"))
        val repository = mockk<RecipeRepository> {
            every { observeRecipes() } returns recipes
            every { observeAllTags() } returns tags
        }
        val viewModel = RecipesViewModel(repository, mockk(), PendingRecipeImportStore(), FakeAppSettingsRepository(), mockk(), IncomingRecipeContent(), mockk(), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))

        viewModel.uiState.test {
            viewModel.onTagSelected("Dessert")
            advanceUntilIdle()
            assertEquals(listOf("Tarte"), expectMostRecentItem().recipes.map { it.title })

            recipes.value = recipes.value.map { it.copy(tags = emptyList()) }
            tags.value = emptyList()
            advanceUntilIdle()

            val state = expectMostRecentItem()
            assertNull(state.selectedTag)
            assertEquals(listOf("Tarte", "Riz"), state.recipes.map { it.title })
        }
    }

    @Test
    fun `RecipesViewModel starts loading then reports its recipes`() = runTest {
        val repository = mockk<RecipeRepository> {
            every { observeRecipes() } returns flowOf(emptyList())
            every { observeAllTags() } returns flowOf(emptyList())
        }
        val viewModel = RecipesViewModel(repository, mockk(), PendingRecipeImportStore(), FakeAppSettingsRepository(), mockk(), IncomingRecipeContent(), mockk(), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))
        assertTrue(viewModel.uiState.value.isLoading)

        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)
        assertFalse(viewModel.uiState.value.hasAnyRecipes)
    }

    @Test
    fun `RecipesViewModel toggles and remembers the view mode`() = runTest {
        val repository = mockk<RecipeRepository> {
            every { observeRecipes() } returns flowOf(listOf(Recipe(id = 1L, title = "Gratin")))
            every { observeAllTags() } returns flowOf(emptyList())
        }
        val settings = FakeAppSettingsRepository()
        val viewModel = RecipesViewModel(repository, mockk(), PendingRecipeImportStore(), settings, mockk(), IncomingRecipeContent(), mockk(), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        assertEquals(RecipeViewMode.GRID, viewModel.uiState.value.viewMode)

        viewModel.onToggleViewMode()
        advanceUntilIdle()
        assertEquals(RecipeViewMode.LIST, viewModel.uiState.value.viewMode)
        assertEquals(RecipeViewMode.LIST, settings.settings.value.recipeViewMode)

        // A new screen instance starts from the remembered mode.
        val reopened = RecipesViewModel(repository, mockk(), PendingRecipeImportStore(), settings, mockk(), IncomingRecipeContent(), mockk(), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))
        reopened.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        assertEquals(RecipeViewMode.LIST, reopened.uiState.value.viewMode)

        reopened.onToggleViewMode()
        advanceUntilIdle()
        assertEquals(RecipeViewMode.GRID, settings.settings.value.recipeViewMode)
    }

    @Test
    fun `RecipesViewModel handles import failure and success preview navigation`() = runTest {
        val repository = mockk<RecipeRepository> {
            every { observeRecipes() } returns flowOf(emptyList())
            every { observeAllTags() } returns flowOf(emptyList())
        }
        val draft = ImportedRecipeDraft(
            title = "Risotto aux champignons",
            rawIngredientLines = listOf("300 g de riz arborio"),
            steps = listOf("Faire revenir le riz."),
            sourceUrl = "https://example.com/risotto"
        )
        val importer = mockk<WebRecipeImporter> {
            coEvery { importFromUrl("bad") } returns RecipeImportResult.Failure(ImportFailureReason.INVALID_URL)
            coEvery { importFromUrl("https://example.com/risotto") } returns RecipeImportResult.Success(draft)
        }
        val importStore = PendingRecipeImportStore()

        val viewModel = RecipesViewModel(repository, importer, importStore, FakeAppSettingsRepository(), mockk(), IncomingRecipeContent(), mockk(), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))
        viewModel.uiState.test {
            // Empty repository data combines into a state equal to the initial one, so StateFlow emits once.
            awaitItem()

            viewModel.onOpenImportDialog()
            assertTrue(awaitItem().showImportDialog)

            viewModel.onImportUrlChange("bad")
            awaitItem()
            viewModel.onSubmitImport()
            advanceUntilIdle()
            val errorState = expectMostRecentItem()
            assertEquals(ImportFailureReason.INVALID_URL, errorState.importError)

            viewModel.onImportUrlChange("https://example.com/risotto")
            awaitItem()
            viewModel.onSubmitImport()
            advanceUntilIdle()
            val successState = expectMostRecentItem()
            assertFalse(successState.showImportDialog)
            assertTrue(successState.navigateToImportedPreview)
            assertEquals(draft, importStore.consume())
        }
    }

    @Test
    fun `RecipesViewModel parses pasted text into a preview and reports text that is not a recipe`() = runTest {
        val existing = Recipe(
            id = 1L,
            title = "Salade",
            ingredients = listOf(
                RecipeIngredient(ingredient = Ingredient(name = "Roquette"), quantity = 50.0, unit = MeasurementUnit.GRAM)
            )
        )
        val repository = mockk<RecipeRepository> {
            every { observeRecipes() } returns flowOf(listOf(existing))
            every { observeAllTags() } returns flowOf(emptyList())
        }
        val importStore = PendingRecipeImportStore()
        val settings = FakeAppSettingsRepository(AppSettings(defaultServings = 3))

        val viewModel = RecipesViewModel(repository, mockk(), importStore, settings, mockk(), IncomingRecipeContent(), mockk(), mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))
        viewModel.uiState.test {
            awaitItem()
            viewModel.onOpenTextImport()
            advanceUntilIdle()
            assertTrue(expectMostRecentItem().showTextImportDialog)

            viewModel.onImportTextChange("Salut, tu viens ce soir ?")
            viewModel.onSubmitTextImport()
            advanceUntilIdle()
            val notRecognized = expectMostRecentItem()
            assertTrue(notRecognized.textImportNotRecognized)
            assertTrue(notRecognized.showTextImportDialog)
            assertNull(importStore.consume())

            viewModel.onImportTextChange("Salade verte\nRoquette\n2 tomates\nMélanger avec la vinaigrette.")
            viewModel.onSubmitTextImport()
            advanceUntilIdle()
            val success = expectMostRecentItem()
            assertFalse(success.showTextImportDialog)
            assertTrue(success.navigateToImportedPreview)
            val draft = importStore.consume()
            assertEquals("Salade verte", draft?.title)
            assertEquals(3, draft?.baseServings)
            // "Roquette" has no quantity: it is recognised because the app already knows it.
            assertEquals(listOf("Roquette", "2 tomates"), draft?.rawIngredientLines)
            assertEquals(listOf("Mélanger avec la vinaigrette."), draft?.steps)
        }
    }

    @Test
    fun `RecipeDetailViewModel scales ingredients when servings change and deletes recipe`() = runTest {
        val recipe = Recipe(
            id = 10L,
            title = "Crêpes",
            baseServings = 4,
            ingredients = listOf(
                RecipeIngredient(ingredient = Ingredient(name = "Farine"), quantity = 200.0, unit = MeasurementUnit.GRAM),
                RecipeIngredient(ingredient = Ingredient(name = "Sel"), quantity = null, unit = MeasurementUnit.PINCH)
            )
        )
        val repository = mockk<RecipeRepository> {
            every { observeRecipe(10L) } returns MutableStateFlow(recipe)
            coEvery { deleteRecipe(10L) } returns Unit
        }

        val viewModel = RecipeDetailViewModel(10L, 0, repository, FakeRecipeImageStore(), mockk(), mockk())
        viewModel.uiState.test {
            skipItems(1)
            val loaded = awaitItem()
            assertEquals(4, loaded.desiredServings)
            assertEquals(200.0, requireNotNull(loaded.scaledIngredients[0].quantity), 0.001)

            viewModel.onIncrementServings()
            val scaled = awaitItem()
            assertEquals(5, scaled.desiredServings)
            assertEquals(250.0, requireNotNull(scaled.scaledIngredients[0].quantity), 0.001)
            assertNull(scaled.scaledIngredients[1].quantity)

            viewModel.onRequestDelete()
            assertTrue(awaitItem().showDeleteDialog)

            viewModel.onConfirmDelete()
            advanceUntilIdle()
            val deletedState = expectMostRecentItem()
            assertTrue(deletedState.isDeleted)
            coVerify { repository.deleteRecipe(10L) }
        }
    }

    @Test
    fun `RecipeDetailViewModel starts with the servings of a planned meal`() = runTest {
        val recipe = Recipe(
            id = 11L,
            title = "Gratin",
            baseServings = 4,
            ingredients = listOf(
                RecipeIngredient(ingredient = Ingredient(name = "Pommes de terre"), quantity = 1000.0, unit = MeasurementUnit.GRAM)
            )
        )
        val repository = mockk<RecipeRepository> {
            every { observeRecipe(11L) } returns MutableStateFlow(recipe)
        }

        val viewModel = RecipeDetailViewModel(11L, 6, repository, FakeRecipeImageStore(), mockk(), mockk())
        viewModel.uiState.test {
            skipItems(1)
            val loaded = awaitItem()
            assertEquals(6, loaded.desiredServings)
            assertEquals(1.5, requireNotNull(loaded.scaledIngredients.single().quantity), 0.001)
            assertEquals(MeasurementUnit.KILOGRAM, loaded.scaledIngredients.single().unit)
        }
    }

    @Test
    fun `RecipeEditViewModel preloads imported draft and preserves sourceUrl and imageUri`() = runTest {
        val repository = mockk<RecipeRepository> {
            every { observeAllTags() } returns flowOf(emptyList())
            coEvery { saveRecipe(any()) } returns 99L
        }
        val importStore = PendingRecipeImportStore().apply {
            set(
                ImportedRecipeDraft(
                    title = "Tarte tatin",
                    baseServings = 6,
                    prepTimeMinutes = 20,
                    cookTimeMinutes = 35,
                    rawIngredientLines = listOf("6 pommes", "100 g de sucre"),
                    steps = listOf("Caraméliser les pommes.", "Cuire au four."),
                    imageUri = "https://example.com/tatin.jpg",
                    sourceUrl = "https://example.com/tatin"
                )
            )
        }

        val viewModel = RecipeEditViewModel(
            recipeId = 0L,
            fromImport = true,
            recipeRepository = repository,
            pendingImportStore = importStore,
            imageStore = FakeRecipeImageStore(),
            tagRepository = FakeTagRepository()
        )

        assertEquals("Tarte tatin", viewModel.uiState.value.title)
        assertEquals(6, viewModel.uiState.value.baseServings)
        assertEquals("6 pommes\n100 g de sucre", viewModel.uiState.value.ingredientsText)
        // Site tags are no longer imported: the user picks their own.
        assertTrue(viewModel.uiState.value.selectedTags.isEmpty())

        viewModel.onSave()
        advanceUntilIdle()

        assertEquals(99L, viewModel.uiState.value.savedRecipeId)
        coVerify {
            repository.saveRecipe(match { saved ->
                saved.title == "Tarte tatin" &&
                    saved.imageUri == "https://example.com/tatin.jpg" &&
                    saved.sourceUrl == "https://example.com/tatin" &&
                    saved.ingredients.size == 2 &&
                    saved.steps.size == 2
            })
        }
    }

    @Test
    fun `RecipeEditViewModel reports a failed save instead of crashing`() = runTest {
        val repository = mockk<RecipeRepository> {
            every { observeAllTags() } returns flowOf(emptyList())
            coEvery { saveRecipe(any()) } throws IllegalStateException("disk full")
        }
        val viewModel = RecipeEditViewModel(
            recipeId = 0L,
            fromImport = false,
            recipeRepository = repository,
            pendingImportStore = PendingRecipeImportStore(),
            imageStore = FakeRecipeImageStore(),
            tagRepository = FakeTagRepository()
        )

        viewModel.onTitleChange("Soupe")
        viewModel.onSave()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showSaveError)
        assertFalse(viewModel.uiState.value.isSaving)
        assertNull(viewModel.uiState.value.savedRecipeId)

        viewModel.onSaveErrorShown()
        assertFalse(viewModel.uiState.value.showSaveError)
    }

    @Test
    fun `RecipeEditViewModel parses multiline ingredients and steps and adds custom tags`() = runTest {
        val repository = mockk<RecipeRepository> {
            every { observeAllTags() } returns flowOf(listOf("Rapide"))
            coEvery { saveRecipe(any()) } returns 42L
        }
        val importStore = PendingRecipeImportStore()

        val viewModel = RecipeEditViewModel(0L, false, repository, importStore, FakeRecipeImageStore(), FakeTagRepository())
        viewModel.onSave()
        assertTrue(viewModel.uiState.value.showTitleError)

        viewModel.onTitleChange("Soupe maison")
        viewModel.onIngredientsTextChange("500 g de carottes\nPoivre du moulin")
        val firstStep = viewModel.uiState.value.steps.single().key
        viewModel.onStepTextChange(firstStep, "Couper les carottes.\nFaire cuire 20 minutes.", cursor = 21)
        assertEquals(2, viewModel.uiState.value.steps.size)
        viewModel.onNewTagClick()
        viewModel.onNewTagInputChange("Hiver")
        viewModel.onAddNewTag()
        viewModel.onNewTagClick()
        viewModel.onNewTagInputChange("hiver")
        viewModel.onAddNewTag()
        assertEquals(listOf("Hiver"), viewModel.uiState.value.selectedTags)

        viewModel.onSave()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showTitleError)
        assertEquals(42L, viewModel.uiState.value.savedRecipeId)
        coVerify {
            repository.saveRecipe(match { saved ->
                saved.title == "Soupe maison" &&
                    saved.tags == listOf("Hiver") &&
                    saved.ingredients.size == 2 &&
                    saved.ingredients[0].quantity == 500.0 &&
                    saved.ingredients[0].unit == MeasurementUnit.GRAM &&
                    saved.ingredients[0].ingredient.name == "carottes" &&
                    saved.ingredients[1].quantity == null &&
                    saved.ingredients[1].unit == MeasurementUnit.NONE &&
                    saved.steps.size == 2
            })
        }
    }
}
