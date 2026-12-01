package com.khmarigou.weekdish.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class WeekSwipeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val currentWeek = LocalDate.of(2026, 11, 30)
    private var weekStart by mutableStateOf(currentWeek)

    private fun setContent() {
        composeRule.setContent {
            Box(
                modifier = Modifier
                    .size(400.dp)
                    .weekSwipe(
                        weekStart = weekStart,
                        onPreviousWeek = { weekStart = weekStart.minusWeeks(1) },
                        onNextWeek = { weekStart = weekStart.plusWeeks(1) }
                    )
                    .testTag(TAG)
            )
        }
    }

    @Test
    fun `swiping left shows the next week and swiping right the previous one`() {
        setContent()

        composeRule.onNodeWithTag(TAG).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertEquals(currentWeek.plusWeeks(1), weekStart)

        composeRule.onNodeWithTag(TAG).performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(TAG).performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertEquals(currentWeek.minusWeeks(1), weekStart)
    }

    @Test
    fun `a short swipe keeps the same week`() {
        setContent()

        composeRule.onNodeWithTag(TAG).performTouchInput {
            swipe(start = center, end = center + Offset(60f, 0f))
        }
        composeRule.waitForIdle()

        assertEquals(currentWeek, weekStart)
    }

    private companion object {
        const val TAG = "week_swipe"
    }
}
