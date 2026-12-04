package com.khmarigou.weekdish.feature.recipes.detail

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.units.MeasurementUnit
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class IngredientDisplayLineTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun show(item: ScaledIngredientUi) {
        composeRule.setContent { Text(item.displayLine()) }
    }

    @Test
    fun `an ingredient without unit reads as a count before its name`() {
        show(ScaledIngredientUi("Œufs", 4.0, MeasurementUnit.PIECE, null))
        composeRule.onNodeWithText("4 Œufs").assertExists()
    }

    @Test
    fun `an ingredient with a unit keeps the separator`() {
        show(ScaledIngredientUi("Farine", 300.0, MeasurementUnit.GRAM, "tamisée"))
        composeRule.onNodeWithText("300 g · Farine (tamisée)").assertExists()
    }
}
