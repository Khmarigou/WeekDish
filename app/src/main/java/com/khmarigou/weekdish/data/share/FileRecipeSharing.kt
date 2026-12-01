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
 * has a photo taken or picked in the app, `photo.jpg`. Ingredients travel as text lines, re-parsed on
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

    override suspend fun createShareFile(recipe: Recipe): String {
        val file = writeShareFile(recipe)
        return FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file).toString()
    }

    /** Writes the `.weekdish` archive in the cache and returns it. */
    internal suspend fun writeShareFile(recipe: Recipe): File = withContext(ioDispatcher) {
        val photo = imageFiles.ownedFile(recipe.imageUri)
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
            steps = recipe.steps.sortedBy { it.position }.map { it.instruction },
            sourceUrl = recipe.sourceUrl,
            imageUrl = recipe.imageUri?.takeIf { photo == null && it.startsWith("http") },
            photo = photo?.let { PHOTO_ENTRY }
        )
        // Only the last shared file is kept: the receiving app has read it by the next share.
        val dir = File(context.cacheDir, SHARE_DIR).apply {
            deleteRecursively()
            mkdirs()
        }
        val file = File(dir, fileNameFor(recipe.title))
        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry(JSON_ENTRY))
            zip.write(json.encodeToString(SharedRecipeFile.serializer(), content).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            if (photo != null) {
                zip.putNextEntry(ZipEntry(PHOTO_ENTRY))
                photo.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        file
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
            return ImportedRecipeDraft(
                title = shared.title,
                description = shared.description,
                baseServings = shared.baseServings.coerceIn(1, MAX_SERVINGS),
                prepTimeMinutes = shared.prepTimeMinutes.coerceAtLeast(0),
                cookTimeMinutes = shared.cookTimeMinutes.coerceAtLeast(0),
                rawIngredientLines = shared.ingredients,
                steps = shared.steps,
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
        ZipInputStream(input.buffered()).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                sawEntry = true
                when (entry.name) {
                    JSON_ENTRY -> content = zip.readLimited(MAX_JSON_BYTES).toString(Charsets.UTF_8)
                    PHOTO_ENTRY -> File(dir, PHOTO_ENTRY).writeBytes(zip.readLimited(MAX_PHOTO_BYTES))
                }
            }
        }
        if (!sawEntry) throw InvalidSharedRecipeException("Not a zip file")
        return content ?: throw InvalidSharedRecipeException("No $JSON_ENTRY in the file")
    }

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

    private fun fileNameFor(title: String): String {
        val safe = title.replace(UNSAFE_FILE_CHARS, " ").replace(SPACES, " ").trim()
            .take(MAX_NAME_LENGTH).trim().ifBlank { DEFAULT_NAME }
        return "$safe$EXTENSION"
    }

    companion object {
        private const val EXTENSION = ".weekdish"
        private const val SHARE_DIR = "shared"
        private const val RECEIVED_DIR = "received"
        private const val JSON_ENTRY = "recipe.json"
        private const val PHOTO_ENTRY = "photo.jpg"
        private const val AUTHORITY_SUFFIX = ".fileprovider"
        private const val DEFAULT_NAME = "recette"
        private const val MAX_NAME_LENGTH = 60
        private const val MAX_SERVINGS = 50
        private const val MAX_JSON_BYTES = 1_000_000
        private const val MAX_PHOTO_BYTES = 30_000_000
        private const val BUFFER_SIZE = 8_192
        private val UNSAFE_FILE_CHARS = Regex("""[\\/:*?"<>|\p{Cntrl}]+""")
        private val SPACES = Regex("""\s+""")
    }
}
