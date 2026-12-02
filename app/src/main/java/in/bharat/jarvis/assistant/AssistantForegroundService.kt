package com.bharat.jarvis.assistant

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.os.Process
import androidx.core.app.NotificationCompat
import com.bharat.jarvis.MainActivity
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.KeywordSpotter
import com.k2fsa.sherpa.onnx.KeywordSpotterConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * User-started, visible microphone foreground service.
 * Detects the English wake phrase locally. It never uploads microphone audio.
 */
class AssistantForegroundService : Service() {
    private val running = AtomicBoolean(false)
    private var worker: Thread? = null
    private var recorder: AudioRecord? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification("मॉडल तैयार किया जा रहा है…"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopListening()
            stopSelf()
            return START_NOT_STICKY
        }
        if (running.compareAndSet(false, true)) {
            worker = Thread({ listenLoop() }, "JarvisWakeWord").apply { start() }
        }
        return START_STICKY
    }

    private fun listenLoop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        var spotter: KeywordSpotter? = null
        var stream: com.k2fsa.sherpa.onnx.OnlineStream? = null
        try {
            val dir = File(filesDir, "wake/hey-jarvis").apply { mkdirs() }
            val encoder = File(dir, "encoder.int8.onnx")
            val decoder = File(dir, "decoder.onnx")
            val joiner = File(dir, "joiner.int8.onnx")
            val tokens = File(dir, "tokens.txt")
            val bpe = File(dir, "bpe.model")
            downloadIfMissing("https://huggingface.co/mobilebytesensei/sherpa-onnx-kws-zipformer-gigaspeech-3.3M/resolve/main/encoder-epoch-12-avg-2-chunk-16-left-64.int8.onnx", encoder)
            downloadIfMissing("https://huggingface.co/mobilebytesensei/sherpa-onnx-kws-zipformer-gigaspeech-3.3M/resolve/main/decoder-epoch-12-avg-2-chunk-16-left-64.onnx", decoder)
            downloadIfMissing("https://huggingface.co/mobilebytesensei/sherpa-onnx-kws-zipformer-gigaspeech-3.3M/resolve/main/joiner-epoch-12-avg-2-chunk-16-left-64.int8.onnx", joiner)
            downloadIfMissing("https://huggingface.co/mobilebytesensei/sherpa-onnx-kws-zipformer-gigaspeech-3.3M/resolve/main/tokens.txt", tokens)
            downloadIfMissing("https://huggingface.co/mobilebytesensei/sherpa-onnx-kws-zipformer-gigaspeech-3.3M/resolve/main/bpe.model", bpe)

            val model = OnlineModelConfig(
                transducer = OnlineTransducerModelConfig(
                    encoder = encoder.absolutePath,
                    decoder = decoder.absolutePath,
                    joiner = joiner.absolutePath
                ),
                tokens = tokens.absolutePath,
                numThreads = 2,
                provider = "cpu",
                modelType = "zipformer2",
                modelingUnit = "bpe",
                bpeVocab = bpe.absolutePath
            )
            spotter = KeywordSpotter(
                config = KeywordSpotterConfig(
                    featConfig = FeatureConfig(sampleRate = SAMPLE_RATE, featureDim = 80),
                    modelConfig = model,
                    maxActivePaths = 4,
                    keywordsScore = 1.5f,
                    keywordsThreshold = 0.25f,
                    numTrailingBlanks = 2
                )
            )
            stream = spotter.createStream("hey jarvis")
            val minBuffer = AudioRecord.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            check(minBuffer > 0) { "इस डिवाइस पर 16 kHz microphone audio उपलब्ध नहीं है।" }
            val audio = AudioRecord(
                MediaRecorder.AudioSource.MIC, SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuffer * 2, 4096)
            )
            check(audio.state == AudioRecord.STATE_INITIALIZED) { "Microphone शुरू नहीं हो सका।" }
            recorder = audio
            audio.startRecording()
            updateNotification("सुन रहा है — “Hey Jarvis” बोलें")
            val pcm = ShortArray(2048)
            while (running.get()) {
                val count = audio.read(pcm, 0, pcm.size)
                if (count <= 0) continue
                val samples = FloatArray(count) { pcm[it] / 32768.0f }
                stream.acceptWaveform(samples, SAMPLE_RATE)
                while (spotter.isReady(stream)) spotter.decode(stream)
                val detected = spotter.getResult(stream).keyword
                if (detected.equals("hey jarvis", ignoreCase = true)) {
                    updateNotification("Wake word मिला — JARVIS खोल रहा है")
                    val open = Intent(this, MainActivity::class.java).apply {
                        action = ACTION_WAKE
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    startActivity(open)
                    spotter.reset(stream)
                    Thread.sleep(1800)
                    updateNotification("सुन रहा है — “Hey Jarvis” बोलें")
                }
            }
        } catch (error: Exception) {
            updateNotification("Wake-word सेवा बंद: ${error.message ?: "त्रुटि"}")
            running.set(false)
            stopSelf()
        } finally {
            try { recorder?.stop() } catch (_: Exception) { }
            recorder?.release()
            recorder = null
            stream?.release()
            spotter?.release()
        }
    }

    private fun downloadIfMissing(url: String, file: File) {
        if (file.exists() && file.length() > 1000) return
        val temp = File(file.parentFile, file.name + ".part")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 90000
            instanceFollowRedirects = true
        }
        try {
            connection.connect()
            check(connection.responseCode in 200..299) { "Wake model download HTTP ${connection.responseCode}" }
            connection.inputStream.use { input ->
                temp.outputStream().buffered().use { output -> input.copyTo(output) }
            }
            check(temp.length() > 1000) { "Wake model file अधूरी है: ${file.name}" }
            if (file.exists()) file.delete()
            check(temp.renameTo(file)) { "Wake model save नहीं हुआ: ${file.name}" }
        } finally {
            connection.disconnect()
            if (temp.exists()) temp.delete()
        }
    }

    private fun stopListening() {
        running.set(false)
        try { recorder?.stop() } catch (_: Exception) { }
        worker?.interrupt()
    }

    override fun onDestroy() {
        stopListening()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "BHARAT JARVIS microphone", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(message: String): Notification {
        val stopIntent = Intent(this, AssistantForegroundService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("BHARAT JARVIS")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Listening बंद", stopPending)
            .build()
    }

    private fun updateNotification(message: String) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, buildNotification(message))
    }

    companion object {
        const val ACTION_WAKE = "com.bharat.jarvis.WAKE_DETECTED"
        private const val ACTION_STOP = "com.bharat.jarvis.STOP_LISTENING"
        private const val CHANNEL_ID = "bharat_jarvis_assistant"
        private const val NOTIFICATION_ID = 4101
        private const val SAMPLE_RATE = 16000
    }
}
