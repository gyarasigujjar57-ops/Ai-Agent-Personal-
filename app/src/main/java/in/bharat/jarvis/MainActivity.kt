package com.bharat.jarvis

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.speech.tts.TextToSpeech
import android.speech.RecognizerIntent
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.bharat.jarvis.assistant.AgentOrchestrator
import com.bharat.jarvis.assistant.TaskComplexityRouter
import com.bharat.jarvis.assistant.AgentRouter
import com.bharat.jarvis.assistant.DeviceCommandHandler
import com.bharat.jarvis.assistant.ChatMemoryStore
import com.bharat.jarvis.assistant.ChatMessage
import com.bharat.jarvis.assistant.AssistantForegroundService
import com.bharat.jarvis.assistant.LlamatikLocalEngine
import com.bharat.jarvis.assistant.AgentServerApiClient
import com.bharat.jarvis.assistant.ConversationStyle
import com.bharat.jarvis.assistant.ComfyUiVideoEngine
import androidx.core.content.FileProvider
import org.json.JSONObject
import com.bharat.jarvis.assistant.DocumentOcr
import com.bharat.jarvis.assistant.OfflineHindiSpeechEngine
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    private lateinit var localEngine: LlamatikLocalEngine
    private lateinit var preferences: SharedPreferences
    private var speechOutput: TextToSpeech? = null
    private var pendingExportText: String = ""
    private val voiceDraft = mutableStateOf("")
    private val voiceAutoSubmit = mutableStateOf(false)
    private val incomingShare = mutableStateOf("")
    private var launchWakeCapture: (() -> Unit)? = null
    private var wakeCapturePending = false
    private var speakNextReply = false
    private var resumeWakeAfterReply = false
    private lateinit var deviceCommands: DeviceCommandHandler
    private val ocrDraft = mutableStateOf("")
    private val ocrStatus = mutableStateOf("दस्तावेज़ OCR अभी इस्तेमाल नहीं हुआ है।")
    private val modelStatus = mutableStateOf("अभी कोई स्थानीय AI मॉडल लोड नहीं है।")
    private val backendStatus = mutableStateOf("ऑनलाइन एजेंट सर्वर सर्वर सेट नहीं है।")

    private val pdfStatus = mutableStateOf("PDF OCR अभी इस्तेमाल नहीं हुआ है।")
    private val offlineSpeechStatus = mutableStateOf("Hindi offline speech model अभी डाउनलोड नहीं है।")
    private val workflowJson = mutableStateOf("")
    private val workflowName = mutableStateOf("अभी workflow नहीं चुना")
    private val videoStatus = mutableStateOf("Video generation के लिए अपना ComfyUI API workflow चुनें।")
    private val videoServerUrl = mutableStateOf("")
    private val videoPrompt = mutableStateOf("")
    private val videoPromptNodeId = mutableStateOf("")

    private val workflowPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            lifecycleScope.launch {
                try {
                    val json = withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Workflow file नहीं पढ़ी जा सकी।")
                    }
                    JSONObject(json)
                    workflowJson.value = json
                    workflowName.value = uri.lastPathSegment ?: "ComfyUI workflow"
                    videoStatus.value = "Workflow JSON लोड हो गया। Positive prompt node ID भरकर Generate दबाएँ।"
                } catch (error: Exception) {
                    workflowJson.value = ""
                    videoStatus.value = "Workflow नहीं पढ़ा गया: ${error.message ?: "गलत JSON"}"
                }
            }
        }
    }

    private val modelPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            lifecycleScope.launch {
                val selectedName = queryDisplayName(uri)
                if (!selectedName.endsWith(".gguf", ignoreCase = true)) {
                    modelStatus.value = "गलत फ़ाइल चुनी गई: $selectedName। कृपया GGUF मॉडल फ़ाइल चुनें।"
                    return@launch
                }
                modelStatus.value = "मॉडल कॉपी और लोड हो रहा है। बड़ी फ़ाइल में समय लग सकता है…"
                try {
                    val path = withContext(Dispatchers.IO) { copyModelToAppStorage(uri) }
                    val loaded = withContext(Dispatchers.IO) { localEngine.loadModel(path) }
                    if (loaded) preferences.edit().putString("local_model_path", path).apply()
                    modelStatus.value = if (loaded) {
                        "स्थानीय AI मॉडल तैयार है। अब चैट ऑफलाइन भी जवाब दे सकती है।"
                    } else {
                        "मॉडल लोड नहीं हुआ। GGUF फ़ाइल और फोन की RAM जाँचें।"
                    }
                } catch (error: Exception) {
                    modelStatus.value = "मॉडल लोड करने में समस्या: ${error.message ?: "अज्ञात त्रुटि"}"
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        incomingShare.value = sharedTextFrom(intent).orEmpty()
        localEngine = LlamatikLocalEngine()
        val offlineHindiSpeech = OfflineHindiSpeechEngine(this)
        offlineSpeechStatus.value = if (offlineHindiSpeech.isModelReady()) "Hindi offline speech model तैयार है।" else "Hindi offline model एक बार डाउनलोड करना होगा (लगभग 190 MB)।"
        speechOutput = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) speechOutput?.language = Locale("hi", "IN")
        }

        val permissions = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (permissions.isNotEmpty()) permissionLauncher.launch(permissions.toTypedArray())

        preferences = getSharedPreferences("jarvis_connections", MODE_PRIVATE)
        val exportChat = registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            if (uri != null) {
                try {
                    contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                        writer.write(pendingExportText)
                    }
                    backendStatus.value = "चैट export फ़ाइल सेव हो गई।"
                } catch (error: Exception) {
                    backendStatus.value = "चैट export नहीं हो सका: ${error.message ?: "त्रुटि"}"
                }
            }
        }

        val memory = ChatMemoryStore(this)
        memory.markInterruptedAgentTasks()
        val router = AgentRouter()
        deviceCommands = DeviceCommandHandler(this)
        val savedModelPath = preferences.getString("local_model_path", null)
        if (!savedModelPath.isNullOrBlank() && File(savedModelPath).exists()) {
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val loaded = localEngine.loadModel(savedModelPath)
                    modelStatus.value = if (loaded) "पिछला ऑफलाइन AI मॉडल अपने आप लोड हो गया।"
                    else "पिछला मॉडल लोड नहीं हुआ; नया GGUF मॉडल चुनें।"
                } catch (error: Exception) {
                    modelStatus.value = "ऑफलाइन मॉडल लोड नहीं हुआ: ${error.message ?: "त्रुटि"}"
                }
            }
        }

        val pdfPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                lifecycleScope.launch {
                    pdfStatus.value = "PDF के पृष्ठों से हिंदी और अंग्रेज़ी टेक्स्ट पढ़ा जा रहा है…"
                    try {
                        val extracted = withContext(Dispatchers.IO) {
                            DocumentOcr(this@MainActivity).recognizePdf(uri)
                        }
                        if (extracted.isBlank()) {
                            pdfStatus.value = "PDF में पढ़ने योग्य टेक्स्ट नहीं मिला।"
                        } else {
                            ocrDraft.value = "PDF से पढ़ा गया टेक्स्ट (भेजने से पहले जाँचें):\n" + extracted
                            pdfStatus.value = "PDF OCR पूरा हुआ। पृष्ठों का टेक्स्ट चैट ड्राफ्ट में है।"
                        }
                    } catch (error: Exception) {
                        pdfStatus.value = "PDF OCR नहीं हो सका: ${error.message ?: "अज्ञात त्रुटि"}"
                    }
                }
            }
        }

        val documentPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                lifecycleScope.launch {
                    ocrStatus.value = "फोटो से हिंदी और अंग्रेज़ी टेक्स्ट पढ़ा जा रहा है…"
                    try {
                        val extracted = withContext(Dispatchers.IO) {
                            DocumentOcr(this@MainActivity).recognize(uri)
                        }
                        if (extracted.isBlank()) {
                            ocrStatus.value = "इस फोटो में पढ़ने योग्य टेक्स्ट नहीं मिला। साफ़ और सीधी फोटो चुनें।"
                        } else {
                            ocrDraft.value = "दस्तावेज़ से पढ़ा गया टेक्स्ट (भेजने से पहले जाँचें):\n" + extracted
                            ocrStatus.value = "टेक्स्ट पढ़ लिया गया। अब चैट ड्राफ्ट में जाँचें और जरूरत हो तो सुधारें।"
                        }
                    } catch (error: Exception) {
                        ocrStatus.value = "OCR नहीं हो सका: ${error.message ?: "अज्ञात त्रुटि"}"
                    }
                }
            }
        }

        val speechInput = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode != RESULT_OK) wakeCapturePending = false
            if (result.resultCode == RESULT_OK) {
                val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    val fromWakeWord = wakeCapturePending
                    wakeCapturePending = false
                    lifecycleScope.launch {
                        val deviceReply = withContext(Dispatchers.IO) { deviceCommands.execute(spoken) }
                        if (deviceReply != null) {
                            speakNextReply = false
                            voiceAutoSubmit.value = false
                            speechOutput?.speak(deviceReply, TextToSpeech.QUEUE_FLUSH, null, "jarvis-wake-action")
                        } else {
                            voiceDraft.value = spoken
                            if (fromWakeWord) {
                                speakNextReply = true
                                voiceAutoSubmit.value = true
                            }
                        }
                        if (preferences.getBoolean("wake_enabled", false)) {
                            startService(Intent(this@MainActivity, AssistantForegroundService::class.java).setAction(AssistantForegroundService.ACTION_RESUME))
                        }
                    }
                } else {
                    wakeCapturePending = false
                }
            }
        }
        launchWakeCapture = {
            wakeCapturePending = true
            val wakeIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "BHARAT JARVIS सुन रहा है — अपना आदेश बोलें")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            try {
                speechInput.launch(wakeIntent)
            } catch (_: ActivityNotFoundException) {
                wakeCapturePending = false
                backendStatus.value = "इस फोन में Speech Recognition सेवा उपलब्ध नहीं है।"
            }
        }

        setContent {
            var running by remember { mutableStateOf(preferences.getBoolean("wake_enabled", false)) }
            var overlayRunning by remember { mutableStateOf(false) }
            var assistantPersona by remember { mutableStateOf(preferences.getString("assistant_persona", "JARVIS") ?: "JARVIS") }
            var draft by remember { mutableStateOf("") }
            var sending by remember { mutableStateOf(false) }
            var activeTaskJob by remember { mutableStateOf<Job?>(null) }
            var speakReplies by remember { mutableStateOf(preferences.getBoolean("speak_replies", true)) }
            var showBackendSettings by remember { mutableStateOf(false) }
            var showClearHistoryDialog by remember { mutableStateOf(false) }
            var showTaskHistoryDialog by remember { mutableStateOf(false) }
            val taskHistory = remember { mutableStateListOf<com.bharat.jarvis.assistant.AgentTaskRecord>() }
            val recentTasks = remember { mutableStateListOf<com.bharat.jarvis.assistant.AgentTaskRecord>().apply { addAll(memory.recentAgentTasks(8)) } }
            var backendUrl by remember { mutableStateOf(preferences.getString("openjarvis_url", "") ?: "") }
            var backendModel by remember { mutableStateOf(preferences.getString("openjarvis_model", "openclaw/default") ?: "openclaw/default") }
            var backendToken by remember { mutableStateOf("") }
            var allowOnlineFallback by remember {
                mutableStateOf(preferences.getBoolean("allow_online_fallback", false))
            }
            val messages = remember { mutableStateListOf<ChatMessage>().apply { addAll(memory.latest()) } }

            MaterialTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(title = {
                            Column {
                                Text("BHARAT JARVIS")
                                Text("Voice-first personal assistant", style = MaterialTheme.typography.labelSmall)
                            }
                        })
                    }
                ) { padding ->
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (!running && ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                    permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                                    backendStatus.value = "माइक्रोफोन अनुमति दें, फिर JARVIS चालू करें।"
                                    return@Button
                                }
                                val intent = Intent(this@MainActivity, AssistantForegroundService::class.java)
                                if (running) {
                                    stopService(intent)
                                    preferences.edit().putBoolean("wake_enabled", false).apply()
                                    running = false
                                    backendStatus.value = "JARVIS सुनना बंद है।"
                                } else {
                                    try {
                                        ContextCompat.startForegroundService(this@MainActivity, intent)
                                        preferences.edit().putBoolean("wake_enabled", true).apply()
                                        running = true
                                        backendStatus.value = "JARVIS voice engine शुरू हो रहा है। तैयार होने पर notification में “सुन रहा है” दिखेगा।"
                                    } catch (error: Exception) {
                                        running = false
                                        backendStatus.value = "Voice engine शुरू नहीं हुआ: " + (error.message ?: "त्रुटि")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(58.dp)
                        ) { Text(if (running) "JARVIS बंद करें" else "JARVIS चालू करें") }
                        Text(
                            if (running) "Voice assistant चालू करने का अनुरोध भेजा गया है। Notification में listening status देखें।"
                            else "बटन दबाकर microphone listening शुरू करें। “Hey Jarvis” बोलकर आदेश दें.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(backendStatus.value, style = MaterialTheme.typography.bodySmall)

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Assistant mode", modifier = Modifier.weight(1f))
                            FilterChip(selected = assistantPersona == "JARVIS", onClick = { assistantPersona = "JARVIS"; preferences.edit().putString("assistant_persona", "JARVIS").apply() }, label = { Text("JARVIS") })
                            Spacer(Modifier.width(8.dp))
                            FilterChip(selected = assistantPersona == "MAYA", onClick = { assistantPersona = "MAYA"; preferences.edit().putString("assistant_persona", "MAYA").apply() }, label = { Text("MAYA") })
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("ऑफलाइन पहले", style = MaterialTheme.typography.titleSmall)
                                Text("इंटरनेट तभी इस्तेमाल होगा जब आप अनुमति देंगे। बाहरी सर्वर का अपना शुल्क हो सकता है; यह ऐप उसे मुफ्त होने की गारंटी नहीं देता।", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(
                                checked = allowOnlineFallback,
                                onCheckedChange = {
                                    allowOnlineFallback = it
                                    preferences.edit().putBoolean("allow_online_fallback", it).apply()
                                }
                            )
                        }

                        Text("AI वीडियो — ComfyUI server", style = MaterialTheme.typography.titleSmall)
                        Text("वीडियो आपके चुने हुए बाहरी server/GPU पर बनेगा। उसकी बिजली, hosting या GPU लागत मुफ्त होना जरूरी नहीं है। ₹0 की गारंटी के लिए केवल अपना verified free/local server इस्तेमाल करें।", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = videoServerUrl.value,
                            onValueChange = { videoServerUrl.value = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("ComfyUI HTTPS server URL") },
                            placeholder = { Text("https://your-comfyui-server.example") },
                            singleLine = true
                        )
                        OutlinedButton(
                            onClick = { workflowPicker.launch(arrayOf("application/json", "text/*", "*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("ComfyUI API workflow JSON चुनें") }
                        Text(workflowName.value, style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = videoPromptNodeId.value,
                            onValueChange = { videoPromptNodeId.value = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Positive prompt node ID") },
                            placeholder = { Text("उदाहरण: 6") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = videoPrompt.value,
                            onValueChange = { videoPrompt.value = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("वीडियो में क्या बनाना है?") },
                            minLines = 2,
                            maxLines = 4
                        )
                        Button(
                            onClick = {
                                lifecycleScope.launch {
                                    videoStatus.value = "ComfyUI पर video generation शुरू…"
                                    try {
                                        val output = withContext(Dispatchers.IO) {
                                            val workflow = JSONObject(workflowJson.value)
                                            val nodeId = videoPromptNodeId.value.trim()
                                            val prompt = videoPrompt.value.trim()
                                            if (prompt.isNotBlank()) {
                                                require(nodeId.isNotBlank()) { "Prompt node ID भरें।" }
                                                val node = workflow.optJSONObject(nodeId)
                                                    ?: error("Workflow में node ID $nodeId नहीं मिला।")
                                                val inputs = node.optJSONObject("inputs")
                                                    ?: error("इस node में inputs नहीं हैं।")
                                                inputs.put("text", prompt)
                                            }
                                            ComfyUiVideoEngine(this@MainActivity, videoServerUrl.value.trim())
                                                .generateVideo(workflow.toString())
                                        }
                                        val contentUri = FileProvider.getUriForFile(
                                            this@MainActivity,
                                            "$packageName.fileprovider",
                                            output
                                        )
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = when (output.extension.lowercase()) {
                                                "gif" -> "image/gif"
                                                "webm" -> "video/webm"
                                                else -> "video/mp4"
                                            }
                                            putExtra(Intent.EXTRA_STREAM, contentUri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        startActivity(Intent.createChooser(share, "Generated video साझा करें"))
                                        videoStatus.value = "वीडियो बन गया। Share sheet खुली है; पोस्ट करने से पहले स्वयं जाँचें।"
                                    } catch (error: Exception) {
                                        videoStatus.value = "वीडियो नहीं बना: ${error.message ?: "अज्ञात त्रुटि"}"
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = workflowJson.value.isNotBlank() && videoServerUrl.value.isNotBlank() && videoStatus.value != "ComfyUI पर video generation शुरू…"
                        ) { Text("ComfyUI से वीडियो बनाएं") }
                        Text(videoStatus.value, style = MaterialTheme.typography.bodySmall)

                        OutlinedButton(
                            onClick = { modelPicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("फोन से GGUF AI मॉडल चुनें") }
                        Text(modelStatus.value, style = MaterialTheme.typography.bodySmall)

                        OutlinedButton(
                            onClick = {
                                pendingExportText = memory.latest(10000).joinToString("\n\n") { message ->
                                    "[${message.speaker}] ${message.text}"
                                }
                                if (pendingExportText.isBlank()) pendingExportText = "अभी कोई चैट इतिहास उपलब्ध नहीं है।"
                                exportChat.launch("bharat-jarvis-chat.txt")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("बातचीत रिकॉर्ड export करें") }

                        OutlinedButton(
                            onClick = { showClearHistoryDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("बातचीत रिकॉर्ड मिटाएँ") }
                        OutlinedButton(
                            onClick = {
                                taskHistory.clear()
                                taskHistory.addAll(memory.recentAgentTasks(50))
                                showTaskHistoryDialog = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("BOSS के पुराने काम देखें") }

                        if (showTaskHistoryDialog) {
                            AlertDialog(
                                onDismissRequest = { showTaskHistoryDialog = false },
                                title = { Text("BOSS — काम का इतिहास") },
                                text = {
                                    if (taskHistory.isEmpty()) {
                                        Text("अभी तक कोई Agent Task सेव नहीं है।")
                                    } else {
                                        LazyColumn(
                                            modifier = Modifier.heightIn(max = 420.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            items(taskHistory, key = { it.id }) { task ->
                                                Card(modifier = Modifier.fillMaxWidth()) {
                                                    Column(Modifier.padding(10.dp)) {
                                                        Text(task.request, style = MaterialTheme.typography.titleSmall)
                                                        Text("स्थिति: " + when (task.status) {
                                                            "completed" -> "पूरा"
                                                            "running" -> "चल रहा है"
                                                            "failed" -> "असफल"
                                                            "cancelled" -> "यूज़र ने रोका"
                                                            else -> task.status
                                                        })
                                                        if (task.result.isNotBlank()) {
                                                            Text(task.result, style = MaterialTheme.typography.bodySmall)
                                                        }
                                                        Text(
                                                            "समय: " + java.text.DateFormat.getDateTimeInstance().format(java.util.Date(task.updatedAt)),
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                        if (task.status == "failed" || task.status == "cancelled" || task.status == "interrupted") {
                                                            TextButton(onClick = {
                                                                draft = task.request
                                                                showTaskHistoryDialog = false
                                                            }) { Text("इस काम को फिर से चलाएँ") }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = { showTaskHistoryDialog = false }) { Text("बंद करें") }
                                }
                            )
                        }

                        if (showClearHistoryDialog) {
                            AlertDialog(
                                onDismissRequest = { showClearHistoryDialog = false },
                                title = { Text("बातचीत रिकॉर्ड मिटाएँ?") },
                                text = { Text("इस फोन में सेव बातचीत और उसका संदर्भ स्थायी रूप से मिट जाएगा। यह कार्रवाई वापस नहीं होगी।") },
                                confirmButton = {
                                    TextButton(onClick = {
                                        memory.clearAll()
                                        messages.clear()
                                        showClearHistoryDialog = false
                                    }) { Text("रिकॉर्ड मिटाएँ") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showClearHistoryDialog = false }) { Text("रद्द करें") }
                                }
                            )
                        }

                        OutlinedButton(
                            onClick = { showBackendSettings = !showBackendSettings },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (showBackendSettings) "ऑनलाइन सेटिंग बंद करें" else "एजेंट सर्वर जोड़ें") }

                        if (showBackendSettings) {
                            Text("वैकल्पिक OpenAI-compatible एजेंट सर्वर", style = MaterialTheme.typography.titleSmall)

                            OutlinedTextField(
                                value = backendUrl,
                                onValueChange = { backendUrl = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("एजेंट सर्वर HTTPS सर्वर URL") },
                                placeholder = { Text("https://your-server.example") },
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = backendModel,
                                onValueChange = { backendModel = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("मॉडल नाम") },
                                placeholder = { Text("qwen3:8b") },
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = backendToken,
                                onValueChange = { backendToken = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("सर्वर टोकन (यदि आवश्यक हो)") },
                                placeholder = { Text("टोकन केवल इस सत्र में रहेगा") },
                                singleLine = true
                            )
                            Button(
                                onClick = {
                                    preferences.edit()
                                        .putString("openjarvis_url", backendUrl.trim())
                                        .putString("openjarvis_model", backendModel.trim())
                                        .apply()
                                    val endpoint = backendUrl.trim()
                                    val selectedModel = backendModel.trim()
                                    lifecycleScope.launch {
                                        backendStatus.value = "एजेंट सर्वर सर्वर जाँचा जा रहा है…"
                                        try {
                                            val client = AgentServerApiClient(endpoint, selectedModel, backendToken)
                                            val healthy = client.healthCheck()
                                            val availableModels = if (healthy) client.listModels() else emptyList()
                                            backendStatus.value = when {
                                                !healthy -> "सर्वर जवाब नहीं दे रहा। URL और सर्वर चालू होने की जाँचें।"
                                                availableModels.isNotEmpty() && backendModel !in availableModels ->
                                                    "सर्वर चालू है, लेकिन चुना मॉडल सूची में नहीं मिला: ${availableModels.joinToString()}"
                                                else -> "एजेंट सर्वर सर्वर जुड़ गया। मॉडल सूची: ${availableModels.joinToString().ifBlank { "उपलब्ध नहीं" }}"
                                            }
                                        } catch (error: Exception) {
                                            backendStatus.value = "कनेक्शन नहीं हुआ: ${error.message ?: "अज्ञात त्रुटि"}"
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("सेव करें और कनेक्शन जाँचें") }
                            Text(backendStatus.value, style = MaterialTheme.typography.bodySmall)
                        }

                        Card(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("ASSISTANT COMMAND CENTER", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (sending) "JARVIS आपका काम कर रहा है…" else "आवाज़ से आदेश दें या नीचे अपना काम लिखें।",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Divider()
                                Text("हाल के काम", style = MaterialTheme.typography.titleSmall)
                                if (recentTasks.isEmpty()) {
                                    Text("अभी कोई काम दर्ज नहीं है। पहला आदेश देने पर उसकी प्रगति यहाँ दिखेगी।", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxWidth().weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(recentTasks, key = { it.id }) { task ->
                                            Column(Modifier.fillMaxWidth()) {
                                                Text(task.request, style = MaterialTheme.typography.bodyMedium)
                                                Text(
                                                    when (task.status) {
                                                        "running" -> "चल रहा है"
                                                        "completed" -> "पूरा"
                                                        "cancelled" -> "आपने रोका"
                                                        "failed" -> "अधूरा / असफल"
                                                        else -> task.status
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = when (task.status) {
                                                        "completed" -> MaterialTheme.colorScheme.primary
                                                        "failed", "cancelled", "interrupted" -> MaterialTheme.colorScheme.error
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                                if (task.result.isNotBlank()) {
                                                    Text(task.result.take(220), style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                            Divider()
                                        }
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("JARVIS का जवाब आवाज़ में", modifier = Modifier.weight(1f))
                            Switch(checked = speakReplies, onCheckedChange = {
                                speakReplies = it
                                preferences.edit().putBoolean("speak_replies", it).apply()
                            })
                        }
                        LaunchedEffect(ocrDraft.value) {
                            if (ocrDraft.value.isNotBlank()) {
                                draft = ocrDraft.value
                                ocrDraft.value = ""
                            }
                        }
                        LaunchedEffect(incomingShare.value) {
                            if (incomingShare.value.isNotBlank()) {
                                draft = incomingShare.value
                                incomingShare.value = ""
                            }
                        }
                        LaunchedEffect(voiceDraft.value) {
                            if (voiceDraft.value.isNotBlank()) {
                                draft = voiceDraft.value
                                voiceDraft.value = ""
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("आवाज़ से आदेश दें", modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "अपना संदेश बोलें")
                                }
                                try { speechInput.launch(intent) }
                                catch (_: ActivityNotFoundException) { backendStatus.value = "इस फोन में Speech Recognition सेवा उपलब्ध नहीं है।" }
                            }) { Text("माइक") }
                        }

                        OutlinedButton(
                            onClick = {
                                lifecycleScope.launch {
                                    offlineSpeechStatus.value = "Hindi offline model डाउनलोड हो रहा है; पहली बार इंटरनेट चाहिए…"
                                    try {
                                        withContext(Dispatchers.IO) {
                                            offlineHindiSpeech.downloadModel { progress ->
                                                runOnUiThread { offlineSpeechStatus.value = progress }
                                            }
                                        }
                                        offlineSpeechStatus.value = "Hindi offline speech model तैयार है। अब इंटरनेट के बिना बोल सकते हैं।"
                                    } catch (error: Exception) {
                                        offlineSpeechStatus.value = "Model डाउनलोड नहीं हुआ: ${error.message ?: "त्रुटि"}"
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !offlineHindiSpeech.isModelReady()
                        ) { Text("Hindi offline speech model डाउनलोड करें") }
                        OutlinedButton(
                            onClick = {
                                lifecycleScope.launch {
                                    offlineSpeechStatus.value = "बोलें; चुप होने पर रिकॉर्डिंग अपने आप रुकेगी…"
                                    try {
                                        val transcript = withContext(Dispatchers.IO) {
                                            offlineHindiSpeech.recordAndTranscribe()
                                        }
                                        if (transcript.isNotBlank()) {
                                            voiceDraft.value = transcript
                                            offlineSpeechStatus.value = "ऑफलाइन आवाज़ टेक्स्ट में बदल गई।"
                                        } else {
                                            offlineSpeechStatus.value = "आवाज़ समझ नहीं आई; फिर से कोशिश करें।"
                                        }
                                    } catch (error: Exception) {
                                        offlineSpeechStatus.value = "Offline speech नहीं चला: ${error.message ?: "त्रुटि"}"
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = offlineHindiSpeech.isModelReady() && !sending
                        ) { Text("Hindi offline mic (8 सेकंड)") }
                        Text(offlineSpeechStatus.value, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(
                            onClick = { documentPicker.launch(arrayOf("image/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("दस्तावेज़ की फोटो पढ़ें (हिंदी + English)") }
                        Text(ocrStatus.value, style = MaterialTheme.typography.bodySmall)

                        OutlinedButton(
                            onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("बहु-पृष्ठ PDF पढ़ें (पहले 25 पृष्ठ)") }
                        Text(pdfStatus.value, style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("अपना आदेश या काम बताएं…") },
                            minLines = 1,
                            maxLines = 4
                        )
                        val sendMessage: () -> Unit = {
                                val userText = draft.trim()
                                if (userText.isNotEmpty() && !sending) {
                                    val userId = memory.add("आप", userText)
                                    messages.add(ChatMessage(userId, "आप", userText, System.currentTimeMillis()))
                                    draft = ""
                                    sending = true
                                    val taskId = memory.startAgentTask(userText)
                                    recentTasks.clear()
                                    recentTasks.addAll(memory.recentAgentTasks(8))
                                    val configuredBackendUrl = backendUrl.trim()
                                    val configuredBackendModel = backendModel.trim()
                                    activeTaskJob = lifecycleScope.launch {
                                        val result = try {
                                            withContext(Dispatchers.IO) {
                                                val recentContext = (memory.latest(8) + memory.search(userText, 8)).distinctBy { it.id }.takeLast(16).joinToString("\n") { it.speaker + ": " + it.text }
                                                val deviceAction = deviceCommands.execute(userText)
                                                val useWorkerTeam = TaskComplexityRouter.requiresTeam(userText)
                                                val onlineConfigured = allowOnlineFallback && configuredBackendUrl.isNotBlank()
                                                val preferOnline = onlineConfigured &&
                                                    (ConversationStyle.needsOnline(userText) || useWorkerTeam)
                                                val onlineReply = if (deviceAction == null && preferOnline) {
                                                    try {
                                                        val client = AgentServerApiClient(configuredBackendUrl, configuredBackendModel, backendToken)
                                                        if (useWorkerTeam) {
                                                            AgentOrchestrator { prompt, system ->
                                                                client.chat(prompt, system)
                                                            }.run(userText, recentContext, assistantPersona, parallelWorkers = true).displayText()
                                                        } else {
                                                            client.chat(
                                                                userText + "\n\nRecent conversation context:\n" + recentContext,
                                                                ConversationStyle.systemPrompt(assistantPersona)
                                                            )
                                                        }
                                                    } catch (_: Exception) {
                                                        null
                                                    }
                                                } else null

                                                val localReply = if (deviceAction == null &&
                                                    onlineReply.isNullOrBlank() && localEngine.isReady()) {
                                                    if (useWorkerTeam) {
                                                        AgentOrchestrator { prompt, system ->
                                                            localEngine.generate(system + "\n" + prompt)
                                                        }.run(userText, recentContext, assistantPersona, parallelWorkers = false).displayText()
                                                    } else {
                                                        localEngine.generate(
                                                            ConversationStyle.localPrompt(userText, recentContext, assistantPersona)
                                                        )
                                                    }
                                                } else null

                                                when {
                                                    deviceAction != null -> deviceAction to false
                                                    !onlineReply.isNullOrBlank() -> onlineReply to false
                                                    !localReply.isNullOrBlank() -> localReply to false
                                                    onlineConfigured -> {
                                                        val client = AgentServerApiClient(configuredBackendUrl, configuredBackendModel, backendToken)
                                                        val fallback = if (useWorkerTeam) {
                                                            AgentOrchestrator { prompt, system ->
                                                                client.chat(prompt, system)
                                                            }.run(userText, recentContext, assistantPersona, parallelWorkers = true).displayText()
                                                        } else {
                                                            client.chat(
                                                                userText + "\n\nRecent conversation context:\n" + recentContext,
                                                                ConversationStyle.systemPrompt(assistantPersona)
                                                            )
                                                        }
                                                        fallback to false
                                                    }
                                                    !localEngine.isReady() && allowOnlineFallback && configuredBackendUrl.isBlank() ->
                                                        "ऑफलाइन AI मॉडल लोड नहीं है और ऑनलाइन fallback के लिए सर्वर URL भी नहीं दिया गया। कोई paid API अपने-आप इस्तेमाल नहीं होगी।" to true
                                                    !allowOnlineFallback && !localEngine.isReady() ->
                                                        "ऑफलाइन AI मॉडल लोड नहीं है और ऑनलाइन अनुमति बंद है। GGUF मॉडल चुनें या अपना मुफ्त/स्थानीय सर्वर configure करें।" to true
                                                    else -> router.respond(userText).text to false
                                                }
                                            }
                                        } catch (cancelled: CancellationException) {
                                            memory.cancelAgentTask(taskId)
                                            recentTasks.clear()
                                            recentTasks.addAll(memory.recentAgentTasks(8))
                                            sending = false
                                            activeTaskJob = null
                                            return@launch
                                        } catch (error: Exception) {
                                            ("काम पूरा नहीं हुआ: ${error.message ?: "अज्ञात त्रुटि"}") to true
                                        }
                                        val reply = result.first
                                        memory.finishAgentTask(taskId, reply, failed = result.second)
                                        recentTasks.clear()
                                        recentTasks.addAll(memory.recentAgentTasks(8))
                                        val replyId = memory.add("JARVIS", reply)
                                        messages.add(ChatMessage(replyId, "JARVIS", reply, System.currentTimeMillis()))
                                        if (speakReplies || speakNextReply) {
                                            speakNextReply = false
                                            speechOutput?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "jarvis-reply")
                                        }
                                        if (resumeWakeAfterReply) {
                                            resumeWakeAfterReply = false
                                            if (preferences.getBoolean("wake_enabled", false)) {
                                                startService(
                                                    Intent(this@MainActivity, AssistantForegroundService::class.java)
                                                        .setAction(AssistantForegroundService.ACTION_RESUME)
                                                )
                                            }
                                        }
                                        sending = false
                                        activeTaskJob = null
                                    }
                                }
                        }
                        Button(
                            onClick = sendMessage,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = draft.isNotBlank() && !sending
                        ) { Text(if (sending) "काम चल रहा है…" else "काम शुरू करें") }
                        if (sending) {
                            OutlinedButton(
                                onClick = { activeTaskJob?.cancel() },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("चल रहा काम रोकें") }
                        }

                        LaunchedEffect(voiceAutoSubmit.value, draft, sending) {
                            if (voiceAutoSubmit.value && draft.isNotBlank() && !sending) {
                                voiceAutoSubmit.value = false
                                sendMessage()
                            }
                        }

                        Text(
                            "डिफ़ॉल्ट: ऑफलाइन GGUF AI। ऑनलाइन सर्वर केवल ऊपर अनुमति चालू करने पर fallback बनेगा।",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
        when (intent?.action) {
            AssistantForegroundService.ACTION_WAKE ->
                window.decorView.post { launchWakeCapture?.invoke() }
            AssistantForegroundService.ACTION_OFFLINE_COMMAND ->
                acceptOfflineCommand(intent)
            AssistantForegroundService.ACTION_OFFLINE_LISTEN ->
                backendStatus.value = "Hey Jarvis सुन लिया। अब 8 सेकंड तक अपना आदेश बोलें।"
        }
    }


    override fun onNewIntent(newIntent: Intent) {
        super.onNewIntent(newIntent)
        setIntent(newIntent)
        when (newIntent.action) {
            AssistantForegroundService.ACTION_WAKE ->
                window.decorView.post { launchWakeCapture?.invoke() }
            AssistantForegroundService.ACTION_OFFLINE_COMMAND ->
                acceptOfflineCommand(newIntent)
            AssistantForegroundService.ACTION_OFFLINE_LISTEN ->
                backendStatus.value = "Hey Jarvis सुन लिया। अब 8 सेकंड तक अपना आदेश बोलें।"
            else -> incomingShare.value = sharedTextFrom(newIntent).orEmpty()
        }
    }

    private fun acceptOfflineCommand(source: Intent?) {
        val command = source?.getStringExtra(AssistantForegroundService.EXTRA_COMMAND)?.trim().orEmpty()
        if (command.isBlank()) return
        wakeCapturePending = false
        speakNextReply = true
        backendStatus.value = "आवाज़ से आदेश मिला। JARVIS उसे समझकर काम शुरू कर रहा है।"
        voiceDraft.value = command
        voiceAutoSubmit.value = true
        // Resume only after the assistant has processed and spoken this captured command.
        resumeWakeAfterReply = true
    }

    private fun sharedTextFrom(source: Intent?): String? {
        if (source?.action != Intent.ACTION_SEND || source.type != "text/plain") return null
        return source.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun queryDisplayName(uri: Uri): String {
        return contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else ""
        }.orEmpty()
    }

    private fun copyModelToAppStorage(uri: Uri): String {
        val modelsDir = File(filesDir, "models").apply { mkdirs() }
        val modelFile = File(modelsDir, "jarvis-local-model.gguf")
        val input = contentResolver.openInputStream(uri)
            ?: error("चुनी गई फ़ाइल पढ़ी नहीं जा सकी।")
        input.use { source ->
            modelFile.outputStream().use { target -> source.copyTo(target) }
        }
        return modelFile.absolutePath
    }

    override fun onDestroy() {
        if (::localEngine.isInitialized) localEngine.close()
        speechOutput?.stop()
        speechOutput?.shutdown()
        speechOutput = null
        super.onDestroy()
    }
}
