package com.khmarigou.weekdish.core.ui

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
class UnitLabelUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun show(unit: MeasurementUnit, quantity: Double?) {
        composeRule.setContent {
            Text(formatIngredientMeasure(quantity, unit, unitLabel(unit, quantity)))
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "en")
    fun `countable units are plural in English`() {
        show(MeasurementUnit.CUP, 1.5)
        composeRule.onNodeWithText("1.5 cups").assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "en")
    fun `a single piece stays singular in English`() {
        show(MeasurementUnit.CLOVE, 1.0)
        composeRule.onNodeWithText("1 clove").assertExists()
    }

    @Test
    fun `countable units are plural in French`() {
        show(MeasurementUnit.CLOVE, 7.0)
        composeRule.onNodeWithText("7 gousses").assertExists()
    }

    @Test
    fun `pieces show the quantity alone in French`() {
        show(MeasurementUnit.PIECE, 4.0)
        composeRule.onNodeWithText("4").assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "en")
    fun `pieces show the quantity alone in English`() {
        show(MeasurementUnit.PIECE, 1.0)
        composeRule.onNodeWithText("1").assertExists()
    }
}
