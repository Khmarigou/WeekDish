package com.khmarigou.weekdish.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.ContentWidth
import com.khmarigou.weekdish.core.ui.centeredMaxWidth
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AdaptiveLayoutUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `navigation rail offers the four tabs and reports the chosen one`() {
        var selected: TopLevelDestination? = null
        composeRule.setContent {
            WeekDishTheme {
                WeekDishNavigationRailContent(
                    selectedDestination = TopLevelDestination.RECIPES,
                    onSelectDestination = { selected = it }
                )
            }
        }

        composeRule.onNodeWithTag(NAVIGATION_RAIL_TAG).assertExists()
        composeRule.onNodeWithText("Recettes").assertIsSelected()
        composeRule.onNodeWithText("Courses").performClick()
        assertEquals(TopLevelDestination.SHOPPING, selected)
    }

    @Test
    @Config(sdk = [34], qualifiers = "fr-w1200dp-h800dp")
    fun `content keeps a readable width on a wide screen and is centred`() {
        composeRule.setContent {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .centeredMaxWidth(ContentWidth.Form)
                        .fillMaxWidth()
                        .height(10.dp)
                        .testTag("content")
                )
            }
        }

        composeRule.onNodeWithTag("content")
            .assertWidthIsEqualTo(640.dp)
            .assertLeftPositionInRootIsEqualTo(280.dp)
    }

    @Test
    @Config(sdk = [34], qualifiers = "fr-w360dp-h740dp")
    fun `content takes the whole width on a phone`() {
        composeRule.setContent {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .centeredMaxWidth(ContentWidth.Form)
                        .fillMaxWidth()
                        .height(10.dp)
                        .testTag("content")
                )
            }
        }

        composeRule.onNodeWithTag("content").assertWidthIsEqualTo(360.dp)
    }
}
