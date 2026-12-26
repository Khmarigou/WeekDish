package com.khmarigou.weekdish.core.ui

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class WeekCalendarUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var picked: LocalDate? = null

    private fun setCalendar(title: String? = null, shownWeekEnabled: Boolean = true) {
        composeRule.setContent {
            WeekDishTheme {
                WeekCalendarContent(
                    weekStart = LocalDate.of(2026, 11, 30),
                    today = LocalDate.of(2026, 12, 9),
                    onDateSelected = { picked = it },
                    title = title,
                    shownWeekEnabled = shownWeekEnabled
                )
            }
        }
    }

    @Test
    fun `calendar opens on the month of the shown week, highlighted as a whole`() {
        setCalendar()

        composeRule.onNodeWithText("Décembre 2026").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("lundi 30 novembre 2026").assertIsSelected()
        composeRule.onNodeWithContentDescription("dimanche 6 décembre 2026").assertIsSelected()
        composeRule.onNodeWithContentDescription("lundi 7 décembre 2026")
            .assertIsNotSelected()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("mercredi 9 décembre 2026, Aujourd’hui").assertIsDisplayed()
    }

    @Test
    fun `user browses the months and picks a day`() {
        setCalendar()

        composeRule.onNodeWithContentDescription("Mois précédent").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Novembre 2026").assertIsDisplayed()

        repeat(2) {
            composeRule.onNodeWithContentDescription("Mois suivant").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithText("Janvier 2027").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("jeudi 14 janvier 2027").performClick()
        assertEquals(LocalDate.of(2027, 1, 14), picked)
    }

    @Test
    fun `the shown week can be highlighted without being pickable`() {
        setCalendar(title = "Copier vers", shownWeekEnabled = false)

        composeRule.onNodeWithText("Copier vers").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("mardi 1 décembre 2026").assertIsSelected().assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("mardi 8 décembre 2026").performClick()
        assertEquals(LocalDate.of(2026, 12, 8), picked)
    }

    @Test
    @Config(sdk = [34], qualifiers = "en")
    fun `calendar follows the app language`() {
        setCalendar()

        composeRule.onNodeWithText("December 2026").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Wednesday, December 9, 2026, Today").assertIsDisplayed()
    }
}
