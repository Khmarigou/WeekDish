package com.khmarigou.weekdish.core.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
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

        composeRule.onNodeWithContentDescription("Ranger les achats (2)").performClick()
        assertTrue(actionClicked)
    }
}
