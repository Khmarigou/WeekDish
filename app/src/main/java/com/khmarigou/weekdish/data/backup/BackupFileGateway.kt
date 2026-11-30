package com.khmarigou.weekdish.data.backup

import android.content.ContentResolver
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Reads and writes documents picked through the Android file picker (Storage Access Framework). */
class BackupFileGateway(
    private val contentResolver: ContentResolver,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    suspend fun write(uri: String, content: String) = withContext(ioDispatcher) {
        val stream = contentResolver.openOutputStream(uri.toUri(), "wt")
            ?: throw IOException("Cannot open $uri for writing")
        stream.bufferedWriter(Charsets.UTF_8).use { it.write(content) }
    }

    suspend fun read(uri: String): String = withContext(ioDispatcher) {
        val stream = contentResolver.openInputStream(uri.toUri())
            ?: throw IOException("Cannot open $uri for reading")
        stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
}
