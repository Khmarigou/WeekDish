package com.khmarigou.weekdish.data.print

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.print.PrintedIngredient
import com.khmarigou.weekdish.domain.print.RecipePrintContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Robolectric has no PDF engine, so pages are drawn on bitmaps like the PDF pages would be. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecipePageLayoutTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private class BitmapPages : RecipePageLayout.PageTarget {
        val pages = mutableListOf<Bitmap>()
        var open = false

        override fun startPage(number: Int, width: Int, height: Int): Canvas {
            check(!open) { "Page $number started before the previous one was finished" }
            open = true
            val page = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
            pages += page
            return Canvas(page)
        }

        override fun finishPage() {
            check(open) { "No page to finish" }
            open = false
        }
    }

    private fun content(
        steps: List<String> = listOf("Préchauffer le four.", "Cuire 35 minutes."),
        ingredients: List<PrintedIngredient> = listOf(
            PrintedIngredient(200.0, MeasurementUnit.GRAM, "farine", null),
            PrintedIngredient(4.0, MeasurementUnit.PIECE, "pommes", "épluchées")
        )
    ) = RecipePrintContent(
        title = "Tarte aux pommes",
        servings = 6,
        prepTimeMinutes = 20,
        cookTimeMinutes = 35,
        ingredients = ingredients,
        steps = steps,
        imageUri = null
    )

    private fun Bitmap.hasInk(): Boolean {
        for (y in 0 until height step 2) {
            for (x in 0 until width step 2) {
                if (getPixel(x, y) != Color.WHITE) return true
            }
        }
        return false
    }

    @Test
    fun `a short recipe fits on one A4 page`() {
        val target = BitmapPages()

        val count = RecipePageLayout.draw(content(), context.resources, photo = null, target = target)

        assertEquals(1, count)
        assertEquals(1, target.pages.size)
        assertEquals(RecipePageLayout.PAGE_WIDTH, target.pages.single().width)
        assertEquals(RecipePageLayout.PAGE_HEIGHT, target.pages.single().height)
        assertTrue(target.pages.single().hasInk())
        assertTrue(!target.open)
    }

    @Test
    fun `a long recipe continues on the next pages, all of them written on`() {
        val longStep = "Mélanger doucement la pâte en ajoutant le lait petit à petit. ".repeat(40)
        val target = BitmapPages()

        val count = RecipePageLayout.draw(content(steps = List(12) { longStep }), context.resources, null, target)

        assertTrue(count > 2)
        assertEquals(count, target.pages.size)
        assertTrue(target.pages.all { it.hasInk() })
        assertTrue(!target.open)
    }

    @Test
    fun `a photo is drawn above the title`() {
        val photo = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
        val target = BitmapPages()

        RecipePageLayout.draw(content(), context.resources, photo, target)

        val page = target.pages.single()
        assertEquals(Color.RED, page.getPixel(page.width / 2, 100))
    }

    @Test
    fun `a recipe without ingredients nor steps still gives a page`() {
        val target = BitmapPages()

        val count = RecipePageLayout.draw(content(steps = emptyList(), ingredients = emptyList()), context.resources, null, target)

        assertEquals(1, count)
    }
}
