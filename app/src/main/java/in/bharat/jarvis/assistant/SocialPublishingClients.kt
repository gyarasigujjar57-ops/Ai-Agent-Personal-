package com.bharat.jarvis.assistant

import android.content.ContentResolver
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class YouTubeVideoMetadata(
    val title: String,
    val description: String,
    val tags: List<String> = emptyList(),
    val categoryId: String = "22",
    val privacyStatus: String = "private"
)

/**
 * Official YouTube Data API resumable upload.
 * OAuth access tokens must come from a user-authorized OAuth flow and must not be hard-coded.
 */
class YouTubeVideoPublisher(private val contentResolver: ContentResolver) {
    suspend fun upload(
        videoUri: Uri,
        metadata: YouTubeVideoMetadata,
        oauthAccessToken: String,
        userApproved: Boolean
    ): String = withContext(Dispatchers.IO) {
        check(userApproved) { "यूज़र की अंतिम मंजूरी के बिना वीडियो अपलोड नहीं होगा।" }
        require(oauthAccessToken.isNotBlank()) { "YouTube OAuth authorization जरूरी है।" }
        require(metadata.title.isNotBlank()) { "वीडियो title खाली नहीं हो सकता।" }
        require(metadata.privacyStatus in setOf("private", "unlisted", "public")) { "Invalid privacy status." }

        val descriptor = contentResolver.openAssetFileDescriptor(videoUri, "r")
            ?: error("चुनी गई वीडियो फ़ाइल पढ़ी नहीं जा सकी।")
        descriptor.use { asset ->
            val size = asset.length
            require(size > 0) { "वीडियो का file size उपलब्ध नहीं है।" }
            val payload = JSONObject()
                .put("snippet", JSONObject()
                    .put("title", metadata.title)
                    .put("description", metadata.description)
                    .put("categoryId", metadata.categoryId)
                    .put("tags", org.json.JSONArray(metadata.tags)))
                .put("status", JSONObject().put("privacyStatus", metadata.privacyStatus))

            val init = URL("https://www.googleapis.com/upload/youtube/v3/videos?uploadType=resumable&part=snippet,status")
                .openConnection() as HttpURLConnection
            init.requestMethod = "POST"
            init.doOutput = true
            init.connectTimeout = 30000
            init.readTimeout = 30000
            init.setRequestProperty("Authorization", "Bearer $oauthAccessToken")
            init.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            init.setRequestProperty("X-Upload-Content-Type", "video/mp4")
            init.setRequestProperty("X-Upload-Content-Length", size.toString())
            init.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val initCode = init.responseCode
            val uploadUrl = init.getHeaderField("Location")
            val initError = if (initCode !in 200..299) init.errorStream?.bufferedReader()?.use { it.readText() } else null
            init.disconnect()
            require(initCode in 200..299 && !uploadUrl.isNullOrBlank()) {
                "YouTube upload session नहीं बना: HTTP $initCode $initError"
            }

            val upload = URL(uploadUrl).openConnection() as HttpURLConnection
            upload.requestMethod = "PUT"
            upload.doOutput = true
            upload.connectTimeout = 30000
            upload.readTimeout = 10 * 60 * 1000
            upload.setRequestProperty("Authorization", "Bearer $oauthAccessToken")
            upload.setRequestProperty("Content-Type", "video/mp4")
            upload.setFixedLengthStreamingMode(size)
            asset.createInputStream().use { input -> upload.outputStream.use { input.copyTo(it) } }
            val code = upload.responseCode
            val response = (if (code in 200..299) upload.inputStream else upload.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            upload.disconnect()
            require(code in 200..299) { "YouTube upload असफल: HTTP $code $response" }
            JSONObject(response).optString("id").also {
                require(it.isNotBlank()) { "YouTube ने video ID नहीं लौटाई।" }
            }
        }
    }
}

/**
 * Instagram Graph API Reels publisher.
 * Requires a Professional (Creator/Business) account, a Meta app with publishing
 * permission, and a publicly reachable video URL. Consumer/personal accounts are not supported.
 */
class InstagramReelsPublisher(
    private val graphApiVersion: String,
    private val instagramProfessionalAccountId: String
) {
    suspend fun publishReel(
        publicVideoUrl: String,
        caption: String,
        accessToken: String,
        userApproved: Boolean,
        shareToFeed: Boolean = true
    ): String = withContext(Dispatchers.IO) {
        check(userApproved) { "यूज़र की अंतिम मंजूरी के बिना Instagram पर पोस्ट नहीं होगा।" }
        require(publicVideoUrl.startsWith("https://")) { "Instagram को HTTPS public video URL चाहिए।" }
        require(accessToken.isNotBlank() && instagramProfessionalAccountId.isNotBlank()) {
            "Instagram Professional account authorization जरूरी है।"
        }
        val base = "https://graph.facebook.com/$graphApiVersion/$instagramProfessionalAccountId"
        val createParams = linkedMapOf(
            "media_type" to "REELS",
            "video_url" to publicVideoUrl,
            "caption" to caption,
            "share_to_feed" to shareToFeed.toString(),
            "access_token" to accessToken
        )
        val container = postForm("$base/media", createParams).optString("id")
        require(container.isNotBlank()) { "Meta ने media container ID नहीं लौटाई।" }

        var ready = false
        repeat(60) {
            if (!ready) {
                delay(2000)
                val status = getJson(
                    "https://graph.facebook.com/$graphApiVersion/$container?fields=status_code&access_token=${enc(accessToken)}"
                )
                when (status.optString("status_code")) {
                    "FINISHED" -> ready = true
                    "ERROR", "EXPIRED" -> error("Instagram media processing: ${status.optString("status_code")}")
                }
            }
        }
        require(ready) { "Instagram video processing अभी पूरा नहीं हुआ; container ID: $container" }
        val published = postForm("$base/media_publish", mapOf(
            "creation_id" to container,
            "access_token" to accessToken
        ))
        published.optString("id").also { require(it.isNotBlank()) { "Instagram publish response में media ID नहीं मिली।" } }
    }

    private fun postForm(url: String, fields: Map<String, String>): JSONObject {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.connectTimeout = 30000
        connection.readTimeout = 60000
        connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        val body = fields.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        return readResponse(connection)
    }

    private fun getJson(url: String): JSONObject {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 20000
        connection.readTimeout = 30000
        return readResponse(connection)
    }

    private fun readResponse(connection: HttpURLConnection): JSONObject {
        try {
            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            require(code in 200..299) { "Meta Graph API HTTP $code: $body" }
            val json = JSONObject(body)
            require(!json.has("error")) { "Meta Graph API error: ${json.optJSONObject("error")}" }
            return json
        } finally {
            connection.disconnect()
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
