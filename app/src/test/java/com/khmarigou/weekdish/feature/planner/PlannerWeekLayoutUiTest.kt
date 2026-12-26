package com.khmarigou.weekdish.feature.planner

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PlannerWeekLayoutUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setPlanner() {
        composeRule.setContent {
            WeekDishTheme {
                PlannerScreenContent(
                    uiState = PlannerUiState(isLoading = false, weekStart = LocalDate.of(2026, 11, 30), today = LocalDate.of(2026, 12, 2)),
                    actions = PlannerActions()
                )
            }
        }
    }

    @Test
    fun `layout follows the available width`() {
        assertEquals(GridCells.Fixed(1), plannerLayoutFor(400.dp).columns)
        assertFalse(plannerLayoutFor(400.dp).stackedSlots)
        assertEquals(GridCells.Adaptive(320.dp), plannerLayoutFor(800.dp).columns)
        assertFalse(plannerLayoutFor(800.dp).stackedSlots)
        assertEquals(GridCells.Fixed(7), plannerLayoutFor(1200.dp).columns)
        assertTrue(plannerLayoutFor(1200.dp).stackedSlots)
    }

    @Test
    @Config(sdk = [34], qualifiers = "fr-w1200dp-h800dp")
    fun `a wide tablet shows the whole week side by side`() {
        setPlanner()

        val monday = composeRule.onNodeWithTag(dayTag(DayOfWeek.MONDAY)).getUnclippedBoundsInRoot()
        val sunday = composeRule.onNodeWithTag(dayTag(DayOfWeek.SUNDAY)).getUnclippedBoundsInRoot()
        assertEquals(monday.top, sunday.top)
        assertTrue(sunday.left > monday.left)
    }

    @Test
    @Config(sdk = [34], qualifiers = "fr-w360dp-h800dp")
    fun `the button back to this week pushes the servings from the middle to the right edge`() {
        val today = LocalDate.of(2026, 12, 2)
        var isCurrentWeek by mutableStateOf(true)
        composeRule.setContent {
            WeekDishTheme {
                PlannerScreenContent(
                    uiState = PlannerUiState(
                        isLoading = false,
                        weekStart = LocalDate.of(2026, 11, 30),
                        today = today,
                        isCurrentWeek = isCurrentWeek
                    ),
                    actions = PlannerActions(onGoToCurrentWeek = { isCurrentWeek = true })
                )
            }
        }
        val back = composeRule.onNodeWithContentDescription("Revenir à cette semaine")
        val decrease = composeRule.onNodeWithContentDescription("Diminuer le nombre de personnes de la semaine")
        back.assertDoesNotExist()
        val increase = composeRule.onNodeWithContentDescription("Augmenter le nombre de personnes de la semaine")
        val servingsBefore = decrease.getUnclippedBoundsInRoot()
        val label = composeRule.onNodeWithText("Personnes").getUnclippedBoundsInRoot()
        // The touch target of the last button extends 4 dp past its bounds.
        val center = (label.left + increase.getUnclippedBoundsInRoot().right + 4.dp) / 2
        assertEquals(180f, center.value, 1f)

        isCurrentWeek = false
        composeRule.waitForIdle()
        val servingsAfter = decrease.getUnclippedBoundsInRoot()
        assertTrue(servingsAfter.left > servingsBefore.left)
        assertEquals(servingsBefore.top, servingsAfter.top)
        assertTrue(back.getUnclippedBoundsInRoot().right < servingsAfter.left)
        assertTrue(increase.getUnclippedBoundsInRoot().right >= 336.dp)

        back.performClick()
        composeRule.waitForIdle()
        assertTrue(isCurrentWeek)
        back.assertDoesNotExist()
        assertEquals(servingsBefore, decrease.getUnclippedBoundsInRoot())
    }

    @Test
    @Config(sdk = [34], qualifiers = "fr-w400dp-h800dp")
    fun `the header stays in place while a swipe moves the days`() {
        setPlanner()
        val header = composeRule.onNodeWithContentDescription("Diminuer le nombre de personnes de la semaine")
        val before = header.getUnclippedBoundsInRoot()

        composeRule.onNodeWithTag(PLANNER_WEEK_TAG).performTouchInput {
            down(center)
            moveBy(Offset(-200f, 0f))
        }

        assertEquals(before, header.getUnclippedBoundsInRoot())
        val monday = composeRule.onNodeWithTag(dayTag(DayOfWeek.MONDAY)).getUnclippedBoundsInRoot()
        assertTrue("Monday was at ${monday.left}", monday.left < 16.dp)
    }

    @Test
    @Config(sdk = [34], qualifiers = "fr-w400dp-h800dp")
    fun `a phone shows one day per row`() {
        setPlanner()

        val monday = composeRule.onNodeWithTag(dayTag(DayOfWeek.MONDAY)).getUnclippedBoundsInRoot()
        val tuesday = composeRule.onNodeWithTag(dayTag(DayOfWeek.TUESDAY)).getUnclippedBoundsInRoot()
        assertEquals(monday.left, tuesday.left)
        assertTrue(tuesday.top > monday.top)
    }
}
