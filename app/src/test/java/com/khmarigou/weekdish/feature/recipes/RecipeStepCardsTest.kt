package com.khmarigou.weekdish.feature.recipes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.domain.steps.StepDraft
import com.khmarigou.weekdish.domain.steps.StepEdit
import com.khmarigou.weekdish.domain.steps.StepFocus
import com.khmarigou.weekdish.domain.steps.StepList
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditContent
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditUiState
import com.khmarigou.weekdish.feature.recipes.edit.RecipeStepActions
import com.khmarigou.weekdish.feature.recipes.edit.RecipeTagActions
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class RecipeStepCardsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var steps by mutableStateOf(StepList.fromLines(emptyList()))
    private var focus by mutableStateOf<StepFocus?>(null)
    private val galleryRequests = mutableListOf<Long>()

    @Test
    fun `enter starts a new card that takes the cursor`() {
        showForm()
        stepField(0).performTextInput("Couper les carottes.")
        stepField(0).performTextInput("\n")
        composeRule.waitForIdle()

        assertEquals(listOf("Couper les carottes.", ""), steps.map { it.text })
        stepField(1).assertIsFocused()

        stepField(1).performTextInput("Cuire.")
        composeRule.waitForIdle()
        assertEquals(listOf("Couper les carottes.", "Cuire."), steps.map { it.text })
    }

    @Test
    fun `enter in the middle moves the end of the text to the new card`() {
        showForm(listOf("Couper puis cuire."))
        stepField(0).performTextInputSelection(TextRange(7))
        stepField(0).performTextInput("\n")
        composeRule.waitForIdle()

        assertEquals(listOf("Couper ", "puis cuire."), steps.map { it.text })
        stepField(1).assertIsFocused()
        assertEquals(TextRange(0), stepField(1).fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
    }

    @Test
    fun `the add button focuses a new empty card`() {
        showForm(listOf("Couper."))
        composeRule.onNodeWithText("Ajouter une étape").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("Couper.", ""), steps.map { it.text })
        stepField(1).assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `erasing at the start folds the card away into the previous one`() {
        showForm(listOf("Couper.", "Cuire."))
        val fieldsBefore = composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size
        stepField(1).performTextInputSelection(TextRange(0))
        stepField(1).performKeyInput { pressKey(Key.Backspace) }
        composeRule.waitForIdle()

        assertEquals(listOf("Couper.Cuire."), steps.map { it.text })
        // Once its animation is over, the leaving card is no longer drawn.
        composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(fieldsBefore - 1)
        stepField(0).assertIsFocused()
    }

    @Test
    fun `dragging a card by its number moves the step`() {
        showForm(listOf("Couper.", "Cuire.", "Servir."))
        stepField(2).performScrollTo()
        val cardHeight = stepField(1).fetchSemanticsNode().boundsInRoot.top -
            stepField(0).fetchSemanticsNode().boundsInRoot.top
        // The number itself: in the merged tree, its description belongs to the whole text field.
        composeRule.onAllNodesWithContentDescription("Déplacer l'étape", useUnmergedTree = true)[0]
            .performTouchInput {
                down(center)
                // Small steps, like a finger: the cards are reordered as the card passes them.
                repeat(20) { moveBy(Offset(0f, cardHeight * 1.6f / 20)) }
                up()
            }
        composeRule.waitForIdle()

        assertEquals(listOf("Cuire.", "Couper.", "Servir."), steps.map { it.text })
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `screen readers move a step up or down`() {
        showForm(listOf("Couper.", "Cuire."))
        composeRule.onAllNodesWithContentDescription("Déplacer l'étape")[0]
            .performCustomAccessibilityActionWithLabel("Descendre l'étape")
        composeRule.waitForIdle()
        assertEquals(listOf("Cuire.", "Couper."), steps.map { it.text })

        composeRule.onAllNodesWithContentDescription("Déplacer l'étape")[0]
            .performCustomAccessibilityActionWithLabel("Descendre l'étape")
        composeRule.waitForIdle()
        assertEquals(listOf("Couper.", "Cuire."), steps.map { it.text })
    }

    @Test
    fun `the photo button of a card offers the camera and the gallery for that step`() {
        showForm(listOf("Couper.", "Cuire."))
        stepField(1).performScrollTo()
        composeRule.onAllNodesWithContentDescription("Ajouter une photo à l'étape", useUnmergedTree = true)[1]
            .performClick()
        composeRule.onNodeWithText("Choisir dans la galerie").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(steps[1].key), galleryRequests)
    }

    @Test
    fun `a card with a photo shows it and offers to remove it`() {
        showForm(listOf("Couper."))
        steps = listOf(steps.single().copy(imageUri = "file:///step.jpg"))
        stepField(0).performScrollTo()
        composeRule.onNodeWithContentDescription("Photo de l'étape", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Retirer la photo").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<String?>(null), steps.map { it.imageUri })
    }

    private fun showForm(lines: List<String> = emptyList()) {
        steps = StepList.fromLines(lines)
        fun apply(edit: StepEdit) {
            steps = edit.steps
            focus = edit.focus ?: focus
        }
        composeRule.setContent {
            WeekDishTheme {
                RecipeEditContent(
                    uiState = RecipeEditUiState(isLoading = false, steps = steps, stepFocus = focus),
                    onBackClick = {},
                    onSaveClick = {},
                    onTitleChange = {},
                    onIngredientsTextChange = {},
                    onDescriptionChange = {},
                    onIncrementServings = {},
                    onDecrementServings = {},
                    onPrepTimeChange = {},
                    onCookTimeChange = {},
                    tagActions = RecipeTagActions(),
                    stepActions = RecipeStepActions(
                        onTextChange = { key, text, cursor -> apply(StepList.changeText(steps, key, text, cursor)) },
                        onBackspaceAtStart = { apply(StepList.mergeIntoPrevious(steps, it)) },
                        onAdd = { apply(StepList.add(steps)) },
                        onMove = { key, toIndex -> steps = StepList.move(steps, key, toIndex) },
                        onPickFromGallery = { galleryRequests += it },
                        onRemovePhoto = { steps = StepList.setImage(steps, it, null) },
                        onFocusHandled = { focus = null }
                    )
                )
            }
        }
    }

    /** Title and ingredients come first. */
    private fun stepField(index: Int) = composeRule.onAllNodes(hasSetTextAction())[2 + index]
}
