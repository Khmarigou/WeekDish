package com.khmarigou.weekdish.data.share

private const val DEFAULT_NAME = "recette"
private const val MAX_NAME_LENGTH = 60
private val UNSAFE_FILE_CHARS = Regex("""[\\/:*?"<>|\p{Cntrl}]+""")
private val SPACES = Regex("""\s+""")

/** A file name built from a recipe title that receiving apps and file systems accept. */
internal fun safeFileName(title: String, extension: String): String {
    val safe = title.replace(UNSAFE_FILE_CHARS, " ").replace(SPACES, " ").trim()
        .take(MAX_NAME_LENGTH).trim().ifBlank { DEFAULT_NAME }
    return "$safe$extension"
}
