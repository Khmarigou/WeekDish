package com.khmarigou.weekdish.feature.donation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.domain.donation.DonationLink
import com.khmarigou.weekdish.feature.settings.AboutScreenContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DonationUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val openedUris = mutableListOf<String>()
    private val uriHandler = object : UriHandler {
        override fun openUri(uri: String) {
            openedUris += uri
        }
    }

    @Test
    fun `reminder buttons answer and open the Ko-fi page`() {
        var donated = false
        var later = false
        var never = false
        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                WeekDishTheme {
                    DonationReminderContent(
                        onDonate = { donated = true },
                        onLater = { later = true },
                        onNeverAgain = { never = true }
                    )
                }
            }
        }

        composeRule.onNodeWithText("Un petit coup de pouce ?").assertIsDisplayed()
        composeRule.onNodeWithText("Faire un don").performClick()
        assertTrue(donated)
        assertEquals(listOf(DonationLink.URL), openedUris)
        composeRule.onNodeWithText("Plus tard").performClick()
        assertTrue(later)
        composeRule.onNodeWithText("Ne plus afficher").performClick()
        assertTrue(never)
    }

    @Test
    fun `about page offers donations when available`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                WeekDishTheme {
                    AboutScreenContent(appVersion = "1.0", onBackClick = {}, showDonation = true)
                }
            }
        }

        composeRule.onNodeWithText("Soutenir WeekDish").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Faire un don").performScrollTo().performClick()
        assertEquals(listOf(DonationLink.URL), openedUris)
    }

    @Test
    fun `about page hides donations otherwise`() {
        composeRule.setContent {
            WeekDishTheme {
                AboutScreenContent(appVersion = "1.0", onBackClick = {}, showDonation = false)
            }
        }

        composeRule.onNodeWithText("Soutenir WeekDish").assertDoesNotExist()
        composeRule.onNodeWithText("Faire un don").assertDoesNotExist()
    }
}
