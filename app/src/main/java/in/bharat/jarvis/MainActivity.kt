package in.bharat.jarvis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import in.bharat.jarvis.assistant.AgentRouter
import in.bharat.jarvis.assistant.ChatMemoryStore
import in.bharat.jarvis.assistant.ChatMessage
import in.bharat.jarvis.assistant.AssistantForegroundService

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val permissions = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (permissions.isNotEmpty()) permissionLauncher.launch(permissions.toTypedArray())

        val memory = ChatMemoryStore(this)
        val router = AgentRouter()

        setContent {
            var running by remember { mutableStateOf(false) }
            var draft by remember { mutableStateOf("") }
            val messages = remember { mutableStateListOf<ChatMessage>().apply { addAll(memory.latest()) } }

            MaterialTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(title = {
                            Column {
                                Text("BHARAT JARVIS")
                                Text("Personal AI Agent", style = MaterialTheme.typography.labelSmall)
                            }
                        })
                    }
                ) { padding ->
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (running) "बैकग्राउंड सेवा चालू" else "बैकग्राउंड सेवा बंद", modifier = Modifier.weight(1f))
                            Button(onClick = {
                                val intent = Intent(this@MainActivity, AssistantForegroundService::class.java)
                                if (running) stopService(intent)
                                else ContextCompat.startForegroundService(this@MainActivity, intent)
                                running = !running
                            }) { Text(if (running) "बंद करें" else "चालू करें") }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(messages, key = { it.id }) { message ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(message.speaker, style = MaterialTheme.typography.labelMedium)
                                        Text(message.text)
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("JARVIS से कुछ पूछें…") },
                            minLines = 1,
                            maxLines = 4
                        )
                        Button(
                            onClick = {
                                val userText = draft.trim()
                                if (userText.isNotEmpty()) {
                                    val userId = memory.add("आप", userText)
                                    messages.add(ChatMessage(userId, "आप", userText, System.currentTimeMillis()))
                                    val reply = router.respond(userText)
                                    val replyId = memory.add(reply.persona, reply.text)
                                    messages.add(ChatMessage(replyId, reply.persona, reply.text, System.currentTimeMillis()))
                                    draft = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = draft.isNotBlank()
                        ) { Text("भेजें") }

                        Text(
                            "अभी यह शुरुआती ऑफलाइन चैट और स्थानीय इतिहास है; इसमें ऑनलाइन AI या Wake Word अभी सक्रिय नहीं है।",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
