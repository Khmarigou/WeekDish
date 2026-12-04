package com.khmarigou.weekdish.feature.recipes

import android.view.View
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditContent
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class RecipeEditKeyboardTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the description field scrolls above the open keyboard`() {
        lateinit var view: View
        composeRule.setContent {
            view = LocalView.current
            WeekDishTheme {
                RecipeEditContent(
                    uiState = RecipeEditUiState(isLoading = false),
                    onBackClick = {},
                    onSaveClick = {},
                    onTitleChange = {},
                    onIngredientsTextChange = {},
                    onStepsTextChange = {},
                    onDescriptionChange = {},
                    onIncrementServings = {},
                    onDecrementServings = {},
                    onPrepTimeChange = {},
                    onCookTimeChange = {},
                    onToggleTag = {},
                    onCustomTagInputChange = {},
                    onAddCustomTag = {}
                )
            }
        }

        val keyboardHeightPx = (300 * view.resources.displayMetrics.density).toInt()
        composeRule.runOnUiThread {
            val keyboardOpen = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, keyboardHeightPx))
                .setVisible(WindowInsetsCompat.Type.ime(), true)
                .build()
            ViewCompat.dispatchApplyWindowInsets(view, keyboardOpen)
        }
        composeRule.waitForIdle()

        // The description is the last field of the form.
        val description = composeRule.onAllNodes(hasSetTextAction()).onLast()
        description.performScrollTo()

        val keyboardTop = composeRule.onRoot().getBoundsInRoot().bottom - 300.dp
        val descriptionBottom = description.getBoundsInRoot().bottom
        assertTrue(
            "Description ends at $descriptionBottom, below the keyboard top $keyboardTop",
            descriptionBottom <= keyboardTop
        )
    }
}
