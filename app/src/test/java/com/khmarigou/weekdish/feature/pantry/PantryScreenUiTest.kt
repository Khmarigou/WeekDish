package com.khmarigou.weekdish.feature.pantry

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.SKELETON_TAG
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.feature.shopping.FakeShoppingRepository
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.PantryItem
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
        val viewModel = PantryViewModel(repository, FakeShoppingRepository(), testClock)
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
        composeRule.onNodeWithText("Supprimer").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Garde-manger vide").assertIsDisplayed()
    }

    @Test
    fun `pantry shows skeleton rows while loading`() {
        composeRule.setContent {
            WeekDishTheme {
                PantryScreenContent(
                    uiState = PantryUiState(isLoading = true),
                    onSearchQueryChange = {},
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

    @Test
    fun `search filters the pantry and shows a message when nothing matches`() {
        val repository = FakePantryRepository(
            listOf(
                PantryItem(id = 1L, ingredient = Ingredient(name = "Pâtes"), quantity = 500.0, unit = MeasurementUnit.GRAM),
                PantryItem(id = 2L, ingredient = Ingredient(name = "Riz"), quantity = 1.0, unit = MeasurementUnit.KILOGRAM)
            )
        )
        val viewModel = PantryViewModel(repository, FakeShoppingRepository(), testClock)
        composeRule.setContent {
            WeekDishTheme {
                PantryScreen(viewModel = viewModel)
            }
        }

        composeRule.onNode(hasSetTextAction()).performTextInput("pates")
        composeRule.onNodeWithText("Pâtes").assertIsDisplayed()
        composeRule.onNodeWithText("Riz").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Effacer la recherche").performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("chocolat")
        composeRule.onNodeWithText("Aucun produit trouvé").assertIsDisplayed()
    }

    @Test
    fun `edit sheet offers a clear field, a quick add and a shopping list shortcut`() {
        var addedQuantity = false
        var shoppingFormToggled = false
        composeRule.setContent {
            WeekDishTheme {
                PantryEditorContent(
                    editor = PantryEditorState(editingItemId = 1L, text = "1,5 kg farine", addQuantityText = "500 g"),
                    onTextChange = {},
                    onExpiryDateChange = {},
                    onSave = {},
                    onDelete = {},
                    onAddQuantity = { addedQuantity = true },
                    onToggleShoppingForm = { shoppingFormToggled = true }
                )
            }
        }

        composeRule.onNodeWithText("Produit et quantité").assertIsDisplayed()
        composeRule.onNodeWithText("Ajouter une quantité").assertIsDisplayed()
        composeRule.onNodeWithText("Ajouter").performScrollTo().performClick()
        assertTrue(addedQuantity)
        composeRule.onNodeWithText("Ajouter à la liste de courses").performScrollTo().performClick()
        assertTrue(shoppingFormToggled)
        composeRule.onNodeWithText("Quantité (facultatif)").assertDoesNotExist()
    }

    @Test
    fun `shopping form asks for an optional quantity before adding`() {
        var addedToShopping = false
        composeRule.setContent {
            WeekDishTheme {
                PantryEditorContent(
                    editor = PantryEditorState(editingItemId = 1L, text = "1,5 kg farine", showShoppingForm = true),
                    onTextChange = {},
                    onExpiryDateChange = {},
                    onSave = {},
                    onDelete = {},
                    onAddToShoppingList = { addedToShopping = true }
                )
            }
        }

        composeRule.onNodeWithText("Quantité (facultatif)").performScrollTo().assertIsDisplayed()
        // The second "Ajouter" belongs to the shopping form; the first one adds to the stock.
        composeRule.onAllNodesWithText("Ajouter")[1].performScrollTo().performClick()
        assertTrue(addedToShopping)
    }

    @Test
    fun `the product field is focused when adding but not when editing`() {
        var editor by mutableStateOf(PantryEditorState(editingItemId = 1L, text = "500 g farine"))
        composeRule.setContent {
            WeekDishTheme {
                key(editor.editingItemId) {
                    PantryEditorContent(
                        editor = editor,
                        onTextChange = {},
                        onExpiryDateChange = {},
                        onSave = {},
                        onDelete = {}
                    )
                }
            }
        }
        composeRule.onAllNodes(hasSetTextAction())[0].assertIsNotFocused()

        editor = PantryEditorState()
        composeRule.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun `add sheet has no quick actions`() {
        composeRule.setContent {
            WeekDishTheme {
                PantryEditorContent(
                    editor = PantryEditorState(),
                    onTextChange = {},
                    onExpiryDateChange = {},
                    onSave = {},
                    onDelete = {}
                )
            }
        }

        composeRule.onNodeWithText("Produit et quantité").assertIsDisplayed()
        composeRule.onNodeWithText("Ajouter une quantité").assertDoesNotExist()
        composeRule.onNodeWithText("Ajouter à la liste de courses").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [34], qualifiers = "fr-w1200dp-h800dp")
    fun `on a wide screen the editor opens in a pane next to the list`() {
        val flour = PantryItem(id = 1L, ingredient = Ingredient(name = "farine"), quantity = 500.0, unit = MeasurementUnit.GRAM)
        var uiState by mutableStateOf(PantryUiState(isLoading = false, items = listOf(flour), hasAnyItems = true))
        var dismissed = false
        composeRule.setContent {
            WeekDishTheme {
                PantryScreenContent(
                    uiState = uiState,
                    onSearchQueryChange = {},
                    onAddClick = {},
                    onItemClick = {},
                    onEditorTextChange = {},
                    onExpiryDateChange = {},
                    onDismissEditor = { dismissed = true },
                    onSave = {},
                    onDelete = {},
                    isTwoPane = true
                )
            }
        }

        composeRule.onNodeWithTag(PANTRY_EDITOR_PANE_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Choisissez un produit").assertIsDisplayed()

        uiState = uiState.copy(editor = PantryEditorState(editingItemId = 1L, original = flour, text = "500 g farine"))
        composeRule.onNodeWithText("Modifier le produit").assertIsDisplayed()
        composeRule.onNodeWithText("farine").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Fermer").performClick()
        assertTrue(dismissed)
    }
}
