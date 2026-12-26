package com.khmarigou.weekdish.core.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.domain.planner.startOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class WeekToolbarUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val currentWeek = LocalDate.of(2026, 11, 30)

    @Test
    fun `toolbar changes week and offers a shortcut back to the current week`() {
        var weekStart by mutableStateOf(currentWeek)
        var actionClicked = false
        composeRule.setContent {
            WeekDishTheme {
                WeekToolbar(
                    weekStart = weekStart,
                    isCurrentWeek = weekStart == currentWeek,
                    today = currentWeek,
                    onDateSelected = { weekStart = it.startOfWeek() },
                    onPreviousWeek = { weekStart = weekStart.minusWeeks(1) },
                    onNextWeek = { weekStart = weekStart.plusWeeks(1) },
                    onGoToCurrentWeek = { weekStart = currentWeek },
                    action = WeekToolbarAction(Icons.Rounded.Inventory2, "Ranger les achats (2)", { actionClicked = true }, 2)
                )
            }
        }

        composeRule.onNodeWithContentDescription("Semaine du 30 novembre, Cette semaine").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Revenir à cette semaine").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Semaine suivante").performClick()
        assertEquals(currentWeek.plusWeeks(1), weekStart)
        composeRule.onNodeWithContentDescription("Semaine du 7 décembre").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Revenir à cette semaine").performClick()
        assertEquals(currentWeek, weekStart)

        composeRule.onNodeWithContentDescription("Semaine précédente").performClick()
        assertEquals(currentWeek.minusWeeks(1), weekStart)

        composeRule.onNodeWithContentDescription("Semaine du 23 novembre").performClick()
        composeRule.onNodeWithContentDescription("mercredi 11 novembre 2026").performClick()
        composeRule.waitForIdle()
        assertEquals(LocalDate.of(2026, 11, 9), weekStart)
        composeRule.onNodeWithContentDescription("mercredi 11 novembre 2026").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Ranger les achats (2)").performClick()
        assertTrue(actionClicked)
    }

    @Test
    fun `toolbar without action keeps the standard height`() {
        composeRule.setContent {
            WeekDishTheme {
                WeekToolbar(
                    weekStart = currentWeek,
                    isCurrentWeek = true,
                    today = currentWeek,
                    onDateSelected = {},
                    onPreviousWeek = {},
                    onNextWeek = {},
                    onGoToCurrentWeek = {},
                    modifier = Modifier.testTag("toolbar")
                )
            }
        }

        // Regression: the toolbar's "balancing" padding blew it up on the shopping list.
        // The arrow must sit right after the standard 8 dp padding of the toolbar.
        val toolbar = composeRule.onNodeWithTag("toolbar").getUnclippedBoundsInRoot()
        val arrow = composeRule.onNodeWithContentDescription("Semaine précédente").getUnclippedBoundsInRoot()
        val inset = arrow.left - toolbar.left
        assertTrue("arrow inset was $inset", inset <= 24.dp)
        assertTrue("toolbar overflow was ${toolbar.bottom - arrow.bottom}", toolbar.bottom - arrow.bottom <= 48.dp)
    }
}
