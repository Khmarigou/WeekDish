package com.khmarigou.weekdish.feature.pantry

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.SKELETON_TAG
import com.khmarigou.weekdish.core.units.MeasurementUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PantryScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `user adds a product through the sheet then deletes it`() {
        val repository = FakePantryRepository()
        val viewModel = PantryViewModel(repository)
        composeRule.setContent {
            WeekDishTheme {
                PantryScreen(viewModel = viewModel)
            }
        }

        composeRule.onNodeWithText("Garde-manger vide").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Ajouter un produit au stock").performClick()
        composeRule.onNodeWithText("Ajouter au stock").assertIsDisplayed()

        composeRule.onNode(hasSetTextAction()).performTextInput("500 g de farine")
        composeRule.onNodeWithText("500 g · farine").assertIsDisplayed()
        composeRule.onNodeWithText("Enregistrer").performClick()
        composeRule.waitForIdle()

        val saved = repository.items.value.single()
        assertEquals("farine", saved.ingredient.name)
        assertEquals(MeasurementUnit.GRAM, saved.unit)
        composeRule.onNodeWithText("farine").assertIsDisplayed()
        composeRule.onNodeWithText("500 g").assertIsDisplayed()

        composeRule.onNodeWithText("farine").performClick()
        composeRule.onNodeWithText("Modifier le produit").assertIsDisplayed()
        composeRule.onNodeWithText("Supprimer").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Garde-manger vide").assertIsDisplayed()
    }

    @Test
    fun `pantry shows skeleton rows while loading`() {
        composeRule.setContent {
            WeekDishTheme {
                PantryScreenContent(
                    uiState = PantryUiState(isLoading = true),
                    onAddClick = {},
                    onItemClick = {},
                    onEditorTextChange = {},
                    onExpiryDateChange = {},
                    onDismissEditor = {},
                    onSave = {},
                    onDelete = {}
                )
            }
        }

        assertTrue(composeRule.onAllNodesWithTag(SKELETON_TAG).fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithText("Garde-manger vide").assertDoesNotExist()
    }
}
