package com.bharat.jarvis.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Google Gemini Developer API connector.
 * The API key is supplied at runtime and is never embedded in the APK.
 */
class GeminiApiClient(
    private val apiKey: String,
    private val model: String = "gemini-2.5-flash"
) {
    init {
        require(apiKey.isNotBlank()) { "Gemini API key डालें।" }
        require(model.matches(Regex("[A-Za-z0-9._-]+"))) { "Gemini model नाम गलत है।" }
    }

    suspend fun chat(userText: String, systemPrompt: String? = null): String =
        withContext(Dispatchers.IO) {
            require(userText.isNotBlank()) { "Message खाली है।" }
            val parts = JSONArray()
            if (!systemPrompt.isNullOrBlank()) {
                parts.put(JSONObject().put("text", "System instructions: " + systemPrompt))
            }
            parts.put(JSONObject().put("text", userText))
            val payload = JSONObject().put(
                "contents",
                JSONArray().put(
                    JSONObject().put("role", "user").put("parts", parts)
                )
            ).put(
                "generationConfig",
                JSONObject().put("temperature", 0.7).put("maxOutputTokens", 2048)
            )

            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/" +
                model + ":generateContent?key=" + java.net.URLEncoder.encode(apiKey, "UTF-8")
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 120000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
            }
            try {
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    val message = runCatching {
                        JSONObject(body).optJSONObject("error")?.optString("message")
                    }.getOrNull().orEmpty()
                    error("Gemini HTTP $code: " + message.ifBlank { body.take(500) })
                }
                val candidates = JSONObject(body).optJSONArray("candidates")
                    ?: error("Gemini response में candidates नहीं मिले।")
                val content = candidates.optJSONObject(0)?.optJSONObject("content")
                    ?: error("Gemini ने content नहीं लौटाया।")
                val responseParts = content.optJSONArray("parts") ?: JSONArray()
                buildString {
                    for (index in 0 until responseParts.length()) {
                        val text = responseParts.optJSONObject(index)?.optString("text").orEmpty()
                        if (text.isNotBlank()) {
                            if (isNotEmpty()) append("\n")
                            append(text)
                        }
                    }
                }.ifBlank { error("Gemini ने खाली जवाब दिया।") }
            } finally {
                connection.disconnect()
            }
        }
}
