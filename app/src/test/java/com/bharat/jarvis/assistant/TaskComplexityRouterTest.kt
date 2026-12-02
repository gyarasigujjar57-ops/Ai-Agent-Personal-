package com.bharat.jarvis.assistant

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskComplexityRouterTest {
    @Test
    fun ordinaryChatUsesSingleInference() {
        assertFalse(TaskComplexityRouter.requiresTeam("नमस्ते, आज मौसम कैसा है?"))
        assertFalse(TaskComplexityRouter.requiresTeam("What is 12 times 8?"))
    }

    @Test
    fun complexHindiAndEnglishRequestsUseTeam() {
        assertTrue(TaskComplexityRouter.requiresTeam("पूरा प्रोजेक्ट बनाओ और सभी फीचर जोड़ो"))
        assertTrue(TaskComplexityRouter.requiresTeam("Please research and compare these options"))
        assertTrue(TaskComplexityRouter.requiresTeam("मुझे सरकारी फॉर्म भरो और eligibility जाँचो"))
    }

    @Test
    fun blankInputDoesNotUseTeam() {
        assertFalse(TaskComplexityRouter.requiresTeam("   "))
    }

    @Test
    fun longRequestsUseTeam() {
        assertTrue(TaskComplexityRouter.requiresTeam("x".repeat(700)))
    }
}
