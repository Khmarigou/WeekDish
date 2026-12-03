package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.domain.print.RecipePrintContent

/** Lays a recipe out on printable pages. */
interface RecipePdfExporter {

    /** Writes [content] into a `<title>.pdf` file; returns a uri other apps and the print service can read. */
    suspend fun createPdf(content: RecipePrintContent): String

    /** Writes [content] as a PDF into [destinationUri], a document the user picked to save it on the device. */
    suspend fun savePdf(content: RecipePrintContent, destinationUri: String)

    /** The file name offered when saving the recipe titled [title]. */
    fun fileNameFor(title: String): String

    companion object {
        const val MIME_TYPE = "application/pdf"
    }
}
