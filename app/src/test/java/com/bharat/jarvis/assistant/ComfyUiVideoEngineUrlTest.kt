package com.bharat.jarvis.assistant

import android.content.Context
import org.junit.Assert.fail
import org.junit.Test
import org.mockito.Mockito.mock

class ComfyUiVideoEngineUrlTest {
    private val context = mock(Context::class.java)

    @Test
    fun rejectsRemoteHttpAndMalformedUrlsBeforeNetworkUse() {
        assertRejected("http://example.com")
        assertRejected("not-a-url")
        assertRejected("https:///missing-host")
        assertRejected("https://user:pass@example.com")
        assertRejected("https://example.com?token=secret")
        assertRejected("https://example.com/#fragment")
    }

    @Test
    fun acceptsHttpsAndLocalDevelopmentUrls() {
        // URL checks happen before the workflow request.
        assertAccepted("https://comfy.example.com")
        assertAccepted("http://127.0.0.1:8188")
        assertAccepted("http://10.0.2.2:8188")
    }

    private fun assertRejected(url: String) {
        try {
            kotlinx.coroutines.runBlocking {
                ComfyUiVideoEngine(context, url).generateVideo("{}")
            }
            fail("Expected URL to be rejected: $url")
        } catch (_: IllegalArgumentException) {
            // Expected: no request is sent for unsafe URLs.
        }
    }

    private fun assertAccepted(url: String) {
        try {
            kotlinx.coroutines.runBlocking {
                ComfyUiVideoEngine(context, url).generateVideo("{}")
            }
        } catch (error: Exception) {
            // A network/JSON failure after validation is expected in unit tests.
            if (error is IllegalArgumentException && error.message?.contains("HTTPS") == true) {
                fail("Valid URL rejected: $url")
            }
        }
    }
}
