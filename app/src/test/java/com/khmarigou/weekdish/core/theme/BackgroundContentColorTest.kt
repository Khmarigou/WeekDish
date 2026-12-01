package com.khmarigou.weekdish.core.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class BackgroundContentColorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `icons on the app background use the theme color in dark theme`() {
        var contentColor = Color.Unspecified
        var onBackground = Color.Unspecified
        composeRule.setContent {
            WeekDishTheme(darkTheme = true, dynamicColor = false) {
                ProvideBackgroundContentColor {
                    contentColor = LocalContentColor.current
                    onBackground = MaterialTheme.colorScheme.onBackground
                }
            }
        }

        // Regression: the settings icon of the recipe list was black, so invisible in dark theme.
        assertEquals(onBackground, contentColor)
        assertNotEquals(Color.Black, contentColor)
    }
}
