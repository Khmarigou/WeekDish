package com.khmarigou.weekdish.data.share

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.khmarigou.weekdish.core.units.IngredientParser
import com.khmarigou.weekdish.data.image.FileRecipeImageStore
import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.repository.InvalidSharedRecipeException
import com.khmarigou.weekdish.domain.repository.RecipeSharing
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * A shared recipe is a zip archive named `<title>.weekdish` holding `recipe.json` and, when the recipe
 * has a photo taken or picked in the app, `photo.jpg`, and `step-<n>.jpg` for the steps that have one. Ingredients travel as text lines, re-parsed on
 * import like a manual entry, so the file does not depend on the database schema.
 */
class FileRecipeSharing(
    private val context: Context,
    private val imageFiles: FileRecipeImageStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : RecipeSharing {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun createShareFile(recipe: Recipe): String = createShareFiles(listOf(recipe)).single()

    override suspend fun createShareFiles(recipes: List<Recipe>): List<String> =
        writeShareFiles(recipes).map { file ->
            FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file).toString()
        }

    /** Writes the `.weekdish` archive in the cache and returns it. */
    internal suspend fun writeShareFile(recipe: Recipe): File = writeShareFiles(listOf(recipe)).single()

    /** Writes one archive per recipe in the cache; two recipes with the same title get `Title (2)`. */
    internal suspend fun writeShareFiles(recipes: List<Recipe>): List<File> = withContext(ioDispatcher) {
        // Only the last shared files are kept: the receiving app has read them by the next share.
        val dir = File(context.cacheDir, SHARE_DIR).apply {
            deleteRecursively()
            mkdirs()
        }
        val usedNames = HashSet<String>()
        recipes.map { recipe ->
            val baseName = safeFileName(recipe.title, extension = "")
            val name = generateSequence(1) { it + 1 }
                .map { index -> if (index == 1) "$baseName$EXTENSION" else "$baseName ($index)$EXTENSION" }
                .first { usedNames.add(it.lowercase()) }
            File(dir, name).also { writeArchive(recipe, it) }
        }
    }

    private fun writeArchive(recipe: Recipe, file: File) {
        val photo = imageFiles.ownedFile(recipe.imageUri)
        val steps = recipe.steps.sortedBy { it.position }
        val stepPhotos = steps.withIndex().mapNotNull { (index, step) ->
            imageFiles.ownedFile(step.imageUri)?.let { index to it }
        }.toMap()
        val content = SharedRecipeFile(
            title = recipe.title,
            description = recipe.description,
            baseServings = recipe.baseServings,
            prepTimeMinutes = recipe.prepTimeMinutes,
            cookTimeMinutes = recipe.cookTimeMinutes,
            tags = recipe.tags,
            ingredients = recipe.ingredients.map { item ->
                IngredientParser.formatLine(
                    quantity = item.quantity,
                    unit = item.unit,
                    name = item.ingredient.name,
                    note = item.note
                )
            },
            steps = steps.map { it.instruction },
            sourceUrl = recipe.sourceUrl,
            imageUrl = recipe.imageUri?.takeIf { photo == null && it.startsWith("http") },
            photo = photo?.let { PHOTO_ENTRY },
            stepPhotos = stepPhotos.mapValues { (index, _) -> stepPhotoEntry(index) }
        )
        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry(JSON_ENTRY))
            zip.write(json.encodeToString(SharedRecipeFile.serializer(), content).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            if (photo != null) {
                zip.putNextEntry(ZipEntry(PHOTO_ENTRY))
                photo.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
            stepPhotos.forEach { (index, file) ->
                zip.putNextEntry(ZipEntry(stepPhotoEntry(index)))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    override suspend fun readShareFile(uri: String): ImportedRecipeDraft {
        val received = File(context.cacheDir, RECEIVED_DIR).apply {
            deleteRecursively()
            mkdirs()
        }
        try {
            val content = withContext(ioDispatcher) {
                val input = context.contentResolver.openInputStream(uri.toUri())
                    ?: throw InvalidSharedRecipeException("Cannot open $uri")
                input.use { unzip(it, received) }
            }
            val shared = decode(content)
            val receivedPhoto = File(received, PHOTO_ENTRY)
            // The photo is re-encoded like a gallery pick: the bytes of a received file are never kept as is.
            val storedPhoto = if (shared.photo != null && receivedPhoto.isFile) {
                imageFiles.importImage(Uri.fromFile(receivedPhoto).toString())
            } else {
                null
            }
            val storedStepPhotos = shared.stepPhotos
                .filterKeys { it in shared.steps.indices }
                .mapNotNull { (index, entry) ->
                    val file = File(received, entry).takeIf { entry == stepPhotoEntry(index) && it.isFile }
                    file?.let { imageFiles.importImage(Uri.fromFile(it).toString()) }?.let { index to it }
                }
                .toMap()
            return ImportedRecipeDraft(
                title = shared.title,
                description = shared.description,
                baseServings = shared.baseServings.coerceIn(1, MAX_SERVINGS),
                prepTimeMinutes = shared.prepTimeMinutes.coerceAtLeast(0),
                cookTimeMinutes = shared.cookTimeMinutes.coerceAtLeast(0),
                rawIngredientLines = shared.ingredients,
                steps = shared.steps,
                stepImageUris = storedStepPhotos,
                imageUri = storedPhoto ?: shared.imageUrl?.takeIf { it.startsWith("http") },
                sourceUrl = shared.sourceUrl,
                tags = shared.tags
            )
        } catch (e: ZipException) {
            throw InvalidSharedRecipeException("Damaged file", e)
        } catch (e: EOFException) {
            throw InvalidSharedRecipeException("Truncated file", e)
        } catch (e: IOException) {
            throw InvalidSharedRecipeException("Unreadable file", e)
        } catch (e: SecurityException) {
            throw InvalidSharedRecipeException("File not accessible", e)
        } finally {
            received.deleteRecursively()
        }
    }

    /** Extracts the photo into [dir] and returns the JSON content. */
    private fun unzip(input: InputStream, dir: File): String {
        var content: String? = null
        var sawEntry = false
        var stepPhotoCount = 0
        ZipInputStream(input.buffered()).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                sawEntry = true
                when (entry.name) {
                    JSON_ENTRY -> content = zip.readLimited(MAX_JSON_BYTES).toString(Charsets.UTF_8)
                    PHOTO_ENTRY -> File(dir, PHOTO_ENTRY).writeBytes(zip.readLimited(MAX_PHOTO_BYTES))
                    else -> if (STEP_PHOTO_ENTRY.matches(entry.name) && stepPhotoCount < MAX_STEP_PHOTOS) {
                        stepPhotoCount++
                        File(dir, entry.name).writeBytes(zip.readLimited(MAX_PHOTO_BYTES))
                    }
                }
            }
        }
        if (!sawEntry) throw InvalidSharedRecipeException("Not a zip file")
        return content ?: throw InvalidSharedRecipeException("No $JSON_ENTRY in the file")
    }

    private fun stepPhotoEntry(index: Int) = "step-${index + 1}.jpg"

    /** Reads the current entry, refusing oversized ones: a tiny file can unpack into gigabytes. */
    private fun ZipInputStream.readLimited(maxBytes: Int): ByteArray {
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(BUFFER_SIZE)
        while (true) {
            val read = read(chunk)
            if (read < 0) break
            buffer.write(chunk, 0, read)
            if (buffer.size() > maxBytes) throw InvalidSharedRecipeException("Entry too large")
        }
        return buffer.toByteArray()
    }

    private fun decode(content: String): SharedRecipeFile {
        val shared = try {
            json.decodeFromString(SharedRecipeFile.serializer(), content)
        } catch (e: SerializationException) {
            throw InvalidSharedRecipeException("Not a readable WeekDish recipe", e)
        } catch (e: IllegalArgumentException) {
            throw InvalidSharedRecipeException("Not a readable WeekDish recipe", e)
        }
        if (shared.format != SharedRecipeFile.FORMAT) {
            throw InvalidSharedRecipeException("Unknown file format: ${shared.format}")
        }
        if (shared.version > SharedRecipeFile.CURRENT_VERSION) {
            throw InvalidSharedRecipeException("Recipe made by a newer version (${shared.version})")
        }
        if (shared.title.isBlank()) throw InvalidSharedRecipeException("Recipe without title")
        return shared
    }

    companion object {
        private const val EXTENSION = ".weekdish"
        private const val SHARE_DIR = "shared"
        private const val RECEIVED_DIR = "received"
        private const val JSON_ENTRY = "recipe.json"
        private const val PHOTO_ENTRY = "photo.jpg"
        private val STEP_PHOTO_ENTRY = Regex("step-[0-9]{1,3}\\.jpg")
        private const val MAX_STEP_PHOTOS = 60
        private const val AUTHORITY_SUFFIX = ".fileprovider"
        private const val MAX_SERVINGS = 50
        private const val MAX_JSON_BYTES = 1_000_000
        private const val MAX_PHOTO_BYTES = 30_000_000
        private const val BUFFER_SIZE = 8_192
    }
}
