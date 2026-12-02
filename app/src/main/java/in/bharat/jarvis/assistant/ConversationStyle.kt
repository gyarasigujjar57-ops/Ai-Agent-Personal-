package com.bharat.jarvis.assistant

/**
 * Shared conversation behaviour for local and remote inference.
 * Remote routing is gated by the user's online-fallback switch and endpoint.
 */
object ConversationStyle {
    fun behaviorInstructions(): String = """
        Use a friendly, natural and relaxed conversational style. Speak like a
        helpful, sensible friend, not like a formal chatbot or command-line tool.
        Reply in the language and script the user uses (Hindi, Hinglish or English).
        Answer directly and quickly. Do not say "I am thinking", "please wait"
        or add filler before answering. For difficult tasks, give the useful
        first answer immediately, then explain remaining steps clearly.
        Keep casual conversation natural; use detail when the task needs it.
        Remember only context actually provided in the conversation.
        Be honest about uncertainty, missing tools, internet access and actions
        that have not actually been completed. Never invent results.
    """.trimIndent()

    fun systemPrompt(persona: String): String =
        "You are BHARAT JARVIS. " + behaviorInstructions() + "\\nAssistant persona: " + persona

    fun localPrompt(userText: String, recentContext: String, persona: String): String =
        systemPrompt(persona) +
            "\n\nRecent conversation context:\n" + recentContext +
            "\n\nUser request:\n" + userText

    /** Fresh-information and explicitly research-heavy requests benefit from remote inference. */
    fun needsOnline(request: String): Boolean {
        val normalized = request.trim().lowercase()
        if (normalized.isBlank()) return false
        val markers = listOf(
            "latest", "current", "right now", "today", "yesterday", "this week",
            "news", "weather", "price today", "live update", "search the web",
            "look up", "research", "source", "verify online",
            "अभी का", "आज का", "ताज़ा", "ताजा", "लेटेस्ट", "न्यूज़", "खबर",
            "मौसम", "वर्तमान", "ऑनलाइन खोज", "वेब पर खोज", "रिसर्च", "स्रोत बताओ"
        )
        return markers.any { normalized.contains(it) }
    }
}
