package com.khmarigou.weekdish.data.backup

import androidx.room.withTransaction
import com.khmarigou.weekdish.core.units.CommercialUnitConverter
import com.khmarigou.weekdish.data.image.FileRecipeImageStore
import com.khmarigou.weekdish.data.local.WeekDishDatabase
import com.khmarigou.weekdish.data.local.dao.BackupDao
import com.khmarigou.weekdish.data.preferences.DataStoreTagLibrary
import com.khmarigou.weekdish.domain.repository.BackupRepository
import com.khmarigou.weekdish.domain.repository.InvalidBackupException
import com.khmarigou.weekdish.domain.repository.PlannerPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.EOFException
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.Clock
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Backups are zip archives holding `backup.json` and the recipe and step photos under `photos/`. In the archive's
 * JSON, a photo stored by the app is referenced as `photos/<file name>`; web images keep their url.
 * Plain JSON backups from older versions of the app can still be restored.
 */
class RoomBackupRepository(
    private val database: WeekDishDatabase,
    private val backupDao: BackupDao,
    private val plannerPreferences: PlannerPreferencesRepository,
    private val tagLibrary: DataStoreTagLibrary,
    private val clock: Clock,
    private val imageFiles: FileRecipeImageStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : BackupRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun exportJson(): String = json.encodeToString(BackupFile.serializer(), snapshot())

    override suspend fun importJson(json: String) {
        restore(decode(json), stagingDir = null)
    }

    override suspend fun exportArchive(output: OutputStream) {
        val backup = snapshot()
        val photos = mutableMapOf<String, File>()
        val recipes = backup.recipes.map { recipe ->
            val file = imageFiles.ownedFile(recipe.imageUri) ?: return@map recipe
            photos[file.name] = file
            recipe.copy(imageUri = PHOTOS_PREFIX + file.name)
        }
        val steps = backup.recipeSteps.map { step ->
            val file = imageFiles.ownedFile(step.imageUri) ?: return@map step
            photos[file.name] = file
            step.copy(imageUri = PHOTOS_PREFIX + file.name)
        }
        val content = json.encodeToString(BackupFile.serializer(), backup.copy(recipes = recipes, recipeSteps = steps))
        withContext(ioDispatcher) {
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry(JSON_ENTRY))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                photos.forEach { (name, file) ->
                    zip.putNextEntry(ZipEntry(PHOTOS_PREFIX + name))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
    }

    override suspend fun importArchive(input: InputStream) {
        val buffered = BufferedInputStream(input)
        if (!startsWithZipSignature(buffered)) {
            // Backup made before photos were saved: a plain JSON document.
            val text = withContext(ioDispatcher) { buffered.bufferedReader(Charsets.UTF_8).readText() }
            importJson(text)
            return
        }
        val stagingDir = imageFiles.newStagingDir()
        try {
            val content = withContext(ioDispatcher) { unzip(buffered, stagingDir) }
                ?: throw InvalidBackupException("No $JSON_ENTRY in the archive")
            restore(decode(content), stagingDir)
        } catch (e: ZipException) {
            throw InvalidBackupException("Damaged archive", e)
        } catch (e: EOFException) {
            throw InvalidBackupException("Truncated archive", e)
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    private suspend fun snapshot(): BackupFile {
        val excludedTags = plannerPreferences.observeExcludedTags().first().sorted()
        val keptTags = tagLibrary.observe().first()
        return database.withTransaction {
            BackupFile(
                exportedAt = Instant.now(clock).toString(),
                ingredients = backupDao.ingredients().map { it.toDto() },
                recipes = backupDao.recipes().map { it.toDto() },
                recipeIngredients = backupDao.recipeIngredients().map { it.toDto() },
                recipeSteps = backupDao.recipeSteps().map { it.toDto() },
                recipeTags = backupDao.recipeTags().map { it.toDto() },
                pantryItems = backupDao.pantryItems().map { it.toDto() },
                mealPlanWeeks = backupDao.mealPlanWeeks().map { it.toDto() },
                plannedMeals = backupDao.plannedMeals().map { it.toDto() },
                shoppingChecks = backupDao.shoppingChecks().map { it.toDto() },
                shoppingManualItems = backupDao.shoppingManualItems().map { it.toDto() },
                shoppingRemoved = backupDao.shoppingRemoved().map { it.toDto() },
                excludedTags = excludedTags,
                tagLibrary = keptTags
            )
        }
    }

    private fun decode(content: String): BackupFile {
        val backup = try {
            json.decodeFromString(BackupFile.serializer(), content)
        } catch (e: SerializationException) {
            throw InvalidBackupException("Not a readable WeekDish backup", e)
        } catch (e: IllegalArgumentException) {
            throw InvalidBackupException("Not a readable WeekDish backup", e)
        }
        if (backup.format != BackupFile.FORMAT) {
            throw InvalidBackupException("Unknown file format: ${backup.format}")
        }
        if (backup.version > BackupFile.CURRENT_VERSION) {
            throw InvalidBackupException("Backup made by a newer version (${backup.version})")
        }
        return backup
    }

    /** Unpacks the photos into [stagingDir] and returns the JSON content, or null if it is missing. */
    private fun unzip(input: InputStream, stagingDir: File): String? {
        var content: String? = null
        ZipInputStream(input).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                val name = entry.name
                when {
                    name == JSON_ENTRY -> content = zip.readBytes().toString(Charsets.UTF_8)
                    name.startsWith(PHOTOS_PREFIX) -> {
                        val fileName = name.removePrefix(PHOTOS_PREFIX)
                        // Only plain file names: an entry like "photos/../x" must not escape the folder.
                        if (SAFE_FILE_NAME.matches(fileName)) {
                            File(stagingDir, fileName).outputStream().use { zip.copyTo(it) }
                        }
                    }
                }
            }
        }
        return content
    }

    private suspend fun restore(backup: BackupFile, stagingDir: File?) {
        val stagedNames = stagingDir?.list()?.toSet().orEmpty()
        fun restoredUri(uri: String?): String? {
            if (uri == null || !uri.startsWith(PHOTOS_PREFIX)) return uri
            val name = uri.removePrefix(PHOTOS_PREFIX)
            return if (name in stagedNames) imageFiles.uriForName(name) else null
        }
        val restored = backup.copy(
            recipes = backup.recipes.map { it.copy(imageUri = restoredUri(it.imageUri)) },
            recipeSteps = backup.recipeSteps.map { it.copy(imageUri = restoredUri(it.imageUri)) }
        )

        try {
            database.withTransaction { replaceAll(restored) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Broken references or duplicate ids: the transaction is rolled back, current data stays.
            throw InvalidBackupException("Inconsistent backup content", e)
        }
        plannerPreferences.setExcludedTags(restored.excludedTags.toSet())
        tagLibrary.set(restored.tagLibrary)

        // Photos are only replaced once the data is in: a failed restore keeps the current ones.
        val keepNames = (restored.recipes.map { it.imageUri } + restored.recipeSteps.map { it.imageUri })
            .mapNotNullTo(mutableSetOf()) { imageFiles.ownedName(it) }
        withContext(ioDispatcher) { imageFiles.commitStaged(stagingDir, keepNames) }
    }

    private suspend fun replaceAll(backup: BackupFile) {
        // Children before parents, then parents before children, to satisfy foreign keys.
        backupDao.clearShoppingRemoved()
        backupDao.clearShoppingManualItems()
        backupDao.clearShoppingChecks()
        backupDao.clearPlannedMeals()
        backupDao.clearMealPlanWeeks()
        backupDao.clearPantryItems()
        backupDao.clearRecipeTags()
        backupDao.clearRecipeSteps()
        backupDao.clearRecipeIngredients()
        backupDao.clearRecipes()
        backupDao.clearIngredients()

        backupDao.insertIngredients(backup.ingredients.map { it.toEntity() })
        backupDao.insertRecipes(backup.recipes.map { it.toEntity() })
        backupDao.insertRecipeIngredients(backup.recipeIngredients.map { it.toEntity() })
        backupDao.insertRecipeSteps(backup.recipeSteps.map { it.toEntity() })
        backupDao.insertRecipeTags(backup.recipeTags.map { it.toEntity() })
        // Older backups may hold spoons or cups, which the pantry no longer stores.
        val ingredientNames = backup.ingredients.associate { it.id to it.name }
        backupDao.insertPantryItems(
            backup.pantryItems.map { dto ->
                val entity = dto.toEntity()
                val bought = CommercialUnitConverter.toCommercialRounded(
                    ingredientNames[entity.ingredientId].orEmpty(), entity.quantity, entity.unit
                )
                entity.copy(quantity = bought.quantity, unit = bought.unit)
            }
        )
        backupDao.insertMealPlanWeeks(backup.mealPlanWeeks.map { it.toEntity() })
        backupDao.insertPlannedMeals(backup.plannedMeals.map { it.toEntity() })
        backupDao.insertShoppingChecks(backup.shoppingChecks.map { it.toEntity() })
        backupDao.insertShoppingManualItems(
            backup.shoppingManualItems.map { dto ->
                val entity = dto.toEntity()
                val bought = CommercialUnitConverter.toCommercialRounded(entity.name, entity.quantity, entity.unit)
                entity.copy(quantity = bought.quantity, unit = bought.unit)
            }
        )
        backupDao.insertShoppingRemoved(backup.shoppingRemoved.map { it.toEntity() })
    }

    private fun startsWithZipSignature(input: BufferedInputStream): Boolean {
        input.mark(ZIP_SIGNATURE.size)
        val head = ByteArray(ZIP_SIGNATURE.size)
        val read = try {
            input.read(head)
        } finally {
            input.reset()
        }
        return read == ZIP_SIGNATURE.size && head.contentEquals(ZIP_SIGNATURE)
    }

    private companion object {
        const val JSON_ENTRY = "backup.json"
        const val PHOTOS_PREFIX = "photos/"
        val SAFE_FILE_NAME = Regex("[A-Za-z0-9._-]+")
        val ZIP_SIGNATURE = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
    }
}
