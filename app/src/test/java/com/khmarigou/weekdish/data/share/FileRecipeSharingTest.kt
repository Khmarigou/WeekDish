package com.khmarigou.weekdish.data.share

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.data.image.FileRecipeImageStore
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeIngredient
import com.khmarigou.weekdish.domain.model.RecipeStep
import com.khmarigou.weekdish.domain.repository.InvalidSharedRecipeException
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FileRecipeSharingTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val imageFiles = FileRecipeImageStore(context)
    private val sharing = FileRecipeSharing(context, imageFiles)

    @After
    fun tearDown() {
        File(context.filesDir, "recipe_images").deleteRecursively()
    }

    private suspend fun storedPhoto(): String {
        val source = File(context.cacheDir, "source.png")
        val bitmap = Bitmap.createBitmap(40, 30, Bitmap.Config.ARGB_8888)
        source.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return requireNotNull(imageFiles.importImage(Uri.fromFile(source).toString()))
    }

    private fun sharedFile(): File = requireNotNull(File(context.cacheDir, "shared").listFiles()).single()

    private fun fileOf(vararg entries: Pair<String, String>): String {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
        }
        val file = File(context.cacheDir, "incoming.weekdish").apply { writeBytes(output.toByteArray()) }
        return Uri.fromFile(file).toString()
    }

    @Test
    fun `a shared recipe comes back with its tags, lines and a copy of its photo`() = runTest {
        val photo = storedPhoto()
        val recipe = Recipe(
            title = "Tarte / pommes?",
            description = "La tarte de mamie",
            baseServings = 6,
            prepTimeMinutes = 20,
            cookTimeMinutes = 35,
            tags = listOf("Dessert", "Fête"),
            ingredients = listOf(
                RecipeIngredient(ingredient = Ingredient(name = "farine"), quantity = 200.0, unit = MeasurementUnit.GRAM),
                RecipeIngredient(ingredient = Ingredient(name = "pommes"), quantity = 4.0, unit = MeasurementUnit.PIECE)
            ),
            steps = listOf(RecipeStep(position = 2, instruction = "Cuire."), RecipeStep(position = 1, instruction = "Éplucher.")),
            imageUri = photo,
            sourceUrl = "https://example.com/tarte"
        )

        val file = sharing.writeShareFile(recipe)
        assertEquals(file, sharedFile())
        assertEquals("Tarte pommes.weekdish", file.name)

        val draft = sharing.readShareFile(Uri.fromFile(file).toString())

        assertEquals("Tarte / pommes?", draft.title)
        assertEquals("La tarte de mamie", draft.description)
        assertEquals(6, draft.baseServings)
        assertEquals(20, draft.prepTimeMinutes)
        assertEquals(35, draft.cookTimeMinutes)
        assertEquals(listOf("Dessert", "Fête"), draft.tags)
        assertEquals(listOf("200 g farine", "4 pommes"), draft.rawIngredientLines)
        assertEquals(listOf("Éplucher.", "Cuire."), draft.steps)
        assertEquals("https://example.com/tarte", draft.sourceUrl)
        val copy = requireNotNull(imageFiles.ownedFile(draft.imageUri))
        assertNotEquals(imageFiles.ownedFile(photo), copy)
        assertTrue(copy.exists())
    }

    @Test
    fun `step photos travel with the recipe and come back as copies on their steps`() = runTest {
        val photo = storedPhoto()
        val recipe = Recipe(
            title = "Gratin",
            steps = listOf(
                RecipeStep(position = 1, instruction = "Couper."),
                RecipeStep(position = 2, instruction = "Cuire.", imageUri = photo),
                RecipeStep(position = 3, instruction = "", imageUri = "https://example.com/web.jpg")
            )
        )

        val file = sharing.writeShareFile(recipe)
        val draft = sharing.readShareFile(Uri.fromFile(file).toString())

        assertEquals(listOf("Couper.", "Cuire.", ""), draft.steps)
        assertEquals(setOf(1), draft.stepImageUris.keys)
        val copy = requireNotNull(imageFiles.ownedFile(draft.stepImageUris.getValue(1)))
        assertNotEquals(imageFiles.ownedFile(photo), copy)
    }

    @Test
    fun `several recipes get one readable file each, with distinct names`() = runTest {
        val files = sharing.writeShareFiles(
            listOf(Recipe(title = "Crêpes"), Recipe(title = "Gratin"), Recipe(title = "crêpes", tags = listOf("Brunch")))
        )

        assertEquals(listOf("Crêpes.weekdish", "Gratin.weekdish", "crêpes (2).weekdish"), files.map { it.name })
        assertEquals(3, requireNotNull(File(context.cacheDir, "shared").listFiles()).size)
        val drafts = files.map { sharing.readShareFile(Uri.fromFile(it).toString()) }
        assertEquals(listOf("Crêpes", "Gratin", "crêpes"), drafts.map { it.title })
        assertEquals(listOf("Brunch"), drafts[2].tags)
    }

    @Test
    fun `a web image travels as a link`() = runTest {
        sharing.writeShareFile(Recipe(title = "Gratin", imageUri = "https://example.com/gratin.jpg"))

        val draft = sharing.readShareFile(Uri.fromFile(sharedFile()).toString())

        assertEquals("https://example.com/gratin.jpg", draft.imageUri)
        assertTrue(draft.tags.isEmpty())
    }

    @Test
    fun `files that are not WeekDish recipes are rejected`() = runTest {
        val notZip = File(context.cacheDir, "notes.txt").apply { writeText("pas une recette") }
        val invalidFiles = listOf(
            Uri.fromFile(notZip).toString(),
            fileOf("photo.jpg" to "x"),
            fileOf("recipe.json" to "pas du json"),
            fileOf("recipe.json" to """{"format":"other-app","version":1,"title":"Tarte"}"""),
            fileOf("recipe.json" to """{"format":"weekdish-recipe","version":99,"title":"Tarte"}"""),
            fileOf("recipe.json" to """{"format":"weekdish-recipe","version":1,"title":"  "}"""),
            Uri.fromFile(File(context.cacheDir, "missing.weekdish")).toString()
        )

        for (uri in invalidFiles) {
            try {
                sharing.readShareFile(uri)
                fail("Expected InvalidSharedRecipeException for $uri")
            } catch (_: InvalidSharedRecipeException) {
                // expected
            }
        }
        assertFalse(File(context.cacheDir, "received").exists())
    }

    @Test
    fun `out of range values from a received file are clamped`() = runTest {
        val uri = fileOf(
            "recipe.json" to """{"format":"weekdish-recipe","version":1,"title":"Soupe","baseServings":0,"prepTimeMinutes":-5}"""
        )

        val draft = sharing.readShareFile(uri)

        assertEquals(1, draft.baseServings)
        assertEquals(0, draft.prepTimeMinutes)
    }
}
