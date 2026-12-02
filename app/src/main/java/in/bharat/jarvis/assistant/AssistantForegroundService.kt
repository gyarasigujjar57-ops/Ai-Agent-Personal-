package com.bharat.jarvis.assistant

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.bharat.jarvis.MainActivity
import com.bharat.jarvis.assistant.OfflineHindiSpeechEngine
import com.bharat.jarvis.assistant.voice.ModelDownloader
import com.bharat.jarvis.assistant.voice.VoiceInput
import com.bharat.jarvis.assistant.voice.WakeModel

/**
 * Visible, user-started microphone service. Uses the MIT-licensed upstream sherpa-onnx voice
 * pipeline for wake-word detection, gain control and robust microphone recovery.
 */
class AssistantForegroundService : Service() {
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var started = false
    @Volatile private var setupRunning = false
    private var setupThread: Thread? = null
    private lateinit var voiceInput: VoiceInput

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification("माइक्रोफोन सेवा शुरू हो रही है…"))
        voiceInput = VoiceInput(this) { onWakeWord() }
        voiceInput.customWakePhrase = "Hey Jarvis"
        voiceInput.wakeEnabled = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                started = false
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RESUME -> {
                if (started && ::voiceInput.isInitialized) {
                    if (voiceInput.hasWakeWord && !voiceInput.isListening) {
                        voiceInput.start()
                        updateNotification("सुन रहा है — “Hey Jarvis” बोलें")
                    }
                }
                return START_STICKY
            }
        }
        if (!started) {
            started = true
            prepareAndListen()
        }
        return START_STICKY
    }

    private fun prepareAndListen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            updateNotification("माइक्रोफोन अनुमति नहीं मिली। ऐप खोलकर अनुमति दें।")
            started = false
            stopSelf()
            return
        }
        if (setupRunning) return
        setupRunning = true
        setupThread = Thread({
            try {
                if (!WakeModel.isInstalled(this)) {
                    main.post { updateNotification("पहली बार offline wake-word मॉडल डाउनलोड हो रहा है…") }
                    ModelDownloader.downloadWakeWord(this) { progress ->
                        main.post { updateNotification("Wake-word मॉडल डाउनलोड: $progress%") }
                    }
                }
                main.post {
                    if (!started) return@post
                    voiceInput.load { error ->
                        if (!started) return@load
                        setupRunning = false
                        if (error != null) updateNotification(error)
                        if (!voiceInput.hasWakeWord) {
                            updateNotification("Wake-word मॉडल लोड नहीं हुआ। ऐप खोलकर मॉडल फिर डाउनलोड करें।")
                            started = false
                            stopSelf()
                        } else {
                            voiceInput.start()
                            updateNotification("सुन रहा है — “Hey Jarvis” बोलें")
                        }
                    }
                }
            } catch (error: Exception) {
                main.post {
                    setupRunning = false
                    updateNotification("Wake-word तैयार नहीं हुआ: ${error.message ?: "त्रुटि"}")
                    started = false
                    stopSelf()
                }
            }
        }, "BharatJarvisVoiceSetup").apply { start() }
    }

    private fun onWakeWord() {
        if (!started) return
        voiceInput.stop() // release the wake listener microphone before the one-shot Hindi ASR capture
        val hindiAsr = OfflineHindiSpeechEngine(this)
        if (hindiAsr.isModelReady()) {
            openAssistant(ACTION_OFFLINE_LISTEN)
            updateNotification("अब 8 सेकंड तक अपना आदेश बोलें…")
            Thread({
                try {
                    val command = hindiAsr.recordAndTranscribe(8)
                    main.post {
                        if (!started) return@post
                        if (command.isNotBlank()) {
                            updateNotification("आदेश समझा — JARVIS काम कर रहा है")
                            openAssistant(ACTION_OFFLINE_COMMAND, command)
                        } else {
                            updateNotification("आवाज़ साफ़ नहीं मिली। दोबारा “Hey Jarvis” बोलें।")
                            voiceInput.start()
                        }
                    }
                } catch (error: Exception) {
                    main.post {
                        if (!started) return@post
                        updateNotification("Offline Hindi सुनना नहीं चला; फोन की speech सेवा खोल रहा है।")
                        openAssistant(ACTION_WAKE)
                    }
                }
            }, "BharatJarvisHindiCommand").apply { start() }
        } else {
            updateNotification("Hindi offline model नहीं मिला; फोन की speech सेवा खोल रहा है।")
            openAssistant(ACTION_WAKE)
        }
    }

    private fun openAssistant(action: String, command: String? = null) {
        val open = Intent(this, MainActivity::class.java).apply {
            this.action = action
            if (!command.isNullOrBlank()) putExtra(EXTRA_COMMAND, command)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        try {
            startActivity(open)
        } catch (error: Exception) {
            updateNotification("आदेश सुनने के लिए ऐप नहीं खुल सका।")
            if (voiceInput.hasWakeWord) voiceInput.start()
        }
    }

    override fun onDestroy() {
        started = false
        setupThread?.interrupt()
        if (::voiceInput.isInitialized) voiceInput.release()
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
            this, 1, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("BHARAT JARVIS")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(started)
            .addAction(android.R.drawable.ic_media_pause, "Listening बंद", stopPending)
            .build()
    }

    private fun updateNotification(message: String) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, buildNotification(message))
    }

    companion object {
        const val ACTION_WAKE = "com.bharat.jarvis.WAKE_DETECTED"
        const val ACTION_OFFLINE_LISTEN = "com.bharat.jarvis.OFFLINE_LISTEN"
        const val ACTION_OFFLINE_COMMAND = "com.bharat.jarvis.OFFLINE_COMMAND"
        const val EXTRA_COMMAND = "com.bharat.jarvis.EXTRA_COMMAND"
        const val ACTION_RESUME = "com.bharat.jarvis.RESUME_WAKE_LISTENING"
        private const val ACTION_STOP = "com.bharat.jarvis.STOP_LISTENING"
        private const val CHANNEL_ID = "bharat_jarvis_assistant"
        private const val NOTIFICATION_ID = 4101
    }
}
