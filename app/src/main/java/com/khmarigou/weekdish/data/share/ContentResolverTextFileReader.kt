package com.khmarigou.weekdish.data.share

import android.content.Context
import androidx.core.net.toUri
import com.khmarigou.weekdish.core.recipetext.TextFileDecoder
import com.khmarigou.weekdish.domain.repository.TextFileReader
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

class ContentResolverTextFileReader(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : TextFileReader {

    override suspend fun readText(uri: String): String? = withContext(ioDispatcher) {
        try {
            context.contentResolver.openInputStream(uri.toUri())?.use { input ->
                // One byte more than allowed tells a file that is too large from one that fits exactly.
                val bytes = input.readNBytesCompat(TextFileDecoder.MAX_BYTES + 1)
                TextFileDecoder.decode(bytes)
            }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    private fun InputStream.readNBytesCompat(limit: Int): ByteArray {
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(DEFAULT_BUFFER_SIZE)
        while (buffer.size() < limit) {
            val read = read(chunk, 0, minOf(chunk.size, limit - buffer.size()))
            if (read < 0) break
            buffer.write(chunk, 0, read)
        }
        return buffer.toByteArray()
    }
}
