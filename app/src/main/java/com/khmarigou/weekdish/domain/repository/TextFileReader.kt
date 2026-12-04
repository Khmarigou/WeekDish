package com.khmarigou.weekdish.domain.repository

/** Reads a file chosen by the user or received from another app as plain text. */
interface TextFileReader {

    /** The text of the file, or null when it cannot be read or is not a text file. */
    suspend fun readText(uri: String): String?
}
