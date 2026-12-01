package com.bharat.jarvis.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * Connector for the official OpenJarvis OpenAI-compatible API.
 * Configure a reachable HTTPS OpenJarvis server; no vendor API key is
 * required unless that server owner has enabled OpenJarvis authentication.
 *
 * Never put server credentials in source code or a public APK.
 */
class OpenJarvisApiClient(
    private val baseUrl: String,
    private val model: String,
    private val bearerToken: String? = null
) {
    private val root = baseUrl.trim().trimEnd('/')

    init {
        require(model.isNotBlank()) { "OpenJarvis model name is required." }
        val uri = URI(root)
        require(uri.scheme == "https" || (uri.scheme == "http" &&
            (uri.host == "localhost" || uri.host == "127.0.0.1"))) {
            "Remote OpenJarvis connections must use HTTPS."
        }
    }

    suspend fun healthCheck(): Boolean = withContext(Dispatchers.IO) {
        val connection = openConnection("/health", "GET")
        try {
            connection.responseCode in 200..299
        } finally {
            connection.disconnect()
        }
    }

    suspend fun listModels(): List<String> = withContext(Dispatchers.IO) {
        val connection = openConnection("/v1/models", "GET")
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use { it.readText() }
            check(code in 200..299) { "OpenJarvis model list failed (HTTP $code): $body" }
            val data = JSONObject(body).optJSONArray("data") ?: JSONArray()
            buildList {
                for (index in 0 until data.length()) {
                    data.optJSONObject(index)?.optString("id")
                        ?.takeIf { it.isNotBlank() }?.let { modelId -> add(modelId) }
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    suspend fun chat(userText: String, systemPrompt: String? = null): String =
        withContext(Dispatchers.IO) {
            require(userText.isNotBlank()) { "Message is empty." }
            val messages = JSONArray()
            if (!systemPrompt.isNullOrBlank()) {
                messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
            }
            messages.put(JSONObject().put("role", "user").put("content", userText))

            val payload = JSONObject()
                .put("model", model)
                .put("messages", messages)
                .put("temperature", 0.7)
                .put("max_tokens", 1024)
                .put("stream", false)

            val connection = openConnection("/v1/chat/completions", "POST")
            try {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream.bufferedReader().use { it.readText() }
                check(code in 200..299) { "OpenJarvis request failed (HTTP $code): $body" }

                val choices = JSONObject(body).optJSONArray("choices")
                    ?: error("OpenJarvis response has no choices.")
                val message = choices.optJSONObject(0)?.optJSONObject("message")
                    ?: error("OpenJarvis response has no assistant message.")
                message.optString("content").takeIf { it.isNotBlank() }
                    ?: error("OpenJarvis returned an empty response.")
            } finally {
                connection.disconnect()
            }
        }

    private fun openConnection(path: String, method: String): HttpURLConnection {
        val connection = URL(root + path).openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 15_000
        connection.readTimeout = 120_000
        connection.setRequestProperty("Accept", "application/json")
        bearerToken?.takeIf { it.isNotBlank() }?.let {
            connection.setRequestProperty("Authorization", "Bearer $it")
        }
        return connection
    }
}
