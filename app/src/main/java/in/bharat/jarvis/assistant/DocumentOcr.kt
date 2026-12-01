package com.bharat.jarvis.assistant

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/** Local OCR for user-selected images and PDF pages. No document is uploaded. */
class DocumentOcr(private val context: Context) {
    fun recognize(uri: Uri): String = recognizeImage(InputImage.fromFilePath(context, uri))

    /** Reads up to 25 PDF pages sequentially to keep memory use bounded. */
    fun recognizePdf(uri: Uri, maxPages: Int = 25): String {
        val descriptor: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: error("PDF फ़ाइल खोली नहीं जा सकी।")
        descriptor.use { file ->
            PdfRenderer(file).use { renderer ->
                if (renderer.pageCount == 0) return ""
                val latin = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val devanagari = TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
                try {
                    val pageTexts = mutableListOf<String>()
                    val pagesToRead = minOf(renderer.pageCount, maxPages.coerceIn(1, 25))
                    for (index in 0 until pagesToRead) {
                        renderer.openPage(index).use { page ->
                            val scale = minOf(2.5f, 1800f / maxOf(page.width, page.height).toFloat())
                            val width = (page.width * scale).toInt().coerceAtLeast(1)
                            val height = (page.height * scale).toInt().coerceAtLeast(1)
                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            try {
                                page.render(bitmap, Rect(0, 0, width, height), null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                val image = InputImage.fromBitmap(bitmap, 0)
                                val latinText = Tasks.await(latin.process(image)).text
                                val devanagariText = Tasks.await(devanagari.process(image)).text
                                pageTexts += "पृष्ठ ${index + 1}:\n" + mergeLines(latinText, devanagariText)
                            } finally {
                                bitmap.recycle()
                            }
                        }
                    }
                    if (renderer.pageCount > pagesToRead) {
                        pageTexts += "नोट: PDF में ${renderer.pageCount} पृष्ठ हैं; पहले ${pagesToRead} पृष्ठ ही पढ़े गए।"
                    }
                    return pageTexts.joinToString("\n\n")
                } finally {
                    latin.close()
                    devanagari.close()
                }
            }
        }
    }

    private fun recognizeImage(image: InputImage): String {
        val latin = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val devanagari = TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
        return try {
            mergeLines(Tasks.await(latin.process(image)).text, Tasks.await(devanagari.process(image)).text)
        } finally {
            latin.close()
            devanagari.close()
        }
    }

    private fun mergeLines(latinText: String, devanagariText: String): String {
        val merged = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        (latinText.lines() + devanagariText.lines()).forEach { line ->
            val cleaned = line.trim()
            val key = cleaned.lowercase().replace(Regex("\\s+"), " ")
            if (cleaned.isNotBlank() && seen.add(key)) merged += cleaned
        }
        return merged.joinToString("\n")
    }
}
