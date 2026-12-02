package com.bharat.jarvis.assistant

/**
 * Keep ordinary chat lightweight. The four-worker BOSS workflow is reserved
 * for requests that are clearly multi-step or need independent review.
 *
 * This is a routing heuristic, not an AI capability detector. False negatives
 * can be handled by asking the user to say "deep analysis" or "use all workers".
 */
object TaskComplexityRouter {
    private val taskMarkers = listOf(
        "deep analysis", "use all workers", "multi step", "step by step",
        "research", "compare", "comparison", "audit", "roadmap", "strategy",
        "project", "build", "create an app", "develop", "debug", "integrate",
        "automation", "workflow", "business plan", "video", "publish",
        "youtube", "instagram", "website", "server", "code review",
        "योजना", "तुलना", "विश्लेषण", "रिसर्च", "रिपोर्ट", "प्रोजेक्ट",
        "ऐप बनाओ", "ऐप बनाना", "कोड", "डिबग", "जोड़ो", "इंटीग्रेट",
        "ऑटोमेशन", "वर्कफ़्लो", "वीडियो", "अपलोड", "पोस्ट करो",
        "फॉर्म भरो", "आवेदन", "कई काम", "पूरा सिस्टम", "पूरा प्रोजेक्ट",
        "स्टेप बाय स्टेप", "गहराई से"
    )

    fun requiresTeam(request: String): Boolean {
        val normalized = request.trim().lowercase()
        if (normalized.isBlank()) return false
        return normalized.length >= 700 || taskMarkers.any { marker -> normalized.contains(marker) }
    }
}
