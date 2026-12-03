package com.khmarigou.weekdish.data.print

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.khmarigou.weekdish.data.image.FileRecipeImageStore
import com.khmarigou.weekdish.data.share.safeFileName
import com.khmarigou.weekdish.domain.print.RecipePrintContent
import com.khmarigou.weekdish.domain.repository.RecipePdfExporter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/** Writes a recipe laid out by [RecipePageLayout] into an A4 PDF file. */
class AndroidRecipePdfExporter(
    private val context: Context,
    private val imageFiles: FileRecipeImageStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : RecipePdfExporter {

    override suspend fun createPdf(content: RecipePrintContent): String {
        val file = writePdf(content)
        return FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file).toString()
    }

    /** Writes the PDF in the cache and returns it. */
    internal suspend fun writePdf(content: RecipePrintContent): File = withContext(ioDispatcher) {
        // Only the last PDF is kept: the receiving app or the print service has read it by the next one.
        val dir = File(context.cacheDir, PDF_DIR).apply {
            deleteRecursively()
            mkdirs()
        }
        val file = File(dir, safeFileName(content.title, EXTENSION))
        val document = PdfDocument()
        val photo = loadPhoto(content.imageUri)
        try {
            RecipePageLayout.draw(content, localizedResources(), photo, PdfPageTarget(document))
            file.outputStream().use { document.writeTo(it) }
        } finally {
            document.close()
        }
        file
    }

    /**
     * The application context may not follow the language picked in the app; the default locale does.
     * Lint warns about bundle language splits: this only reads strings for a language the app already shows.
     */
    @SuppressLint("AppBundleLocaleChanges")
    private fun localizedResources(): Resources {
        val config = Configuration(context.resources.configuration).apply { setLocale(Locale.getDefault()) }
        return context.createConfigurationContext(config).resources
    }

    /** A photo stored by the app is read from its file; a web image comes from Coil's cache or the network. */
    private suspend fun loadPhoto(imageUri: String?): Bitmap? {
        if (imageUri.isNullOrBlank()) return null
        val file = imageFiles.ownedFile(imageUri) ?: return loadWebPhoto(imageUri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= PHOTO_MAX_PIXELS || bounds.outHeight / (sample * 2) >= PHOTO_MAX_PIXELS) {
            sample *= 2
        }
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    /** Without network nor cached copy the recipe is printed without its photo rather than failing. */
    private suspend fun loadWebPhoto(url: String): Bitmap? {
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(PHOTO_MAX_PIXELS)
            // Drawn on a PDF canvas, which cannot read hardware bitmaps.
            .allowHardware(false)
            .build()
        val result = SingletonImageLoader.get(context).execute(request)
        return (result as? SuccessResult)?.image?.toBitmap()
    }

    private class PdfPageTarget(private val document: PdfDocument) : RecipePageLayout.PageTarget {
        private var page: PdfDocument.Page? = null

        override fun startPage(number: Int, width: Int, height: Int) =
            document.startPage(PdfDocument.PageInfo.Builder(width, height, number).create())
                .also { page = it }
                .canvas

        override fun finishPage() {
            page?.let { document.finishPage(it) }
            page = null
        }
    }

    companion object {
        private const val EXTENSION = ".pdf"
        private const val PDF_DIR = "pdf"
        private const val AUTHORITY_SUFFIX = ".fileprovider"
        private const val PHOTO_MAX_PIXELS = 1200
    }
}
