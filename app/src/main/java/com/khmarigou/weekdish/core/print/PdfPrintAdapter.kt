package com.khmarigou.weekdish.core.print

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.net.toUri
import java.io.FileOutputStream
import java.io.IOException

/** Hands a ready PDF to the system print screen, which also offers "Save as PDF". */
class PdfPrintAdapter(
    private val context: Context,
    private val pdfUri: String,
    private val documentName: String
) : PrintDocumentAdapter() {

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder(documentName)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
            .build()
        // The PDF is already laid out on A4: a new paper size only changes how the print service scales it.
        callback.onLayoutFinished(info, oldAttributes == null)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        try {
            val input = context.contentResolver.openInputStream(pdfUri.toUri())
                ?: throw IOException("Cannot open $pdfUri")
            input.use { source ->
                FileOutputStream(destination.fileDescriptor).use { source.copyTo(it) }
            }
            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
            } else {
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            }
        } catch (e: IOException) {
            callback.onWriteFailed(e.message)
        } catch (e: SecurityException) {
            callback.onWriteFailed(e.message)
        }
    }

    companion object {
        /** Opens the print screen for the PDF at [pdfUri]; [jobName] shows in the print queue. */
        fun print(context: Context, pdfUri: String, jobName: String) {
            val printManager = context.getSystemService(PrintManager::class.java) ?: return
            val documentName = pdfUri.toUri().lastPathSegment ?: jobName
            printManager.print(jobName, PdfPrintAdapter(context, pdfUri, documentName), null)
        }
    }
}
