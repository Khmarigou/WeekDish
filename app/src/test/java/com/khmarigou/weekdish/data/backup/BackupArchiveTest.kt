package com.khmarigou.weekdish.data.backup

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.data.image.FileRecipeImageStore
import com.khmarigou.weekdish.data.local.WeekDishDatabase
import com.khmarigou.weekdish.data.preferences.DataStoreTagLibrary
import com.khmarigou.weekdish.data.preferences.InMemoryPreferencesDataStore
import com.khmarigou.weekdish.data.repository.RoomRecipeRepository
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeStep
import com.khmarigou.weekdish.domain.repository.InvalidBackupException
import com.khmarigou.weekdish.feature.planner.FakePlannerPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class BackupArchiveTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var database: WeekDishDatabase
    private lateinit var imageFiles: FileRecipeImageStore
    private lateinit var backup: RoomBackupRepository
    private lateinit var recipes: RoomRecipeRepository

    private val photoBytes = byteArrayOf(1, 2, 3, 4, 5)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, WeekDishDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        imageFiles = FileRecipeImageStore(context)
        backup = RoomBackupRepository(
            database = database,
            backupDao = database.backupDao(),
            plannerPreferences = FakePlannerPreferencesRepository(),
            tagLibrary = DataStoreTagLibrary(InMemoryPreferencesDataStore()),
            clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC),
            imageFiles = imageFiles
        )
        recipes = RoomRecipeRepository(database, database.recipeDao(), database.ingredientDao())
    }

    @After
    fun tearDown() {
        database.close()
        File(context.filesDir, "recipe_images").deleteRecursively()
    }

    private fun storePhoto(name: String): String {
        File(context.filesDir, "recipe_images").mkdirs()
        File(context.filesDir, "recipe_images/$name").writeBytes(photoBytes)
        return imageFiles.uriForName(name)
    }

    private suspend fun exportArchive(): ByteArray =
        ByteArrayOutputStream().also { backup.exportArchive(it) }.toByteArray()

    private fun entries(archive: ByteArray): Map<String, ByteArray> {
        val result = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(archive)).use { zip ->
            generateSequence { zip.nextEntry }.forEach { result[it.name] = zip.readBytes() }
        }
        return result
    }

    private fun zipOf(vararg files: Pair<String, ByteArray>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            files.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    @Test
    fun `the archive holds the json and the photos stored by the app`() = runTest {
        recipes.saveRecipe(Recipe(title = "Gratin", imageUri = storePhoto("gratin.jpg")))
        recipes.saveRecipe(Recipe(title = "Tarte", imageUri = "https://example.com/tarte.jpg"))

        val entries = entries(exportArchive())

        assertEquals(setOf("backup.json", "photos/gratin.jpg"), entries.keys)
        assertArrayEquals(photoBytes, entries.getValue("photos/gratin.jpg"))
        val json = entries.getValue("backup.json").toString(Charsets.UTF_8)
        assertTrue(json.contains("\"imageUri\":\"photos/gratin.jpg\""))
        assertTrue(json.contains("\"imageUri\":\"https://example.com/tarte.jpg\""))
    }

    @Test
    fun `restoring an archive brings back the photos and drops the ones of replaced recipes`() = runTest {
        recipes.saveRecipe(Recipe(title = "Gratin", imageUri = storePhoto("gratin.jpg")))
        val archive = exportArchive()

        // Afterwards: the photo is lost and another recipe with its own photo is added.
        File(context.filesDir, "recipe_images/gratin.jpg").delete()
        recipes.saveRecipe(Recipe(title = "Quiche", imageUri = storePhoto("quiche.jpg")))

        backup.importArchive(ByteArrayInputStream(archive))

        val restored = recipes.observeRecipes().first().single()
        assertEquals("Gratin", restored.title)
        val photo = requireNotNull(imageFiles.ownedFile(restored.imageUri))
        assertArrayEquals(photoBytes, photo.readBytes())
        assertFalse(File(context.filesDir, "recipe_images/quiche.jpg").exists())
    }

    @Test
    fun `step photos are saved in the archive and restored with their steps`() = runTest {
        recipes.saveRecipe(
            Recipe(
                title = "Gratin",
                steps = listOf(
                    RecipeStep(position = 1, instruction = "Couper."),
                    RecipeStep(position = 2, instruction = "", imageUri = storePhoto("step.jpg"))
                )
            )
        )
        val archive = exportArchive()
        val entries = entries(archive)
        assertEquals(setOf("backup.json", "photos/step.jpg"), entries.keys)
        assertTrue(entries.getValue("backup.json").toString(Charsets.UTF_8).contains("\"imageUri\":\"photos/step.jpg\""))

        File(context.filesDir, "recipe_images/step.jpg").delete()
        backup.importArchive(ByteArrayInputStream(archive))

        val steps = recipes.observeRecipes().first().single().steps
        assertEquals(listOf("Couper.", ""), steps.map { it.instruction })
        assertNull(steps[0].imageUri)
        assertArrayEquals(photoBytes, requireNotNull(imageFiles.ownedFile(steps[1].imageUri)).readBytes())
    }

    @Test
    fun `plain json backups from older versions can still be restored`() = runTest {
        recipes.saveRecipe(Recipe(title = "Soupe"))
        val legacyJson = backup.exportJson()
        recipes.saveRecipe(Recipe(title = "Gratin"))

        backup.importArchive(ByteArrayInputStream(legacyJson.toByteArray()))

        assertEquals(listOf("Soupe"), recipes.observeRecipes().first().map { it.title })
    }

    @Test
    fun `a photo missing from the archive leaves the recipe without photo`() = runTest {
        recipes.saveRecipe(Recipe(title = "Gratin", imageUri = storePhoto("gratin.jpg")))
        val json = entries(exportArchive()).getValue("backup.json")

        backup.importArchive(ByteArrayInputStream(zipOf("backup.json" to json)))

        assertNull(recipes.observeRecipes().first().single().imageUri)
    }

    @Test
    fun `damaged archives are rejected and keep data and photos`() = runTest {
        val photoUri = storePhoto("gratin.jpg")
        recipes.saveRecipe(Recipe(title = "Gratin", imageUri = photoUri))
        val valid = exportArchive()
        val invalidArchives = listOf(
            zipOf("photos/gratin.jpg" to photoBytes),
            zipOf("backup.json" to "pas du json".toByteArray()),
            valid.copyOf(valid.size / 2)
        )

        for (archive in invalidArchives) {
            try {
                backup.importArchive(ByteArrayInputStream(archive))
                fail("Expected InvalidBackupException")
            } catch (_: InvalidBackupException) {
                // expected
            }
            assertEquals("Gratin", recipes.observeRecipes().first().single().title)
            assertTrue(requireNotNull(imageFiles.ownedFile(photoUri)).exists())
        }
    }

    @Test
    fun `archive entries cannot write outside the photo folder`() = runTest {
        recipes.saveRecipe(Recipe(title = "Gratin"))
        val json = entries(exportArchive()).getValue("backup.json")
        val escaped = File(context.filesDir, "evil.txt")

        backup.importArchive(
            ByteArrayInputStream(zipOf("backup.json" to json, "photos/../../evil.txt" to photoBytes))
        )

        assertFalse(escaped.exists())
        assertEquals("Gratin", recipes.observeRecipes().first().single().title)
    }
}
