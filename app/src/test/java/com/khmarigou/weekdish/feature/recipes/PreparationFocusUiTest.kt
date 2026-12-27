package com.khmarigou.weekdish.feature.recipes

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertAny
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.KeepScreenOn
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeStep
import com.khmarigou.weekdish.feature.recipes.detail.CookingTimerActions
import com.khmarigou.weekdish.feature.recipes.detail.CookingTimerStatus
import com.khmarigou.weekdish.feature.recipes.detail.CookingTimerUi
import com.khmarigou.weekdish.feature.recipes.detail.CookingTimersUiState
import com.khmarigou.weekdish.feature.recipes.detail.PREPARATION_FOCUS_TAG
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailContent
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailUiState
import com.khmarigou.weekdish.feature.recipes.detail.ScaledIngredientUi
import com.khmarigou.weekdish.feature.recipes.detail.TIMER_HOURS_TAG
import com.khmarigou.weekdish.feature.recipes.detail.TIMER_MINUTES_TAG
import org.junit.Assert.assertEquals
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

    private var timers by mutableStateOf(CookingTimersUiState())
    private var stepToOpen by mutableStateOf<Int?>(null)
    private val started = mutableListOf<Pair<Int, Long>>()
    private val stopped = mutableListOf<Int>()

    private fun timer(stepIndex: Int, durationSeconds: Long, status: CookingTimerStatus = CookingTimerStatus.RUNNING) =
        CookingTimerUi(1, 1L, "Crêpes", stepIndex, durationSeconds, 65, status)

    private fun openFocus() {
        composeRule.onNodeWithContentDescription("Mode focus de la préparation").performScrollTo().performClick()
    }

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
                    onDecrementServings = {},
                    timers = timers,
                    stepToOpen = stepToOpen,
                    onStepOpened = { stepToOpen = null },
                    timerActions = CookingTimerActions(
                        onStart = { stepIndex, seconds -> started += stepIndex to seconds },
                        onStop = { stopped += it }
                    )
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
    fun `a step offers a timer for each duration it gives`() {
        setDetail(listOf(RecipeStep(1L, 1, "Cuire 10 à 15 min."), RecipeStep(2L, 2, "Servir.")))
        openFocus()

        composeRule.onNodeWithContentDescription("Lancer un minuteur de 10 min").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Lancer un minuteur de 15 min").performClick()
        assertEquals(listOf(0 to 900L), started)

        composeRule.onNodeWithText("Suivant").performClick()
        composeRule.onNodeWithText("Étape 2 / 2").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Lancer un minuteur de 15 min").assertIsNotDisplayed()
    }

    @Test
    fun `a running timer replaces its button and stays in view on the other steps`() {
        timers = CookingTimersUiState(listOf(timer(stepIndex = 0, durationSeconds = 600)))
        setDetail(listOf(RecipeStep(1L, 1, "Cuire 10 min."), RecipeStep(2L, 2, "Servir.")))
        openFocus()

        composeRule.onNodeWithContentDescription("Lancer un minuteur de 10 min").assertDoesNotExist()
        composeRule.onNodeWithText("1:05").assertIsDisplayed()

        composeRule.onNodeWithText("Suivant").performClick()
        composeRule.onNodeWithText("Étape 2 / 2").assertIsDisplayed()
        composeRule.onAllNodesWithText("1:05").assertAny(SemanticsMatcher("on screen") { it.boundsInRoot.width > 0f })
    }

    @Test
    fun `a ringing timer can be stopped`() {
        timers = CookingTimersUiState(listOf(timer(0, 600, CookingTimerStatus.RINGING)))
        setDetail(listOf(RecipeStep(1L, 1, "Servir.")))
        openFocus()

        composeRule.onNodeWithText("Terminé !").assertIsDisplayed()
        composeRule.onNodeWithText("Arrêter").performClick()
        assertEquals(listOf(1), stopped)
    }

    @Test
    fun `a custom timer can be started on a step without duration`() {
        setDetail(listOf(RecipeStep(1L, 1, "Cuire jusqu'à ce que ce soit doré.")))
        openFocus()

        composeRule.onNodeWithContentDescription("Minuteur libre").performClick()
        composeRule.onNodeWithText("Lancer").assertIsNotEnabled()
        composeRule.onNodeWithTag(TIMER_HOURS_TAG).performTextInput("1")
        composeRule.onNodeWithTag(TIMER_MINUTES_TAG).performTextInput("5")
        composeRule.onNodeWithText("Lancer").performClick()

        assertEquals(listOf(0 to 3900L), started)
        composeRule.onNodeWithText("Nouveau minuteur").assertDoesNotExist()
    }

    @Test
    fun `a custom timer goes straight to the maximum when the number is too large`() {
        setDetail(listOf(RecipeStep(1L, 1, "Servir.")))
        openFocus()
        composeRule.onNodeWithContentDescription("Minuteur libre").performClick()

        composeRule.onNodeWithTag(TIMER_MINUTES_TAG).performTextInput("60")
        composeRule.onNodeWithTag(TIMER_MINUTES_TAG).assertTextContains("59")
        composeRule.onNodeWithTag(TIMER_HOURS_TAG).performTextInput("30")
        composeRule.onNodeWithTag(TIMER_HOURS_TAG).assertTextContains("24")
        // No longer than 24 hours in all.
        composeRule.onNodeWithTag(TIMER_MINUTES_TAG).assertTextContains("0")
        composeRule.onNodeWithText("Lancer").performClick()

        assertEquals(listOf(0 to 86_400L), started)
    }

    @Test
    fun `leaving with active timers asks whether to stop them`() {
        timers = CookingTimersUiState(
            listOf(
                timer(0, 600),
                timer(0, 900, CookingTimerStatus.PAUSED).copy(id = 2),
                timer(0, 900).copy(id = 3, recipeId = 9L),
                timer(0, 900, CookingTimerStatus.FINISHED).copy(id = 4)
            )
        )
        setDetail(listOf(RecipeStep(1L, 1, "Servir.")))
        openFocus()

        composeRule.onNodeWithContentDescription("Quitter le mode focus").performClick()
        composeRule.onNodeWithText("Arrêter les minuteurs ?").assertIsDisplayed()
        composeRule.onNodeWithText("Arrêter").performClick()

        // Neither the timer of the other recipe nor the finished one.
        assertEquals(listOf(1, 2), stopped)
        composeRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `leaving can keep the timers running`() {
        timers = CookingTimersUiState(listOf(timer(0, 600)))
        setDetail(listOf(RecipeStep(1L, 1, "Servir.")))
        openFocus()

        composeRule.onNodeWithContentDescription("Quitter le mode focus").performClick()
        composeRule.onNodeWithText("Laisser tourner").performClick()

        assertEquals(emptyList<Int>(), stopped)
        composeRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `leaving without active timer asks nothing`() {
        timers = CookingTimersUiState(listOf(timer(0, 600, CookingTimerStatus.FINISHED)))
        setDetail(listOf(RecipeStep(1L, 1, "Servir.")))
        openFocus()

        composeRule.onNodeWithContentDescription("Quitter le mode focus").performClick()
        composeRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `a timer that cannot ring says so`() {
        setDetail(listOf(RecipeStep(1L, 1, "Cuire 10 min.")))
        openFocus()
        val warning = "Notifications désactivées : le minuteur ne sonnera pas."

        timers = CookingTimersUiState(isMuted = true)
        composeRule.onNodeWithText(warning).assertDoesNotExist()
        timers = CookingTimersUiState(listOf(timer(0, 600)), isMuted = true)
        composeRule.onNodeWithText(warning).assertIsDisplayed()
    }

    @Test
    fun `the notification of a timer opens the focus mode on its step, even if already open`() {
        stepToOpen = 1
        setDetail(listOf(RecipeStep(1L, 1, "Couper."), RecipeStep(2L, 2, "Cuire."), RecipeStep(3L, 3, "Servir.")))
        composeRule.onNodeWithText("Étape 2 / 3").assertIsDisplayed()

        composeRule.onNodeWithText("Suivant").performClick()
        composeRule.onNodeWithText("Étape 3 / 3").assertIsDisplayed()
        stepToOpen = 1
        composeRule.onNodeWithText("Étape 2 / 3").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Quitter le mode focus").performClick()
        composeRule.onNode(isDialog()).assertDoesNotExist()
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
