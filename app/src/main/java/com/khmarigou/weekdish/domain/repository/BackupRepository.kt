package com.khmarigou.weekdish.domain.repository

import java.io.InputStream
import java.io.OutputStream

/** Raised when a file is not a WeekDish backup or is damaged. Existing data is left untouched. */
class InvalidBackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

interface BackupRepository {
    /** Serializes every recipe, stock, plan and shopping list into a JSON document (without photos). */
    suspend fun exportJson(): String

    /** Replaces all data with the content of [json], atomically. */
    @Throws(InvalidBackupException::class)
    suspend fun importJson(json: String)

    /** Writes the full backup, recipe photos included, as a zip archive. */
    suspend fun exportArchive(output: OutputStream)

    /** Replaces all data and photos with a zip archive, or with a plain JSON backup from older versions. */
    @Throws(InvalidBackupException::class)
    suspend fun importArchive(input: InputStream)
}
