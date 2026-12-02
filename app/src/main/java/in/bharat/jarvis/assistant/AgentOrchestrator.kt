package com.bharat.jarvis.assistant

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

data class AgentWorkerReport(val agent: String, val assignment: String, val result: String)

data class AgentOrchestrationResult(
    val answer: String,
    val coordinator: String,
    val workers: List<AgentWorkerReport>,
    val executionMode: String
) {
    fun displayText(): String = answer + "\n\n" +
        "BOSS ने काम बाँटा: " + workers.joinToString { "${it.agent} — ${it.assignment}" } +
        " (" + executionMode + ")"
}

class AgentOrchestrator(
    private val invokeModel: suspend (prompt: String, systemPrompt: String) -> String
) {
    private data class Worker(val name: String, val keywords: List<String>, val assignment: String)

    private val workers = listOf(
        Worker("ARYA", listOf("research", "जानकारी", "तथ्य", "खोज", "compare", "तुलना"), "तथ्य और जानकारी जाँचो"),
        Worker("VEER", listOf("device", "फोन", "android", "app", "खोल", "control", "तकनीकी", "code"), "तकनीकी और डिवाइस-कदम जाँचो"),
        Worker("TARA", listOf("plan", "योजना", "कैसे", "steps", "समाधान", "strategy", "बनाओ"), "योजना और काम के चरण बनाओ"),
        Worker("LEKH", listOf("लिख", "draft", "email", "message", "content", "script", "लेख"), "लेखन और स्पष्ट प्रस्तुति तैयार करो"),
        Worker("KAVACH", listOf("safe", "सुरक्षा", "privacy", "permission", "खतरा", "verify", "कानून", "सही"), "सुरक्षा, अनुमति और जोखिम जाँचो")
    )

    suspend fun run(userRequest: String, sharedMemory: String, persona: String, parallelWorkers: Boolean): AgentOrchestrationResult {
        require(userRequest.isNotBlank()) { "खाली अनुरोध को एजेंट नहीं सौंप सकते।" }
        val normalized = userRequest.lowercase()
        val ranked = workers.map { worker -> worker to worker.keywords.count { normalized.contains(it.lowercase()) } }
            .sortedByDescending { it.second }
        val selected = ranked.filter { it.second > 0 }.take(3).map { it.first }
            .ifEmpty { listOf(workers[0], workers[2]) }
        val memory = sharedMemory.takeLast(6000)
        val reports = if (parallelWorkers) {
            coroutineScope {
                selected.map { worker -> async { executeWorker(worker, userRequest, memory, persona) } }.awaitAll()
            }
        } else {
            selected.map { worker -> executeWorker(worker, userRequest, memory, persona) }
        }
        val workerNotes = reports.joinToString("\n\n") {
            "${it.agent} (${it.assignment}):\n${it.result}"
        }
        val bossSystem = """
            You are BOSS, coordinator of a personal AI assistant.
            Merge worker reports into one accurate Hindi/Hinglish answer.
            Resolve contradictions, state uncertainty, and never claim an external action happened
            unless a connected tool confirms it. Ask before sending, posting, paying, deleting,
            or submitting anything. Do not invent research or tool execution.
            Workers are independent task contexts using the same configured model runtime,
            not separate foundation models. Assistant persona: $persona
        """.trimIndent()
        val finalAnswer = invokeModel(
            "User request:\n$userRequest\n\nShared conversation memory:\n$memory\n\nWorker reports:\n$workerNotes\n\nGive the final answer.",
            bossSystem
        )
        return AgentOrchestrationResult(finalAnswer, "BOSS", reports, if (parallelWorkers) "parallel" else "sequential-offline")
    }

    private suspend fun executeWorker(worker: Worker, request: String, memory: String, persona: String): AgentWorkerReport {
        val system = """
            You are ${worker.name}, an independent worker agent.
            Current assignment: ${worker.assignment}.
            Work only on your assigned angle. Return concise findings, practical next steps,
            and explicit unknowns. Do not claim to have used tools or changed the phone.
            Do not assist unauthorized account access or covert monitoring.
            External actions require the user's confirmation. Assistant persona: $persona
        """.trimIndent()
        val prompt = "User request:\n$request\n\nShared memory (read-only):\n$memory\n\nComplete your assignment."
        return AgentWorkerReport(worker.name, worker.assignment, invokeModel(prompt, system))
    }
}
