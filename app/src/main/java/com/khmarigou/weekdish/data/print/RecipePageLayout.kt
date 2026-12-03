package com.khmarigou.weekdish.data.print

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.ui.formatIngredientEditableLine
import com.khmarigou.weekdish.core.ui.unitLabel
import com.khmarigou.weekdish.domain.print.RecipePrintContent
import java.util.Locale

/**
 * Draws a recipe on A4 pages: photo, title, servings and times, ingredients, then numbered steps.
 * Text that does not fit on a page continues on the next one, line by line.
 */
internal object RecipePageLayout {

    /** Where pages are drawn: a PDF document, or a plain bitmap in tests (Robolectric has no PDF engine). */
    interface PageTarget {
        fun startPage(number: Int, width: Int, height: Int): Canvas
        fun finishPage()
    }

    /** Lays [content] out on [target]; returns the number of pages drawn. */
    fun draw(content: RecipePrintContent, res: Resources, photo: Bitmap?, target: PageTarget): Int =
        PageWriter(target).run {
            photo?.let { drawPhoto(it) }
            drawText(content.title, titlePaint)
            val details = buildList {
                add(res.getQuantityString(R.plurals.recipe_print_servings, content.servings, content.servings))
                if (content.prepTimeMinutes > 0) {
                    add(res.getString(R.string.recipe_detail_prep_time, content.prepTimeMinutes))
                }
                if (content.cookTimeMinutes > 0) {
                    add(res.getString(R.string.recipe_detail_cook_time, content.cookTimeMinutes))
                }
            }
            space(SMALL_GAP)
            drawText(details.joinToString(DETAILS_SEPARATOR), detailsPaint)

            if (content.ingredients.isNotEmpty()) {
                drawHeading(res.getString(R.string.recipe_detail_ingredients_section))
                content.ingredients.forEach { item ->
                    val line = formatIngredientEditableLine(
                        quantity = item.quantity,
                        unit = item.unit,
                        unitLabel = res.unitLabel(item.unit, item.quantity),
                        name = item.name,
                        note = item.note
                    )
                    drawListItem(BULLET, line)
                    space(ITEM_GAP)
                }
            }
            if (content.steps.isNotEmpty()) {
                drawHeading(res.getString(R.string.recipe_detail_steps_section))
                content.steps.forEachIndexed { index, step ->
                    drawListItem(String.format(Locale.getDefault(), "%d.", index + 1), step)
                    space(STEP_GAP)
                }
            }
            finish()
        }

    private class PageWriter(private val target: PageTarget) {
        private var current: Canvas? = null
        private var pageNumber = 0
        private var y = MARGIN

        private val canvas: Canvas
            get() = current ?: newPage()

        private val remaining: Float
            get() = PAGE_HEIGHT - MARGIN - y

        private fun newPage(): Canvas {
            if (current != null) target.finishPage()
            pageNumber++
            y = MARGIN
            return target.startPage(pageNumber, PAGE_WIDTH, PAGE_HEIGHT).also { current = it }
        }

        private fun ensureRoom(height: Float) {
            if (current == null || (height > remaining && y > MARGIN)) newPage()
        }

        fun finish(): Int {
            ensureRoom(0f)
            target.finishPage()
            current = null
            return pageNumber
        }

        fun space(height: Float) {
            if (current != null && remaining > height) y += height
        }

        fun drawPhoto(photo: Bitmap) {
            val scale = minOf(CONTENT_WIDTH / photo.width, PHOTO_MAX_HEIGHT / photo.height)
            val width = photo.width * scale
            val height = photo.height * scale
            ensureRoom(height)
            val left = MARGIN + (CONTENT_WIDTH - width) / 2
            canvas.drawBitmap(photo, null, RectF(left, y, left + width, y + height), photoPaint)
            y += height + LARGE_GAP
        }

        fun drawText(text: String, paint: TextPaint) {
            drawLayout(layoutOf(text, paint, CONTENT_WIDTH), MARGIN)
        }

        fun drawHeading(text: String) {
            val heading = layoutOf(text, headingPaint, CONTENT_WIDTH)
            // A heading never ends a page alone: it moves with the start of its first item.
            ensureRoom(LARGE_GAP + heading.height + KEEP_WITH_HEADING)
            if (y > MARGIN) y += LARGE_GAP
            drawLayout(heading, MARGIN)
            y += SMALL_GAP
        }

        /** Draws [text] with [marker] ("•", "1.") hanging in the left margin of its first line. */
        fun drawListItem(marker: String, text: String) {
            val markerLayout = layoutOf(marker, bodyPaint, LIST_INDENT)
            val textLayout = layoutOf(text, bodyPaint, CONTENT_WIDTH - LIST_INDENT)
            drawLayout(textLayout, MARGIN + LIST_INDENT, markerLayout)
        }

        private fun drawLayout(layout: StaticLayout, x: Float, marker: StaticLayout? = null) {
            var line = 0
            while (line < layout.lineCount) {
                ensureRoom(lineHeight(layout, line))
                var end = line
                while (end < layout.lineCount && layout.getLineBottom(end) - layout.getLineTop(line) <= remaining) end++
                // A single line taller than a whole page is drawn anyway rather than looping forever.
                if (end == line) end = line + 1
                val top = layout.getLineTop(line).toFloat()
                val bottom = layout.getLineBottom(end - 1).toFloat()
                if (line == 0 && marker != null) {
                    canvas.save()
                    canvas.translate(MARGIN, y)
                    marker.draw(canvas)
                    canvas.restore()
                }
                canvas.save()
                canvas.translate(x, y - top)
                canvas.clipRect(0f, top, layout.width.toFloat(), bottom)
                layout.draw(canvas)
                canvas.restore()
                y += bottom - top
                line = end
                if (line < layout.lineCount) newPage()
            }
        }

        private fun lineHeight(layout: StaticLayout, line: Int): Float =
            (layout.getLineBottom(line) - layout.getLineTop(line)).toFloat()

        private fun layoutOf(text: String, paint: TextPaint, width: Float): StaticLayout =
            StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, LINE_SPACING)
                .setIncludePad(false)
                .build()
    }

    private const val BULLET = "•"
    private const val DETAILS_SEPARATOR = "  ·  "

    // A4 in PostScript points (1/72 inch).
    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842
    private const val MARGIN = 48f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN
    private const val PHOTO_MAX_HEIGHT = 200f
    private const val LIST_INDENT = 20f
    private const val SMALL_GAP = 6f
    private const val ITEM_GAP = 3f
    private const val STEP_GAP = 8f
    private const val LARGE_GAP = 18f
    private const val KEEP_WITH_HEADING = 40f
    private const val LINE_SPACING = 1.15f

    private val titlePaint = textPaint(22f, Color.BLACK, Typeface.BOLD)
    private val headingPaint = textPaint(15f, Color.BLACK, Typeface.BOLD)
    private val bodyPaint = textPaint(11.5f, Color.BLACK, Typeface.NORMAL)
    private val detailsPaint = textPaint(11f, Color.DKGRAY, Typeface.NORMAL)
    private val photoPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    private fun textPaint(size: Float, color: Int, style: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = Typeface.create(Typeface.SANS_SERIF, style)
    }
}
