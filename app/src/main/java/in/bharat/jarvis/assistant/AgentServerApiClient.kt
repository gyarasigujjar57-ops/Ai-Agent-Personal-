package com.bharat.jarvis.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * Shared OpenAI-compatible connector for self-hosted agent gateways such as
 * OpenClaw and Hermes Agent. The endpoint must be a private/trusted HTTPS URL.
 * The bearer token is supplied at runtime and is never written to preferences.
 */
class AgentServerApiClient(
    private val baseUrl: String,
    private val model: String,
    private val bearerToken: String? = null
) {
    private val root = baseUrl.trim().trimEnd('/')

    init {
        require(model.isNotBlank()) { "मॉडल नाम आवश्यक है।" }
        val uri = try { URI(root) } catch (_: Exception) {
            throw IllegalArgumentException("एजेंट सर्वर URL सही नहीं है।")
        }
        require(uri.isAbsolute && !uri.host.isNullOrBlank()) {
            "एजेंट सर्वर URL में सही host होना चाहिए।"
        }
        require(uri.userInfo == null && uri.query == null && uri.fragment == null) {
            "URL में username, password, query या fragment न रखें।"
        }
        require(uri.scheme.equals("https", ignoreCase = true) ||
            (uri.scheme.equals("http", ignoreCase = true) &&
                (uri.host.equals("localhost", ignoreCase = true) || uri.host == "127.0.0.1"))) {
            "दूरस्थ एजेंट सर्वर के लिए HTTPS आवश्यक है। HTTP केवल localhost पर स्वीकार है।"
        }
    }

    suspend fun healthCheck(): Boolean = withContext(Dispatchers.IO) {
        val connection = openConnection("/v1/models", "GET")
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
            check(code in 200..299) { "मॉडल सूची नहीं मिली (HTTP $code): $body" }
            val data = JSONObject(body).optJSONArray("data") ?: JSONArray()
            buildList {
                for (index in 0 until data.length()) {
                    data.optJSONObject(index)?.optString("id")
                        ?.takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    suspend fun chat(userText: String, systemPrompt: String? = null): String =
        withContext(Dispatchers.IO) {
            require(userText.isNotBlank()) { "संदेश खाली है।" }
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
                connection.outputStream.use {
                    it.write(payload.toString().toByteArray(Charsets.UTF_8))
                }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream.bufferedReader().use { it.readText() }
                check(code in 200..299) { "एजेंट अनुरोध विफल (HTTP $code): $body" }
                val choices = JSONObject(body).optJSONArray("choices")
                    ?: error("एजेंट सर्वर ने choices नहीं भेजे।")
                val message = choices.optJSONObject(0)?.optJSONObject("message")
                    ?: error("एजेंट सर्वर का जवाब खाली है।")
                message.optString("content").takeIf { it.isNotBlank() }
                    ?: error("एजेंट सर्वर ने खाली जवाब दिया।")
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
