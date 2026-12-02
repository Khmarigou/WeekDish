package com.khmarigou.weekdish.core.ui

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.units.IngredientParser
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.recipesearch.RecipeWebSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class RandomExampleTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun examples(arrayRes: Int): List<String> =
        ApplicationProvider.getApplicationContext<Context>().resources.getStringArray(arrayRes).toList()

    /** Long lists so the same example rarely comes back, and every example is understood by the app. */
    private fun checkExamples() {
        val dishes = examples(R.array.examples_dishes)
        val lines = examples(R.array.examples_ingredient_lines)
        val quantities = examples(R.array.examples_quantities)
        val sites = examples(R.array.examples_recipe_sites)
        listOf(dishes, lines).forEach { assertTrue(it.size >= 30 && it.distinct().size == it.size) }
        listOf(quantities, sites).forEach { assertTrue(it.size >= 10 && it.distinct().size == it.size) }

        lines.forEach { line ->
            val parsed = IngredientParser.parseLine(line)
            assertNotNull(line, parsed?.quantity)
            assertTrue(line, parsed?.unit != MeasurementUnit.NONE && parsed?.name?.isNotBlank() == true)
        }
        quantities.forEach { assertNotNull(it, IngredientParser.parseAmount(it)) }
        sites.forEach { assertEquals(it, RecipeWebSearch.normalizeSite(it)) }
        assertTrue(dishes.all { it.isNotBlank() })
    }

    @Test
    fun `French examples are varied and valid`() = checkExamples()

    @Test
    @Config(sdk = [34], qualifiers = "en")
    fun `English examples are varied and valid`() = checkExamples()

    @Test
    fun `the field shows one of the examples`() {
        var shown = ""
        composeRule.setContent { shown = rememberRandomExample(R.array.examples_dishes); Text(shown) }
        assertTrue(shown in examples(R.array.examples_dishes))
        composeRule.onNodeWithText(shown).assertExists()
    }
}
