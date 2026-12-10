package com.khmarigou.weekdish.feature.recipes

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditContent
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditUiState
import com.khmarigou.weekdish.feature.recipes.edit.RecipeTagActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE) // Real text layout: a tap must land on the touched line.
class RecipeEditKeyboardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var view: View
    private var ingredientsText by mutableStateOf("")

    @Test
    fun `the description field scrolls above the open keyboard`() {
        showForm()
        setKeyboardHeight(300.dp)

        // The description is the last field of the form.
        val description = composeRule.onAllNodes(hasSetTextAction()).onLast()
        description.performScrollTo()

        val keyboardTop = form().getBoundsInRoot().bottom - 300.dp
        val descriptionBottom = description.getBoundsInRoot().bottom
        assertTrue(
            "Description ends at $descriptionBottom, below the keyboard top $keyboardTop",
            descriptionBottom <= keyboardTop
        )
    }

    @Test
    fun `the cursor of long ingredients stays above the keyboard when it opens`() {
        showForm(ingredients = longIngredients)
        tapLowInTheIngredients()
        val screenBottom = form().getBoundsInRoot().bottom
        assertTrue(
            "The tapped line should stay on screen, where the keyboard opens: ${cursorBounds()}",
            cursorBottom() > keyboardTop() && cursorBottom() <= screenBottom
        )

        setKeyboardHeight(KEYBOARD_HEIGHT)

        assertCursorVisible()
    }

    @Test
    fun `the cursor of long ingredients stays above the keyboard when it moves`() {
        showForm(ingredients = longIngredients)
        tapLowInTheIngredients()
        setKeyboardHeight(KEYBOARD_HEIGHT)

        ingredients().performTextInputSelection(TextRange(longIngredients.length))
        composeRule.waitForIdle()
        assertCursorVisible()

        ingredients().performTextInputSelection(TextRange(0))
        composeRule.waitForIdle()
        assertCursorVisible()
    }

    @Test
    fun `typing in long ingredients keeps the text, the cursor and its visibility`() {
        showForm(ingredients = longIngredients)
        tapLowInTheIngredients()
        setKeyboardHeight(KEYBOARD_HEIGHT)
        val cursor = selection().end

        ingredients().performTextInput("abc\n")
        composeRule.waitForIdle()

        assertEquals(longIngredients.replaceRange(cursor, cursor, "abc\n"), ingredientsText)
        assertEquals(TextRange(cursor + 4), selection())
        assertCursorVisible()
    }

    @Test
    fun `scrolling by hand and closing the keyboard do not bring the cursor back`() {
        showForm(ingredients = longIngredients)
        tapLowInTheIngredients()
        setKeyboardHeight(KEYBOARD_HEIGHT)

        form().performTouchInput {
            swipe(Offset(centerX, 100.dp.toPx()), Offset(centerX, 220.dp.toPx()), durationMillis = 1_000)
        }
        composeRule.waitForIdle()
        val scrolledTop = ingredients().getUnclippedBoundsInRoot().top
        assertTrue("The cursor should be scrolled out of view", cursorBottom() > keyboardTop())

        setKeyboardHeight(0.dp)

        assertEquals(scrolledTop, ingredients().getUnclippedBoundsInRoot().top)
    }

    @Test
    fun `the page stops scrolling once the cursor at the end of the ingredients is visible`() {
        showForm(ingredients = longIngredients)
        // Puts the last line of the ingredients at the very bottom of the screen.
        val screenBottom = form().getBoundsInRoot().bottom
        ingredients().performScrollTo()
        repeat(20) {
            val hidden = ingredients().getUnclippedBoundsInRoot().bottom - FIELD_PADDING - screenBottom
            if (hidden > 1.dp) {
                form().performTouchInput {
                    val distance = minOf(hidden, 300.dp).toPx() + viewConfiguration.touchSlop
                    val start = Offset(centerX, bottom - 20.dp.toPx())
                    swipe(start, start.copy(y = start.y - distance), durationMillis = 2_000)
                }
                composeRule.waitForIdle()
            }
        }
        form().performTouchInput { click(Offset(right - 40.dp.toPx(), bottom - 8.dp.toPx())) }
        composeRule.waitForIdle()
        assertEquals(TextRange(longIngredients.length), selection())

        // Frame by frame, like the real keyboard: the scroll starts before it is fully open.
        composeRule.mainClock.autoAdvance = false
        for (frame in 1..10) {
            setKeyboardHeight(KEYBOARD_HEIGHT * (frame / 10f))
            composeRule.mainClock.advanceTimeByFrame()
        }
        composeRule.mainClock.advanceTimeBy(5_000)

        assertCursorVisible()
        assertTrue(
            "The page scrolled further than needed: cursor at ${cursorBounds()}",
            cursorBottom() >= keyboardTop() - 40.dp
        )
    }

    private fun showForm(ingredients: String = "") {
        ingredientsText = ingredients
        composeRule.setContent {
            view = LocalView.current
            WeekDishTheme {
                RecipeEditContent(
                    uiState = RecipeEditUiState(isLoading = false, ingredientsText = ingredientsText),
                    onBackClick = {},
                    onSaveClick = {},
                    onTitleChange = {},
                    onIngredientsTextChange = { ingredientsText = it },
                    onDescriptionChange = {},
                    onIncrementServings = {},
                    onDecrementServings = {},
                    onPrepTimeChange = {},
                    onCookTimeChange = {},
                    tagActions = RecipeTagActions()
                )
            }
        }
    }

    private fun setKeyboardHeight(height: Dp) {
        val heightPx = (height.value * view.resources.displayMetrics.density).toInt()
        composeRule.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, heightPx))
                .setVisible(WindowInsetsCompat.Type.ime(), heightPx > 0)
                .build()
            ViewCompat.dispatchApplyWindowInsets(view, insets)
        }
        composeRule.waitForIdle()
    }

    /** Fills the screen with the ingredients, then puts the cursor on a line the keyboard will cover. */
    private fun tapLowInTheIngredients() {
        repeat(3) {
            form().performTouchInput {
                swipe(Offset(centerX, bottom - 20.dp.toPx()), Offset(centerX, 90.dp.toPx()), durationMillis = 1_000)
            }
        }
        form().performTouchInput { click(Offset(centerX, bottom - 60.dp.toPx())) }
        composeRule.waitForIdle()
    }

    /** The first root: the cursor handle opens a window of its own. */
    private fun form() = composeRule.onAllNodes(isRoot()).onFirst()

    /** Title, then ingredients. */
    private fun ingredients() = composeRule.onAllNodes(hasSetTextAction())[1]

    private fun selection(): TextRange =
        ingredients().fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]

    private fun cursorBounds(): ClosedRange<Dp> {
        val layouts = mutableListOf<TextLayoutResult>()
        ingredients().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val cursor = layouts.single().getCursorRect(selection().end)
        val textTop = ingredients().getUnclippedBoundsInRoot().top + FIELD_PADDING
        return with(composeRule.density) { textTop + cursor.top.toDp()..textTop + cursor.bottom.toDp() }
    }

    private fun cursorBottom(): Dp = cursorBounds().endInclusive

    private fun keyboardTop(): Dp = form().getBoundsInRoot().bottom - KEYBOARD_HEIGHT

    private fun assertCursorVisible() {
        val cursor = cursorBounds()
        assertTrue(
            "Cursor at $cursor, not between the top bar and the keyboard top ${keyboardTop()}",
            cursor.start >= TOP_BAR_HEIGHT - 1.dp && cursor.endInclusive <= keyboardTop() + 1.dp
        )
    }

    private companion object {
        val KEYBOARD_HEIGHT = 200.dp
        val TOP_BAR_HEIGHT = 64.dp
        val FIELD_PADDING = 16.dp
        val longIngredients = (1..60).joinToString("\n") { "$it g de farine" }
    }
}
