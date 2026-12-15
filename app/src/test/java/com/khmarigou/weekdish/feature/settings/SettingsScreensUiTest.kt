package com.khmarigou.weekdish.feature.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.domain.model.AppSettings
import com.khmarigou.weekdish.domain.model.OptionalTab
import com.khmarigou.weekdish.domain.repository.AppLanguage
import com.khmarigou.weekdish.domain.update.AvailableUpdate
import com.khmarigou.weekdish.domain.update.UpdateState
import org.junit.Assert.assertEquals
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
    fun `tabs section toggles optional tabs and hides the planner settings with the planner`() {
        val changes = mutableListOf<Pair<OptionalTab, Boolean>>()
        composeRule.setContent {
            WeekDishTheme {
                SettingsScreenContent(
                    uiState = SettingsUiState(settings = AppSettings(hiddenTabs = setOf(OptionalTab.PLANNER))),
                    actions = SettingsActions(onTabVisibilityChange = { tab, visible -> changes += tab to visible }),
                    isDynamicColorAvailable = true,
                    appVersion = "1.0"
                )
            }
        }

        composeRule.onNodeWithText("Toujours affiché.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Stocks").performScrollTo().performClick()
        composeRule.onNodeWithText("Planning").performScrollTo().performClick()
        assertEquals(listOf(OptionalTab.PANTRY to false, OptionalTab.PLANNER to true), changes)
        composeRule.onNodeWithText("Personnes par défaut").assertDoesNotExist()
    }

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
    fun `settings open the source code on GitHub`() {
        val openedUris = mutableListOf<String>()
        val uriHandler = object : UriHandler {
            override fun openUri(uri: String) {
                openedUris += uri
            }
        }
        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                WeekDishTheme {
                    SettingsScreenContent(
                        uiState = SettingsUiState(),
                        actions = SettingsActions(),
                        isDynamicColorAvailable = true,
                        appVersion = "1.0"
                    )
                }
            }
        }

        composeRule.onNodeWithText("Code source sur GitHub").performScrollTo().performClick()
        assertEquals(listOf("https://github.com/Khmarigou/WeekDish"), openedUris)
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
        composeRule.onNodeWithText("WeekDish ne collecte aucune donnée", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Texte de présentation détaillé à venir.").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Retour").performClick()
        assertTrue(backClicked)
    }

    @Test
    fun `about page opens the privacy policy`() {
        val openedUris = mutableListOf<String>()
        val uriHandler = object : UriHandler {
            override fun openUri(uri: String) {
                openedUris += uri
            }
        }
        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                WeekDishTheme {
                    AboutScreenContent(appVersion = "1.0", onBackClick = {})
                }
            }
        }

        composeRule.onNodeWithText("Lire la politique de confidentialité").performScrollTo().performClick()
        assertEquals(listOf("https://khmarigou.github.io/WeekDish/privacy.html"), openedUris)
    }

    @Test
    @Config(sdk = [34], qualifiers = "en")
    fun `settings are in English on an English device and offer the language choice`() {
        var chosen: AppLanguage? = null
        composeRule.setContent {
            WeekDishTheme {
                SettingsScreenContent(
                    uiState = SettingsUiState(language = AppLanguage.SYSTEM),
                    actions = SettingsActions(onLanguageChange = { chosen = it }),
                    isDynamicColorAvailable = true,
                    appVersion = "1.0"
                )
            }
        }

        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Language").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Français").performScrollTo().performClick()
        assertEquals(AppLanguage.FRENCH, chosen)
        composeRule.onNodeWithText("Source code on GitHub").performScrollTo().assertIsDisplayed()
        // Never edited: the default sites are those of the app language.
        composeRule.onNodeWithText("allrecipes.com").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("marmiton.org").assertDoesNotExist()
    }

    @Test
    fun `an available update is announced at the top and the check can be turned off`() {
        val update = AvailableUpdate(version = "1.3.0", releasePageUrl = "https://example.org")
        var downloaded: AvailableUpdate? = null
        var checkEnabled: Boolean? = null
        composeRule.setContent {
            WeekDishTheme {
                SettingsScreenContent(
                    uiState = SettingsUiState(
                        updates = UpdatesUiState(
                            isSupported = true,
                            checkEnabled = true,
                            state = UpdateState.Available(update, seen = true)
                        )
                    ),
                    actions = SettingsActions(
                        onDownloadUpdate = { downloaded = it },
                        onCheckUpdatesChange = { checkEnabled = it }
                    ),
                    isDynamicColorAvailable = true,
                    appVersion = "1.2.1"
                )
            }
        }

        composeRule.onNodeWithText("WeekDish 1.3.0 est sortie", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Télécharger la mise à jour").performClick()
        assertEquals(update, downloaded)
        composeRule.onNodeWithText("Vérifier les mises à jour").performScrollTo().performClick()
        assertEquals(false, checkEnabled)
    }

    @Test
    fun `a build without update source shows nothing about updates`() {
        composeRule.setContent {
            WeekDishTheme {
                SettingsScreenContent(
                    uiState = SettingsUiState(),
                    actions = SettingsActions(),
                    isDynamicColorAvailable = true,
                    appVersion = "1.2.1"
                )
            }
        }

        composeRule.onNodeWithText("Vérifier les mises à jour").assertDoesNotExist()
        composeRule.onNodeWithText("Mise à jour disponible").assertDoesNotExist()
    }
}
