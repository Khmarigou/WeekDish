package com.khmarigou.weekdish.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class SettingsScreensUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `settings link to the detailed about page`() {
        var aboutOpened = false
        composeRule.setContent {
            WeekDishTheme {
                SettingsScreenContent(
                    uiState = SettingsUiState(),
                    actions = SettingsActions(onAboutClick = { aboutOpened = true }),
                    isDynamicColorAvailable = true,
                    appVersion = "1.0"
                )
            }
        }

        // The settings only show the name and version; the rest lives on the About page.
        composeRule.onNodeWithText("WeekDish 1.0").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Luca Policastro", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("En savoir plus").performScrollTo().performClick()
        assertTrue(aboutOpened)
    }

    @Test
    fun `about page shows version, author and privacy, and goes back`() {
        var backClicked = false
        composeRule.setContent {
            WeekDishTheme {
                AboutScreenContent(appVersion = "1.0", onBackClick = { backClicked = true })
            }
        }

        composeRule.onNodeWithText("WeekDish 1.0").assertIsDisplayed()
        composeRule.onNodeWithText("Luca Policastro", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Gratuite, sans publicité", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Vie privée").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Aucune donnée n’est collectée", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Texte de présentation détaillé à venir.").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Retour").performClick()
        assertTrue(backClicked)
    }
}
