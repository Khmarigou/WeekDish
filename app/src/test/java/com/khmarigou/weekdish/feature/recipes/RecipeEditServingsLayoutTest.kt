package com.khmarigou.weekdish.feature.recipes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.feature.recipes.edit.ServingsAndTimesSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Regression: the "+" button of the servings was squeezed to 1 dp on a phone, and gone with a large font. */
// Real text widths, which decide how much room is left for the buttons.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "fr-w914dp-h914dp")
class RecipeEditServingsLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    /** Lays the section out in [width], checks the buttons and returns the top of the servings and of each time. */
    private fun layOut(width: Dp, fontScale: Float): List<Dp> {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                WeekDishTheme {
                    Box(Modifier.width(width)) {
                        ServingsAndTimesSection(
                            baseServings = 12,
                            prepTimeText = "",
                            cookTimeText = "",
                            onIncrementServings = {},
                            onDecrementServings = {},
                            onPrepTimeChange = {},
                            onCookTimeChange = {}
                        )
                    }
                }
            }
        }
        val buttons = listOf("Diminuer le nombre de personnes", "Augmenter le nombre de personnes").map { button ->
            composeRule.onNodeWithContentDescription(button)
                .assertIsDisplayed()
                .assertWidthIsAtLeast(ICON_BUTTON_SIZE)
                .assertHeightIsAtLeast(ICON_BUTTON_SIZE)
                .getUnclippedBoundsInRoot()
        }
        assertTrue("The + button ends at ${buttons[1].right}, outside $width", buttons[1].right <= width)

        val times = composeRule.onAllNodes(hasSetTextAction())
        val timeBounds = listOf(times[0], times[1]).map { it.getUnclippedBoundsInRoot() }
        return listOf(buttons[1].top) + timeBounds.map { it.top }
    }

    @Test
    fun `on a phone the times go below the servings, side by side`() {
        val (servings, prep, cook) = layOut(width = 379.dp, fontScale = 1f)

        assertTrue(prep > servings + ICON_BUTTON_SIZE)
        assertEquals(prep, cook)
    }

    @Test
    fun `everything stays on one line when there is room`() {
        val (servings, prep, cook) = layOut(width = 608.dp, fontScale = 1f)

        assertTrue(prep < servings + ICON_BUTTON_SIZE)
        assertEquals(prep, cook)
    }

    @Test
    fun `on a small phone with the largest font each block has its line`() {
        val (servings, prep, cook) = layOut(width = 288.dp, fontScale = 2f)

        assertTrue(prep > servings + ICON_BUTTON_SIZE)
        assertTrue(cook > prep)
    }

    private companion object {
        /** Drawn size of a Material icon button, which reserves 48 dp for touch when it is not squeezed. */
        val ICON_BUTTON_SIZE = 40.dp
    }
}
