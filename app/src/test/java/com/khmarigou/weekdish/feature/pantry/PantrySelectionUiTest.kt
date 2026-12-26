package com.khmarigou.weekdish.feature.pantry

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.SELECTION_COUNT_TAG
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.feature.shopping.FakeShoppingRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "fr-w400dp-h800dp")
class PantrySelectionUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val items = (1L..30L).map {
        PantryItem(it, Ingredient(name = "produit %02d".format(it)), null, MeasurementUnit.NONE)
    }
    private val pantry = FakePantryRepository(items)

    private fun show() {
        val viewModel = pantryViewModel(pantry, FakeShoppingRepository())
        composeRule.setContent { WeekDishTheme { PantryScreen(viewModel = viewModel) } }
    }

    private fun centerOf(name: String): Offset =
        composeRule.onNodeWithText(name).fetchSemanticsNode().boundsInRoot.center

    private fun assertSelected(text: String) {
        composeRule.onNodeWithTag(SELECTION_COUNT_TAG).assertTextEquals(text)
    }

    @Test
    fun `a long press selects without opening the product, then taps toggle`() {
        show()
        composeRule.onNodeWithText("produit 02").performTouchInput { longClick() }
        assertSelected("1 sélectionné")
        composeRule.onNodeWithText("Modifier le produit").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Ajouter un produit au stock").assertDoesNotExist()

        composeRule.onNodeWithText("produit 05").performClick()
        assertSelected("2 sélectionnés")
        composeRule.onNodeWithText("Modifier le produit").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Quitter la sélection").performClick()
        composeRule.onNodeWithTag(SELECTION_COUNT_TAG).assertDoesNotExist()
    }

    @Test
    fun `dragging after a long press selects the range and dragging back shrinks it`() {
        show()
        val second = centerOf("produit 02")
        val fifth = centerOf("produit 05")
        val third = centerOf("produit 03")
        composeRule.onRoot().performTouchInput {
            down(second)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo(fifth)
        }
        assertSelected("4 sélectionnés")
        composeRule.onRoot().performTouchInput { moveTo(third) }
        assertSelected("2 sélectionnés")
        composeRule.onRoot().performTouchInput { up() }
        assertSelected("2 sélectionnés")
    }

    @Test
    fun `holding the finger at the bottom edge scrolls and keeps selecting`() {
        show()
        val second = centerOf("produit 02")
        composeRule.mainClock.autoAdvance = false
        composeRule.onRoot().performTouchInput {
            down(second)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            moveTo(Offset(centerX, bottom - 2f))
        }
        composeRule.mainClock.advanceTimeBy(6_000)
        composeRule.onRoot().performTouchInput { up() }
        composeRule.mainClock.autoAdvance = true
        assertSelected("29 sélectionnés")
        composeRule.onNodeWithText("produit 30").assertIsDisplayed()
    }

    @Test
    fun `a plain swipe scrolls without selecting`() {
        show()
        composeRule.onRoot().performTouchInput { swipeUp() }
        composeRule.onNodeWithTag(SELECTION_COUNT_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("produit 01").assertDoesNotExist()
    }

    @Test
    fun `accessibility services can start the selection`() {
        show()
        composeRule.onNodeWithText("produit 02").performSemanticsAction(SemanticsActions.OnLongClick)
        assertSelected("1 sélectionné")
    }

    @Test
    fun `deleted products come back with undo`() {
        show()
        composeRule.onNodeWithText("produit 02").performTouchInput { longClick() }
        composeRule.onNodeWithText("produit 03").performClick()
        // The snackbar would time out by itself: the clock moves by hand while it shows.
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("Supprimer la sélection").performClick()
        composeRule.mainClock.advanceTimeBy(1_000)
        assertEquals(28, pantry.items.value.size)
        composeRule.onNodeWithText("2 produits supprimés").assertIsDisplayed()
        composeRule.onNodeWithText("Annuler").performClick()
        composeRule.mainClock.advanceTimeBy(1_000)
        assertTrue(pantry.items.value == items)
    }

    @Test
    fun `the selection is added to the shopping list`() {
        show()
        composeRule.onNodeWithText("produit 02").performTouchInput { longClick() }
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("Ajouter à la liste de courses").performClick()
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.onNodeWithText("1 produit ajouté à la liste de courses").assertIsDisplayed()
    }
}
