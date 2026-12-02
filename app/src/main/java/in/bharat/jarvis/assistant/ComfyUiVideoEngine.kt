package com.bharat.jarvis.assistant

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

internal fun validateComfyUiServerUrl(serverBaseUrl: String): java.net.URI {
    val uri = try { java.net.URI(serverBaseUrl.trim()) } catch (_: Exception) {
        throw IllegalArgumentException("ComfyUI server URL सही नहीं है।")
    }
    require(uri.isAbsolute && !uri.host.isNullOrBlank() && uri.userInfo == null &&
        uri.query == null && uri.fragment == null) {
        "ComfyUI URL में सही host होना चाहिए; username, password, query या fragment न रखें।"
    }
    require(uri.scheme.equals("https", ignoreCase = true) ||
        (uri.scheme.equals("http", ignoreCase = true) &&
            (uri.host == "127.0.0.1" || uri.host.equals("localhost", true) || uri.host == "10.0.2.2"))) {
        "दूरस्थ ComfyUI server के लिए HTTPS आवश्यक है। HTTP केवल local development पर स्वीकार है।"
    }
    return uri
}

/**
 * Connects the Android app to a user-managed ComfyUI server.
 * Model weights and GPU compute stay on that server; this app does not pretend
 * that an AI video model is bundled in the APK.
 */
class ComfyUiVideoEngine(
    private val context: Context,
    private val serverBaseUrl: String
) {
    suspend fun generateVideo(
        workflowJson: String,
        timeoutMs: Long = 30L * 60L * 1000L
    ): File {
        validateComfyUiServerUrl(serverBaseUrl)
        val workflow = JSONObject(workflowJson)
        val promptId = withContext(Dispatchers.IO) {
            val body = JSONObject().put("prompt", workflow).toString()
            val response = request("POST", "/prompt", body, "application/json")
            val id = response.optString("prompt_id")
            require(id.isNotBlank()) { "ComfyUI ने prompt_id नहीं लौटाया: $response" }
            id
        }

        val started = System.currentTimeMillis()
        while (System.currentTimeMillis() - started < timeoutMs) {
            delay(2000)
            val output = withContext(Dispatchers.IO) { findVideoOutput(promptId) }
            if (output != null) return withContext(Dispatchers.IO) { downloadOutput(output) }
        }
        throw IllegalStateException("Video generation timeout. ComfyUI में prompt $promptId की स्थिति जाँचें।")
    }

    private data class OutputFile(val filename: String, val subfolder: String, val type: String)

    private fun findVideoOutput(promptId: String): OutputFile? {
        val history = request("GET", "/history/$promptId")
        val job = history.optJSONObject(promptId) ?: return null
        val outputs = job.optJSONObject("outputs") ?: return null
        val mediaKeys = listOf("videos", "gifs", "images")
        val keys = outputs.keys()
        while (keys.hasNext()) {
            val node = outputs.optJSONObject(keys.next()) ?: continue
            for (key in mediaKeys) {
                val files = node.optJSONArray(key) ?: continue
                for (i in 0 until files.length()) {
                    val item = files.optJSONObject(i) ?: continue
                    val name = item.optString("filename")
                    if (name.endsWith(".mp4", true) || name.endsWith(".webm", true) ||
                        name.endsWith(".mov", true) || name.endsWith(".gif", true)) {
                        return OutputFile(name, item.optString("subfolder"), item.optString("type", "output"))
                    }
                }
            }
        }
        return null
    }

    private fun downloadOutput(output: OutputFile): File {
        val query = "filename=${encode(output.filename)}&subfolder=${encode(output.subfolder)}&type=${encode(output.type)}"
        val connection = URL(serverBaseUrl.trimEnd('/') + "/view?$query").openConnection() as HttpURLConnection
        connection.connectTimeout = 20000
        connection.readTimeout = 120000
        try {
            require(connection.responseCode in 200..299) { "ComfyUI output download HTTP ${connection.responseCode}" }
            val extension = output.filename.substringAfterLast('.', "mp4")
            val file = File(context.cacheDir, "generated_${System.currentTimeMillis()}.$extension")
            connection.inputStream.use { input -> file.outputStream().use { input.copyTo(it) } }
            return file
        } finally {
            connection.disconnect()
        }
    }

    private fun request(method: String, path: String, body: String? = null, contentType: String? = null): JSONObject {
        val connection = URL(serverBaseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 20000
        connection.readTimeout = 30000
        if (body != null) {
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", contentType ?: "application/json")
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            require(code in 200..299) { "ComfyUI HTTP $code: $text" }
            return JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
