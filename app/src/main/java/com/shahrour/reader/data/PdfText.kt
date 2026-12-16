package com.shahrour.reader.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File

/** Minimal helpers over Android's built-in PdfRenderer. */
object PdfText {

    private fun open(f: File): Pair<ParcelFileDescriptor, PdfRenderer>? = try {
        val pfd = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
        pfd to PdfRenderer(pfd)
    } catch (t: Throwable) {
        null
    }

    fun pageCount(f: File): Int {
        val (pfd, r) = open(f) ?: return 0
        return try {
            r.pageCount
        } finally {
            r.close(); pfd.close()
        }
    }

    fun renderPage(f: File, index: Int, widthPx: Int): Bitmap? {
        val (pfd, r) = open(f) ?: return null
        return try {
            if (index !in 0 until r.pageCount) null
            else r.openPage(index).use { page ->
                val w = widthPx.coerceAtLeast(320)
                val h = (page.height * (w.toFloat() / page.width)).toInt().coerceAtLeast(1)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            }
        } finally {
            r.close(); pfd.close()
        }
    }

    /**
     * PDF text is not extractable without a full parser; return empty so the reader
     * falls back to rendering pages as images.
     */
    fun extractPages(f: File): List<String> = emptyList()
}
