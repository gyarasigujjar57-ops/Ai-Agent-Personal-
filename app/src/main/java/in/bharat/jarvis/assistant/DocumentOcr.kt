package com.bharat.jarvis.assistant

import android.content.Context
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/** Runs bundled Latin and Devanagari OCR locally on one user-selected image. */
class DocumentOcr(private val context: Context) {
    fun recognize(uri: Uri): String {
        val image = InputImage.fromFilePath(context, uri)
        val latin = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val devanagari = TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
        return try {
            val latinText = Tasks.await(latin.process(image)).text
            val devanagariText = Tasks.await(devanagari.process(image)).text
            val merged = mutableListOf<String>()
            val seen = mutableSetOf<String>()
            (latinText.lines() + devanagariText.lines()).forEach { line ->
                val cleaned = line.trim()
                val key = cleaned.lowercase().replace(Regex("\\\\s+"), " ")
                if (cleaned.isNotBlank() && seen.add(key)) merged += cleaned
            }
            merged.joinToString("\\n")
        } finally {
            latin.close()
            devanagari.close()
        }
    }
}
