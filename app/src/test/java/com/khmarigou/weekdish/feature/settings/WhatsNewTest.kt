package com.khmarigou.weekdish.feature.settings

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class WhatsNewTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `the installed version has release notes, listed first`() {
        val installed = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

        // Fails when versionName is bumped without adding its notes to releaseHistory.
        assertEquals(installed.substringBefore('-'), releaseHistory.first().version)
        assertEquals(releaseHistory.size, releaseHistory.map { it.version }.toSet().size)
    }

    @Test
    fun `every version has notes in French and English`() {
        for (locale in listOf(Locale.FRENCH, Locale.ENGLISH)) {
            val configuration = Configuration(context.resources.configuration).apply { setLocale(locale) }
            val resources = context.createConfigurationContext(configuration).resources
            for (release in releaseHistory) {
                val changes = resources.getStringArray(release.changesRes)
                assertTrue("${release.version} in $locale", changes.isNotEmpty() && changes.all { it.isNotBlank() })
            }
        }
        val french = context.resources.getStringArray(releaseHistory.first().changesRes)
        val english = context.createConfigurationContext(
            Configuration(context.resources.configuration).apply { setLocale(Locale.ENGLISH) }
        ).resources.getStringArray(releaseHistory.first().changesRes)
        assertEquals(french.size, english.size)
    }

    @Test
    fun `settings open the what's new page`() {
        var whatsNewOpened = false
        composeRule.setContent {
            WeekDishTheme {
                SettingsScreenContent(
                    uiState = SettingsUiState(),
                    actions = SettingsActions(onWhatsNewClick = { whatsNewOpened = true }),
                    isDynamicColorAvailable = true,
                    appVersion = "1.1"
                )
            }
        }
        composeRule.onNodeWithText("Nouveautés").performScrollTo().performClick()
        assertTrue(whatsNewOpened)
    }

    @Test
    fun `the what's new page lists versions and marks the installed one`() {
        composeRule.setContent {
            WeekDishTheme {
                WhatsNewScreenContent(
                    releases = listOf(ReleaseNotesUi("1.1", listOf("Nouveau")), ReleaseNotesUi("1.0", listOf("Ancien"))),
                    installedVersion = "1.1-debug",
                    onBackClick = {}
                )
            }
        }
        composeRule.onNodeWithText("Version 1.1").assertIsDisplayed()
        composeRule.onNodeWithText("Installée").assertIsDisplayed()
        composeRule.onNodeWithText("Ancien").assertIsDisplayed()
    }
}
