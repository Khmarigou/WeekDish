package com.khmarigou.weekdish.feature.recipes

import app.cash.turbine.test
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeIngredient
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailViewModel
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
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

        val viewModel = RecipesViewModel(repository)
        viewModel.uiState.test {
            skipItems(1)
            val initial = awaitItem()
            assertEquals(2, initial.recipes.size)

            viewModel.onSearchQueryChange("pommes")
            val byIngredient = awaitItem()
            assertEquals(listOf("Gratin dauphinois"), byIngredient.recipes.map { it.title })

            viewModel.onSearchQueryChange("")
            awaitItem()

            viewModel.onTagSelected("Healthy")
            val byTag = awaitItem()
            assertEquals(listOf("Salade César"), byTag.recipes.map { it.title })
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

        val viewModel = RecipeDetailViewModel(10L, repository)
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
    fun `RecipeEditViewModel parses multiline ingredients and steps and adds custom tags`() = runTest {
        val repository = mockk<RecipeRepository> {
            every { observeAllTags() } returns flowOf(listOf("Rapide"))
            coEvery { saveRecipe(any()) } returns 42L
        }

        val viewModel = RecipeEditViewModel(0L, repository)
        viewModel.onSave()
        assertTrue(viewModel.uiState.value.showTitleError)

        viewModel.onTitleChange("Soupe maison")
        viewModel.onIngredientsTextChange("500 g de carottes\nPoivre du moulin")
        viewModel.onStepsTextChange("Couper les carottes.\nFaire cuire 20 minutes.")
        viewModel.onCustomTagInputChange("Hiver")
        viewModel.onAddCustomTag()
        viewModel.onCustomTagInputChange("hiver")
        viewModel.onAddCustomTag()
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
