package in.bharat.jarvis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import in.bharat.jarvis.assistant.AssistantForegroundService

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

        setContent {
            var running by remember { mutableStateOf(false) }
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("BHARAT JARVIS", style = MaterialTheme.typography.headlineLarge)
                        Text("Personal AI Super Agent", modifier = Modifier.padding(top = 8.dp))
                        Text(
                            if (running) "सेवा चालू है" else "सेवा बंद है",
                            modifier = Modifier.padding(top = 24.dp)
                        )
                        Button(
                            onClick = {
                                val intent = Intent(this@MainActivity, AssistantForegroundService::class.java)
                                if (running) stopService(intent)
                                else ContextCompat.startForegroundService(this@MainActivity, intent)
                                running = !running
                            },
                            modifier = Modifier.padding(top = 16.dp)
                        ) {
                            Text(if (running) "सेवा बंद करें" else "बैकग्राउंड सेवा चालू करें")
                        }
                        Text(
                            "यह शुरुआती आधार संस्करण है। Wake word, AI brain और ऐप integrations अभी जोड़े जाने बाकी हैं।",
                            modifier = Modifier.padding(top = 20.dp)
                        )
                    }
                }
            }
        }
    }
}
