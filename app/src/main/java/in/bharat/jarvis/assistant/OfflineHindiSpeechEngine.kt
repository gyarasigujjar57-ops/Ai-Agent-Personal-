package com.bharat.jarvis.assistant

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineNemoEncDecCtcModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Offline Hindi speech recognition using sherpa-onnx + IndicConformer.
 * The model is downloaded once; recording and decoding run locally afterwards.
 */
class OfflineHindiSpeechEngine(private val context: Context) {
    private val modelDirectory = File(context.filesDir, "speech/indicconformer-hi")
    private val modelFile = File(modelDirectory, "model.int8.onnx")
    private val tokensFile = File(modelDirectory, "tokens.txt")

    fun isModelReady(): Boolean = modelFile.exists() && modelFile.length() > 1_000_000 && tokensFile.exists() && tokensFile.length() > 1000

    fun downloadModel(onProgress: (String) -> Unit = {}) {
        modelDirectory.mkdirs()
        download(
            "https://huggingface.co/parismitaglobalsolutions/indicconformer-sherpa-onnx/resolve/main/tokens.txt",
            tokensFile,
            onProgress
        )
        download(
            "https://huggingface.co/parismitaglobalsolutions/indicconformer-sherpa-onnx/resolve/main/hi/model.int8.onnx",
            modelFile,
            onProgress
        )
        check(isModelReady()) { "Hindi speech model डाउनलोड पूरा नहीं हुआ।" }
    }

    private fun download(url: String, destination: File, onProgress: (String) -> Unit) {
        if (destination.exists() && destination.length() > 1000) return
        val temporary = File(destination.parentFile, destination.name + ".download")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 60000
            instanceFollowRedirects = true
            requestMethod = "GET"
        }
        try {
            connection.connect()
            check(connection.responseCode in 200..299) { "Model server ने HTTP ${connection.responseCode} लौटाया।" }
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                temporary.outputStream().buffered().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var copied = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        copied += count
                        if (total > 0) onProgress("${destination.name}: ${(copied * 100 / total).toInt()}%")
                    }
                }
            }
            check(temporary.length() > 1000) { "डाउनलोड की गई फ़ाइल खाली या अधूरी है।" }
            if (destination.exists()) destination.delete()
            check(temporary.renameTo(destination)) { "डाउनलोड फ़ाइल सेव नहीं हो सकी।" }
        } finally {
            connection.disconnect()
            if (temporary.exists()) temporary.delete()
        }
    }

    /**
     * Records until the user pauses, then transcribes locally.
     * Stops after 1.3s of silence, with an 8s wait-for-speech timeout and a 60s safety cap.
     */
    fun recordAndTranscribe(shouldContinue: () -> Boolean = { true }): String {
        check(isModelReady()) { "पहले Hindi offline speech model डाउनलोड करें।" }
        val sampleRate = 16000
        val minimumBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        check(minimumBuffer > 0) { "इस फोन पर microphone audio format उपलब्ध नहीं है।" }
        val audio = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minimumBuffer * 2, sampleRate * 2)
        )
        check(audio.state == AudioRecord.STATE_INITIALIZED) {
            audio.release()
            "Microphone शुरू नहीं हो सका।"
        }

        val maxSamples = sampleRate * 60
        val samples = ShortArray(maxSamples)
        val frame = ShortArray(3200) // 200ms at 16kHz
        var offset = 0
        var speechDetected = false
        var speechSamples = 0
        var lastVoiceAtMs = 0L
        val startedAtMs = System.nanoTime() / 1_000_000L
        try {
            audio.startRecording()
            while (offset < maxSamples && shouldContinue()) {
                val count = audio.read(frame, 0, frame.size)
                if (count < 0) break
                if (count == 0) continue

                var energy = 0.0
                for (i in 0 until count) {
                    val value = frame[i].toDouble() / 32768.0
                    energy += value * value
                }
                val rms = kotlin.math.sqrt(energy / count)
                val nowMs = System.nanoTime() / 1_000_000L
                val voiceFrame = rms >= 0.015

                if (voiceFrame) {
                    speechDetected = true
                    speechSamples += count
                    lastVoiceAtMs = nowMs
                }

                val copyCount = minOf(count, maxSamples - offset)
                frame.copyInto(samples, offset, 0, copyCount)
                offset += copyCount

                if (!speechDetected && nowMs - startedAtMs >= 8_000L) break
                if (speechDetected && speechSamples >= sampleRate / 4 &&
                    nowMs - lastVoiceAtMs >= 1_300L
                ) break
            }
        } finally {
            try { audio.stop() } catch (_: Exception) { }
            audio.release()
        }
        check(shouldContinue()) { "Voice capture रोक दी गई।" }
        check(speechDetected && speechSamples >= sampleRate / 4) {
            "आवाज़ नहीं मिली। “Hey Jarvis” बोलकर आदेश साफ़ बोलें।"
        }

        val floatSamples = FloatArray(offset) { samples[it] / 32768.0f }
        val recognizer = OfflineRecognizer(
            config = OfflineRecognizerConfig(
                modelConfig = OfflineModelConfig(
                    nemo = OfflineNemoEncDecCtcModelConfig(model = modelFile.absolutePath),
                    tokens = tokensFile.absolutePath,
                    numThreads = 2,
                    provider = "cpu"
                )
            )
        )
        val stream = recognizer.createStream()
        return try {
            stream.acceptWaveform(floatSamples, sampleRate)
            recognizer.decode(stream)
            recognizer.getResult(stream).text.trim()
        } finally {
            stream.release()
            recognizer.release()
        }
    }
}
