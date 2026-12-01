package com.khmarigou.weekdish.feature.recipes

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "fr-w1200dp-h800dp")
class RecipesListDetailUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var isTwoPane by mutableStateOf(true)
    private var selected by mutableStateOf<Long?>(null)
    private val opened = mutableListOf<Long>()

    private fun setContent() {
        composeRule.setContent {
            WeekDishTheme {
                RecipesListDetail(
                    isTwoPane = isTwoPane,
                    selectedRecipeId = selected,
                    onSelectRecipe = { selected = it },
                    onOpenRecipe = { opened += it },
                    listPane = { onRecipeClick ->
                        Column {
                            Button(onClick = { onRecipeClick(7L) }) { Text("Gratin") }
                        }
                    },
                    detailPane = { recipeId -> Text("Fiche $recipeId") }
                )
            }
        }
    }

    @Test
    fun `two panes show a placeholder then the chosen recipe next to the list`() {
        setContent()

        composeRule.onNodeWithTag(RECIPE_DETAIL_PANE_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Choisissez une recette").assertIsDisplayed()

        composeRule.onNodeWithText("Gratin").performClick()

        composeRule.onNodeWithText("Fiche 7").assertIsDisplayed()
        composeRule.onNodeWithText("Gratin").assertIsDisplayed()
        assertEquals(emptyList<Long>(), opened)
    }

    @Test
    fun `a single pane opens the recipe as its own screen`() {
        isTwoPane = false
        setContent()

        composeRule.onNodeWithTag(RECIPE_DETAIL_PANE_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("Gratin").performClick()

        assertEquals(listOf(7L), opened)
        assertNull(selected)
    }

    @Test
    fun `an open recipe moves to its own screen when the window narrows`() {
        setContent()
        composeRule.onNodeWithText("Gratin").performClick()
        composeRule.waitForIdle()

        isTwoPane = false
        composeRule.waitForIdle()

        assertEquals(listOf(7L), opened)
        assertNull(selected)
    }
}
