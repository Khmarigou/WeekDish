package com.khmarigou.weekdish.feature.tags

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.domain.model.RecipeTag
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class TagsScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val repository = FakeTagRepository(
        initial = listOf(RecipeTag("Dessert", 12), RecipeTag("Fête"), RecipeTag("Rapide", 1)),
        defaults = listOf("Fête", "Rapide")
    )

    @Before
    fun setUp() {
        val viewModel = TagsViewModel(repository)
        composeRule.setContent {
            WeekDishTheme { TagsScreen(onBackClick = {}, viewModel = viewModel) }
        }
    }

    private fun names() = repository.tags.value.map { it.name }

    @Test
    fun `tags show how many recipes use them and a new one can be added`() {
        composeRule.onNodeWithText("12 recettes", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("1 recette").assertIsDisplayed()
        composeRule.onNodeWithText("Aucune recette").assertIsDisplayed()

        composeRule.onNode(hasSetTextAction()).performTextInput("Apéro")
        composeRule.onNodeWithContentDescription("Ajouter le tag").performClick()

        composeRule.onNodeWithText("Apéro").assertIsDisplayed()
    }

    @Test
    fun `an unused default is deleted at once and can be restored`() {
        composeRule.onNodeWithText("Rétablir les tags par défaut").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Supprimer Fête").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf("Dessert", "Rapide"), names())

        composeRule.onNodeWithText("Rétablir les tags par défaut").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf("Dessert", "Rapide", "Fête"), names())
    }

    @Test
    fun `a used tag is deleted after confirmation`() {
        composeRule.onNodeWithContentDescription("Supprimer Dessert").performClick()
        composeRule.onNodeWithText("Ce tag sera retiré de 12 recettes. Les recettes sont conservées.").assertIsDisplayed()
        composeRule.onNodeWithText("Supprimer").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("Fête", "Rapide"), names())
    }

    @Test
    fun `renaming onto an existing tag proposes to merge`() {
        composeRule.onNodeWithText("Fête").performClick()
        composeRule.onNode(hasSetTextAction() and hasText("Fête")).performTextReplacement("dessert")
        composeRule.onNodeWithText("Fusionner").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("Dessert", "Rapide"), names())
    }
}
