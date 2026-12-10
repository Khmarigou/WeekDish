package com.khmarigou.weekdish.feature.recipes

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.KeepScreenOn
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeStep
import com.khmarigou.weekdish.feature.recipes.detail.PREPARATION_FOCUS_TAG
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailContent
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailUiState
import com.khmarigou.weekdish.feature.recipes.detail.ScaledIngredientUi
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PreparationFocusUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun inFocusMode(text: String): SemanticsMatcher = hasText(text) and hasAnyAncestor(isDialog())

    private fun setDetail(steps: List<RecipeStep>) {
        composeRule.setContent {
            WeekDishTheme {
                RecipeDetailContent(
                    uiState = RecipeDetailUiState(
                        isLoading = false,
                        recipe = Recipe(id = 1L, title = "Crêpes", baseServings = 4, steps = steps),
                        desiredServings = 6,
                        scaledIngredients = listOf(
                            ScaledIngredientUi("Farine", 300.0, MeasurementUnit.GRAM, null)
                        )
                    ),
                    onBackClick = {},
                    onEditClick = {},
                    onDeleteClick = {},
                    onDismissDelete = {},
                    onConfirmDelete = {},
                    onIncrementServings = {},
                    onDecrementServings = {}
                )
            }
        }
    }

    @Test
    fun `focus mode shows one step at a time and closes on the last one`() {
        setDetail(
            listOf(
                RecipeStep(1L, 1, "Mélanger la farine et les œufs."),
                RecipeStep(2L, 2, "Cuire à la poêle.")
            )
        )

        composeRule.onNodeWithContentDescription("Mode focus de la préparation").performScrollTo().performClick()
        composeRule.onNodeWithTag(PREPARATION_FOCUS_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Étape 1 / 2").assertIsDisplayed()
        composeRule.onNodeWithText("Précédent").assertIsNotEnabled()

        composeRule.onNodeWithText("Suivant").performClick()
        composeRule.onNodeWithText("Étape 2 / 2").assertIsDisplayed()
        composeRule.onNode(inFocusMode("Cuire à la poêle.")).assertIsDisplayed()

        composeRule.onNodeWithText("Terminé").performClick()
        composeRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `focus mode lists the scaled ingredients on demand`() {
        setDetail(listOf(RecipeStep(1L, 1, "Mélanger.")))

        composeRule.onNodeWithContentDescription("Mode focus de la préparation").performScrollTo().performClick()
        composeRule.onNode(inFocusMode("Ingrédients")).performClick()
        composeRule.onNodeWithText("Pour 6 personnes").assertIsDisplayed()
        // Once in the recipe behind, once in the sheet.
        composeRule.onAllNodesWithText("300 g · Farine").assertCountEquals(2)
    }

    @Test
    fun `a step photo opens the focus mode on its step, with the photo in large`() {
        setDetail(
            listOf(
                RecipeStep(1L, 1, "Couper les pommes."),
                RecipeStep(2L, 2, "", imageUri = "file:///plated.jpg"),
                RecipeStep(3L, 3, "Servir.")
            )
        )

        composeRule.onNodeWithContentDescription("Photo de l'étape").performScrollTo().performClick()

        composeRule.onNodeWithText("Étape 2 / 3").assertIsDisplayed()
        composeRule.onNode(hasContentDescription("Photo de l'étape") and hasAnyAncestor(isDialog())).assertExists()
    }

    @Test
    fun `no focus button when the recipe has no step`() {
        setDetail(emptyList())

        composeRule.onNodeWithContentDescription("Mode focus de la préparation").assertDoesNotExist()
    }

    @Test
    fun `KeepScreenOn keeps the screen awake only while shown`() {
        var shown by mutableStateOf(true)
        lateinit var view: View
        composeRule.setContent {
            view = LocalView.current
            if (shown) KeepScreenOn()
        }
        composeRule.runOnIdle { assertTrue(view.keepScreenOn) }

        shown = false
        composeRule.runOnIdle { assertFalse(view.keepScreenOn) }
    }
}
