package com.khmarigou.weekdish.core.print

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.print.PrintedIngredient
import com.khmarigou.weekdish.domain.print.RecipePrintContent
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class RecipePlainTextTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun content(
        prepTimeMinutes: Int = 20,
        cookTimeMinutes: Int = 35,
        ingredients: List<PrintedIngredient> = listOf(
            PrintedIngredient(200.0, MeasurementUnit.GRAM, "farine", null),
            PrintedIngredient(4.0, MeasurementUnit.PIECE, "pommes", "épluchées")
        ),
        steps: List<String> = listOf("Préchauffer le four.", "Cuire 35 minutes.")
    ) = RecipePrintContent(
        title = "Tarte aux pommes",
        servings = 6,
        prepTimeMinutes = prepTimeMinutes,
        cookTimeMinutes = cookTimeMinutes,
        ingredients = ingredients,
        steps = steps,
        imageUri = "file:///photo.jpg"
    )

    @Test
    fun `the whole recipe is written as text, without the photo`() {
        val text = RecipePlainText.format(content(), context.resources)

        assertEquals(
            """
            Tarte aux pommes
            Pour 6 personnes  ·  Prépa 20 min  ·  Cuisson 35 min

            Ingrédients
            • 200 g farine
            • 4 pommes (épluchées)

            Préparation
            1. Préchauffer le four.
            2. Cuire 35 minutes.
            """.trimIndent(),
            text
        )
    }

    @Test
    fun `several recipes follow one another, set apart by a line`() {
        val single = content(ingredients = emptyList(), steps = emptyList())
        val one = RecipePlainText.format(single, context.resources)

        val text = RecipePlainText.formatAll(listOf(single, single), context.resources)

        assertEquals("$one\n\n————————\n\n$one", text)
        assertEquals(one, RecipePlainText.formatAll(listOf(single), context.resources))
    }

    @Test
    fun `zero times are left out`() {
        val text = RecipePlainText.format(content(prepTimeMinutes = 0, cookTimeMinutes = 0), context.resources)

        assertEquals("Pour 6 personnes", text.lines()[1])
    }

    @Test
    fun `empty sections are left out`() {
        val text = RecipePlainText.format(content(ingredients = emptyList(), steps = emptyList()), context.resources)

        assertEquals("Tarte aux pommes\nPour 6 personnes  ·  Prépa 20 min  ·  Cuisson 35 min", text)
    }

    @Test
    @Config(qualifiers = "en")
    fun `labels follow the app language`() {
        val text = RecipePlainText.format(content(ingredients = emptyList()), context.resources)

        assertEquals(
            """
            Tarte aux pommes
            Serves 6  ·  Prep 20 min  ·  Cook 35 min

            Method
            1. Préchauffer le four.
            2. Cuire 35 minutes.
            """.trimIndent(),
            text
        )
    }
}
