package com.khmarigou.weekdish.data.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FileRecipeImageStoreTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun pictureFile(width: Int, height: Int): File {
        val file = File(context.cacheDir, "source-$width.png")
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }

    @Test
    fun `a large picture is copied downsized into the app storage then deleted`() = runTest {
        val store = FileRecipeImageStore(context, StandardTestDispatcher(testScheduler))
        val source = pictureFile(width = 4000, height = 3000)

        val stored = store.importImage(Uri.fromFile(source).toString())

        val storedFile = File(requireNotNull(Uri.parse(stored).path))
        assertTrue(storedFile.exists())
        assertEquals("recipe_images", storedFile.parentFile?.name)
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(storedFile.path, size)
        assertEquals(1600, size.outWidth)
        assertEquals(1200, size.outHeight)

        store.deleteIfOwned(stored)
        assertFalse(storedFile.exists())
    }

    @Test
    fun `pictures that do not belong to the app are never deleted`() {
        val store = FileRecipeImageStore(context)
        val source = pictureFile(width = 10, height = 10)

        store.deleteIfOwned(Uri.fromFile(source).toString())
        store.deleteIfOwned("https://example.com/photo.jpg")

        assertTrue(source.exists())
    }

    @Test
    fun `an unreadable picture is rejected`() = runTest {
        val store = FileRecipeImageStore(context, StandardTestDispatcher(testScheduler))
        val notAPicture = File(context.cacheDir, "notes.txt").apply { writeText("pas une image") }

        assertNull(store.importImage(Uri.fromFile(notAPicture).toString()))
        assertNull(store.importImage(Uri.fromFile(File(context.cacheDir, "missing.jpg")).toString()))
    }
}
