package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.domain.print.RecipePrintContent

/** Lays a recipe out on printable pages. */
interface RecipePdfExporter {

    /** Writes [content] into a `<title>.pdf` file; returns a uri other apps and the print service can read. */
    suspend fun createPdf(content: RecipePrintContent): String

    companion object {
        const val MIME_TYPE = "application/pdf"
    }
}
