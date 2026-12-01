package com.khmarigou.weekdish.data.backup

import android.content.ContentResolver
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Opens documents picked through the Android file picker (Storage Access Framework). */
class BackupFileGateway(
    private val contentResolver: ContentResolver,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    suspend fun write(uri: String, writer: suspend (OutputStream) -> Unit) = withContext(ioDispatcher) {
        contentResolver.openOutputStream(uri.toUri(), "wt")?.use { writer(it) }
            ?: throw IOException("Cannot open $uri for writing")
    }

    suspend fun read(uri: String, reader: suspend (InputStream) -> Unit) = withContext(ioDispatcher) {
        contentResolver.openInputStream(uri.toUri())?.use { reader(it) }
            ?: throw IOException("Cannot open $uri for reading")
    }
}
