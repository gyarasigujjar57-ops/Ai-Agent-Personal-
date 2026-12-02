package com.bharat.jarvis.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class ComfyUiVideoEngineUrlTest {
    @Test
    fun acceptsHttpsAndLocalDevelopmentUrls() {
        assertEquals("https", validateComfyUiServerUrl("https://comfy.example.com").scheme)
        assertEquals("http", validateComfyUiServerUrl("http://127.0.0.1:8188").scheme)
        assertEquals("10.0.2.2", validateComfyUiServerUrl("http://10.0.2.2:8188").host)
    }

    @Test
    fun rejectsRemoteHttpAndMalformedUrls() {
        assertRejected("http://example.com")
        assertRejected("not-a-url")
        assertRejected("https:///missing-host")
        assertRejected("")
    }

    @Test
    fun rejectsCredentialsAndUrlParameters() {
        assertRejected("https://user:pass@example.com")
        assertRejected("https://example.com?token=secret")
        assertRejected("https://example.com/#fragment")
    }

    private fun assertRejected(url: String) {
        try {
            validateComfyUiServerUrl(url)
            fail("Expected URL to be rejected: $url")
        } catch (_: IllegalArgumentException) {
            // Expected: validation rejects it before any network request.
        }
    }
}
