package com.khmarigou.weekdish.data.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.scale
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import com.khmarigou.weekdish.domain.repository.RecipeImageStore
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Stores recipe photos as JPEG files under `files/recipe_images`, so they survive the removal of the
 * original from the gallery. Photos are downsized: a recipe card never needs a 12 Mpx picture.
 */
class FileRecipeImageStore(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : RecipeImageStore {

    private val imagesDir: File
        get() = File(context.filesDir, IMAGES_DIR).apply { mkdirs() }

    override suspend fun importImage(sourceUri: String): String? = withContext(ioDispatcher) {
        try {
            val uri = sourceUri.toUri()
            val bitmap = decodeDownsized(uri) ?: return@withContext null
            val upright = rotateUpright(bitmap, readOrientation(uri))
            val target = File(imagesDir, "${UUID.randomUUID()}.jpg")
            target.outputStream().use { upright.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
            Uri.fromFile(target).toString()
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    override fun deleteIfOwned(imageUri: String?) {
        val path = imageUri?.toUri()?.takeIf { it.scheme == "file" }?.path ?: return
        val file = File(path)
        if (file.parentFile?.canonicalPath == imagesDir.canonicalPath) file.delete()
    }

    override fun createCameraTarget(): String {
        val dir = File(context.cacheDir, CAMERA_DIR).apply { mkdirs() }
        // A single reused file: the photo is copied into the app storage right after the capture.
        val file = File(dir, "capture.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file).toString()
    }

    private fun decodeDownsized(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // Decoding bounds only always returns null: the size is read from the options.
        val stream = resolver.openInputStream(uri) ?: return null
        stream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= MAX_SIZE) sampleSize *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: return null
        val longest = maxOf(decoded.width, decoded.height)
        if (longest <= MAX_SIZE) return decoded
        val scale = MAX_SIZE.toFloat() / longest
        return decoded.scale((decoded.width * scale).toInt(), (decoded.height * scale).toInt())
    }

    /** Camera photos are often stored sideways with an EXIF rotation that BitmapFactory ignores. */
    private fun readOrientation(uri: Uri): Int = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (_: IOException) {
        // No readable EXIF (e.g. some PNG files): the picture is simply kept as decoded.
        ExifInterface.ORIENTATION_NORMAL
    }

    private fun rotateUpright(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private companion object {
        const val IMAGES_DIR = "recipe_images"
        const val CAMERA_DIR = "camera"
        const val AUTHORITY_SUFFIX = ".fileprovider"
        const val MAX_SIZE = 1600
        const val JPEG_QUALITY = 85
    }
}
