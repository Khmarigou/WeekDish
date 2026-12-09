package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.domain.print.RecipePrintContent

/** Lays recipes out on printable pages. */
interface RecipePdfExporter {

    /** Writes [content] into a `<title>.pdf` file; returns a uri other apps and the print service can read. */
    suspend fun createPdf(content: RecipePrintContent): String = createRecipesPdf(listOf(content))

    /** Writes [content] as a PDF into [destinationUri], a document the user picked to save it on the device. */
    suspend fun savePdf(content: RecipePrintContent, destinationUri: String) =
        saveRecipesPdf(listOf(content), destinationUri)

    /** Writes [contents] into one PDF, each recipe starting on a new page; returns a readable uri. */
    suspend fun createRecipesPdf(contents: List<RecipePrintContent>): String

    /** Writes [contents] as one PDF into [destinationUri], each recipe starting on a new page. */
    suspend fun saveRecipesPdf(contents: List<RecipePrintContent>, destinationUri: String)

    /** The file name offered when saving the recipe titled [title]. */
    fun fileNameFor(title: String): String

    /** The file name offered when saving [contents] in one PDF: the title of a lone recipe, else their count. */
    fun fileNameFor(contents: List<RecipePrintContent>): String

    companion object {
        const val MIME_TYPE = "application/pdf"
    }
}
