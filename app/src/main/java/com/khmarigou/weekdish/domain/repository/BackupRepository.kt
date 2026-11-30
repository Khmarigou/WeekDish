package com.khmarigou.weekdish.domain.repository

/** Raised when a file is not a WeekDish backup or is damaged. Existing data is left untouched. */
class InvalidBackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

interface BackupRepository {
    /** Serializes every recipe, stock, plan and shopping list into a JSON document. */
    suspend fun exportJson(): String

    /** Replaces all data with the content of [json], atomically. */
    @Throws(InvalidBackupException::class)
    suspend fun importJson(json: String)
}
