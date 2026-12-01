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
 * Push-to-talk Hindi ASR using sherpa-onnx + the public IndicConformer Hindi model.
 * The model is downloaded once with internet and runs locally afterwards.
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

    /** Records a user-requested short utterance; no background or wake-word listening. */
    fun recordAndTranscribe(seconds: Int = 8): String {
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

        val samples = ShortArray(sampleRate * seconds.coerceIn(2, 12))
        var offset = 0
        try {
            audio.startRecording()
            while (offset < samples.size) {
                val count = audio.read(samples, offset, samples.size - offset)
                if (count <= 0) break
                offset += count
            }
        } finally {
            try { audio.stop() } catch (_: Exception) { }
            audio.release()
        }
        check(offset > sampleRate / 2) { "आवाज़ रिकॉर्ड नहीं हुई। दोबारा बोलें।" }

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
