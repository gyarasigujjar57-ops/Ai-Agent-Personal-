package com.bharat.jarvis.assistant

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AgentServerApiClientTest {
    @Test
    fun acceptsHttpsServer() {
        AgentServerApiClient("https://agent.example.com", "local-model")
    }

    @Test
    fun acceptsLocalhostHttpForDevelopment() {
        AgentServerApiClient("http://localhost:8080", "local-model")
        AgentServerApiClient("http://127.0.0.1:8080", "local-model")
    }

    @Test
    fun rejectsRemoteHttp() {
        assertRejected("http://agent.example.com")
    }

    @Test
    fun rejectsCredentialsAndUrlParameters() {
        assertRejected("https://user:password@agent.example.com")
        assertRejected("https://agent.example.com?token=secret")
        assertRejected("https://agent.example.com/#fragment")
    }

    @Test
    fun rejectsMalformedOrMissingHost() {
        assertRejected("not-a-url")
        assertRejected("https:///missing-host")
        assertRejected("")
    }

    private fun assertRejected(url: String) {
        try {
            AgentServerApiClient(url, "local-model")
            fail("Expected URL to be rejected: $url")
        } catch (_: IllegalArgumentException) {
            // Expected: unsafe or malformed endpoint rejected before any network call.
        }
    }
}
