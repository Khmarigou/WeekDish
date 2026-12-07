package com.khmarigou.weekdish.feature.recipes

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.data.remote.PendingRecipeImportStore
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeTag
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditScreen
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditViewModel
import com.khmarigou.weekdish.feature.tags.FakeTagRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.IOException

@RunWith(AndroidJUnit4::class)
// Real text widths, which decide how many tags fit. The default screen size is kept on purpose: with a larger one,
// Robolectric never gets idle once a dialog holds a text field.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class RecipeEditTagsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val names = listOf(
        "Apéro", "Dessert", "Économique", "Fête", "Healthy", "Hiver", "Plat unique", "Rapide", "Réconfortant", "Végétarien"
    )
    private val tags = FakeTagRepository(names.map { RecipeTag(it) })
    private val recipes = mockk<RecipeRepository> {
        every { observeRecipe(1L) } returns flowOf(Recipe(id = 1L, title = "Gratin", tags = listOf("Végétarien")))
        coEvery { saveRecipe(any()) } returns 1L
    }
    private lateinit var viewModel: RecipeEditViewModel
    private var managed = false

    @Before
    fun setUp() {
        viewModel = RecipeEditViewModel(1L, false, recipes, PendingRecipeImportStore(), FakeRecipeImageStore(), tags)
        composeRule.setContent {
            WeekDishTheme {
                RecipeEditScreen(
                    recipeId = 1L,
                    fromImport = false,
                    onBackClick = {},
                    onSaved = {},
                    onManageTagsClick = { managed = true },
                    viewModel = viewModel
                )
            }
        }
        composeRule.onNodeWithContentDescription("Ajouter un tag").performScrollTo()
    }

    private fun addTag(name: String) {
        composeRule.onNodeWithContentDescription("Ajouter un tag").performClick()
        composeRule.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput(name)
        composeRule.onNodeWithText("Ajouter").performClick()
        composeRule.waitForIdle()
    }

    private fun selected() = viewModel.uiState.value.selectedTags

    @Test
    fun `the tags of the recipe come first and the others open with see all`() {
        composeRule.onNodeWithText("Végétarien").assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithText("Réconfortant").assertIsNotDisplayed()

        composeRule.onNodeWithText("Voir tout").performClick()
        composeRule.onNodeWithText("Réconfortant").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Voir moins").performScrollTo().performClick()
        composeRule.onNodeWithText("Réconfortant").assertIsNotDisplayed()
    }

    @Test
    fun `a tag added in the dialog is checked, visible and kept once saved`() {
        addTag("  Brunch ")

        composeRule.onNodeWithText("Brunch").assertIsDisplayed().assertIsSelected()
        assertEquals(listOf("Végétarien", "Brunch"), selected())

        viewModel.onSave()
        composeRule.waitForIdle()
        assertTrue("Brunch" in tags.tags.value.map { it.name })
    }

    @Test
    fun `typing an existing name checks that tag`() {
        addTag("réconfortant")

        composeRule.onNodeWithText("Réconfortant").assertIsDisplayed().assertIsSelected()
        assertEquals(names.size, viewModel.uiState.value.tagChoices.size)
    }

    @Test
    fun `checking a tag does not move it`() {
        val before = viewModel.uiState.value.tagChoices

        composeRule.onNodeWithText("Dessert").performClick()
        composeRule.waitForIdle()

        assertEquals(before, viewModel.uiState.value.tagChoices)
        assertEquals(listOf("Végétarien", "Dessert"), selected())
    }

    @Test
    fun `the form follows tags edited behind it without losing what was typed`() {
        composeRule.onNodeWithText("Gérer").performScrollTo().performClick()
        assertTrue(managed)
        viewModel.onTitleChange("Gratin dauphinois")
        viewModel.onToggleTag("Dessert")
        composeRule.waitForIdle()

        runBlocking {
            tags.deleteTag("Dessert")
            tags.renameTag("Végétarien", "Veggie")
        }
        composeRule.waitForIdle()
        viewModel.onSave()
        composeRule.waitForIdle()

        coVerify { recipes.saveRecipe(match { it.title == "Gratin dauphinois" && it.tags == listOf("Veggie") }) }
        assertTrue("Dessert" !in viewModel.uiState.value.tagChoices)
    }

    @Test
    fun `a recipe is saved even if its tags cannot be kept`() {
        tags.failure = IOException("disk full")

        viewModel.onSave()
        composeRule.waitForIdle()

        assertEquals(1L, viewModel.uiState.value.savedRecipeId)
    }
}
