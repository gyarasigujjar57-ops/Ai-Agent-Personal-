package com.bharat.jarvis.assistant

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

data class AgentWorkerReport(
    val agent: String,
    val assignment: String,
    val result: String,
    val attempts: Int,
    val succeeded: Boolean
)

data class AgentOrchestrationResult(
    val answer: String,
    val coordinator: String,
    val workers: List<AgentWorkerReport>,
    val executionMode: String
) {
    fun displayText(): String {
        val successful = workers.count { it.succeeded }
        return answer + "\n\n" +
            "BOSS रिपोर्ट: ${successful}/4 worker प्रयासों से जवाब मिला।\n" +
            workers.joinToString("\n") { report ->
                val state = if (report.succeeded) "सफल" else "असफल"
                "${report.agent} ($state, ${report.attempts} प्रयास): ${report.assignment}"
            } +
            "\nMode: " + executionMode +
            "\nपारदर्शिता: चारों worker calls इसी configured AI model का उपयोग करते हैं; ये अलग-अलग स्वतंत्र AI models नहीं हैं।"
    }
}

/**
 * BOSS owns planning, delegation, quality review and final synthesis.
 * ARYA, VEER, TARA and LEKH are general-purpose workers, not fixed-role bots.
 * Their perspective changes per request; any worker may handle any kind of task.
 */
class AgentOrchestrator(
    private val invokeModel: suspend (prompt: String, systemPrompt: String) -> String
) {
    private data class Worker(val name: String)

    private val workers = listOf(
        Worker("ARYA"),
        Worker("VEER"),
        Worker("TARA"),
        Worker("LEKH")
    )

    suspend fun run(
        userRequest: String,
        sharedMemory: String,
        persona: String,
        parallelWorkers: Boolean
    ): AgentOrchestrationResult {
        require(userRequest.isNotBlank()) { "खाली अनुरोध को एजेंट नहीं सौंप सकते।" }
        val memory = sharedMemory.takeLast(6000)

        // BOSS dynamically frames the same user goal from four complementary angles.
        val assignments = listOf(
            "पूरे अनुरोध को हल करो। सबसे उपयोगी समाधान और जरूरी काम निकालो।",
            "उसी अनुरोध को स्वतंत्र रूप से पूरा करने का तरीका दो; किसी भी domain तक सीमित मत रहो।",
            "समाधान को आगे बढ़ाओ: छूटे हुए हिस्से, dependencies और practical details पहचानो।",
            "स्वतंत्र जाँच करो: गलत धारणाएँ, जोखिम, अधूरे चरण और बेहतर विकल्प बताओ।"
        )

        val reports = if (parallelWorkers) {
            coroutineScope {
                workers.mapIndexed { index, worker ->
                    async { executeWorker(worker, assignments[index], userRequest, memory, persona) }
                }.awaitAll()
            }
        } else {
            workers.mapIndexed { index, worker ->
                executeWorker(worker, assignments[index], userRequest, memory, persona)
            }
        }

        val workerNotes = reports.joinToString("\n\n") {
            "${it.agent} — ${it.assignment}\n${it.result}"
        }
        val bossSystem = """
            You are BOSS, the supervisor and final decision-maker of a personal AI agent.
            You are responsible for monitoring all four general-purpose workers.
            They are not tied to fixed job categories; any worker can solve any user task.
            Compare all reports, detect errors, contradictions, unsupported claims and missing steps.
            If reports disagree, prefer verifiable facts and clearly state uncertainty.
            Do not say a task was completed unless a connected tool confirms it.
            For external actions such as posting, sending, purchases, payments, deletion or submission,
            prepare the action and request the user's explicit final confirmation.
            Do not claim tools, internet research, phone control or media generation that did not run.
            Give one complete practical answer in the user's language.\n            ${ConversationStyle.behaviorInstructions()}\n            Assistant persona: $persona
        """.trimIndent()

        val bossPrompt = """
            USER GOAL:
            $userRequest

            SHARED CONVERSATION MEMORY:
            $memory

            FOUR WORKER REPORTS:
            $workerNotes

            BOSS SUPERVISION CHECKLIST:
            1. Check every report for factual or logical mistakes.
            2. Identify missing tasks and dependencies.
            3. Resolve contradictions; do not hide uncertainty.
            4. Combine useful work into one complete result.
            5. Clearly distinguish completed actions from proposed actions.
        """.trimIndent()
        val finalAnswer = try {
            invokeModel(bossPrompt, bossSystem).trim().ifBlank {
                buildWorkerFallback(reports, "BOSS को खाली जवाब मिला")
            }
        } catch (error: Exception) {
            buildWorkerFallback(
                reports,
                "BOSS synthesis असफल रहा: ${error.message?.take(300) ?: "अज्ञात त्रुटि"}"
            )
        }

        return AgentOrchestrationResult(
            answer = finalAnswer,
            coordinator = "BOSS",
            workers = reports,
            executionMode = if (parallelWorkers) "parallel-online" else "sequential-offline"
        )
    }

    private fun buildWorkerFallback(
        reports: List<AgentWorkerReport>,
        reason: String
    ): String {
        val successful = reports.filter { it.succeeded }
        return buildString {
            append("BOSS समीक्षा पूरी नहीं हो सकी। ")
            append(reason)
            append(". उपलब्ध worker परिणाम नीचे हैं; इन्हें अंतिम सत्यापित निष्कर्ष न मानें।\n\n")
            if (successful.isEmpty()) {
                append("कोई worker सफल परिणाम नहीं दे पाया।")
            } else {
                successful.forEach { report ->
                    append(report.agent)
                    append(": ")
                    append(report.result)
                    append("\n\n")
                }
            }
            val failed = reports.filterNot { it.succeeded }
            if (failed.isNotEmpty()) {
                append("असफल workers: ")
                append(failed.joinToString { it.agent })
            }
        }
    }

    private suspend fun executeWorker(
        worker: Worker,
        assignment: String,
        request: String,
        memory: String,
        persona: String
    ): AgentWorkerReport {
        val system = """
            You are ${worker.name}, a general-purpose worker in a personal AI agent.
            You are NOT restricted to a fixed specialty. You may research, plan, write,
            code, analyze, organize or help with any task the user requests.
            Your current perspective for this task: $assignment
            Work on the complete user goal from that perspective. Be accurate and practical.
            State unknowns. Never pretend to have used a tool or changed a device/account.
            Do not help with unauthorized access or covert monitoring.
            External actions require explicit user confirmation.\n            ${ConversationStyle.behaviorInstructions()}\n            Persona: $persona
        """.trimIndent()
        val prompt = "User request:\n$request\n\nShared memory:\n$memory\n\nYour task:\n$assignment"
        var lastError = "खाली जवाब मिला।"
        repeat(2) { attempt ->
            try {
                val retryNote = if (attempt == 0) "" else
                    "\n\nयह दूसरा और अंतिम प्रयास है। पहले प्रयास में उपयोगी जवाब नहीं मिला। अब संक्षिप्त, पूरा और ठोस जवाब दें; अनुमान को तथ्य न बताएं।"
                val result = invokeModel(prompt + retryNote, system).trim()
                if (result.isNotBlank()) {
                    return AgentWorkerReport(worker.name, assignment, result, attempt + 1, true)
                }
                lastError = "मॉडल ने खाली जवाब दिया।"
            } catch (error: Exception) {
                lastError = error.message?.take(500)?.ifBlank { "अज्ञात त्रुटि" } ?: "अज्ञात त्रुटि"
            }
        }
        return AgentWorkerReport(
            worker.name,
            assignment,
            "इस worker का प्रयास पूरा नहीं हुआ: $lastError",
            attempts = 2,
            succeeded = false
        )
    }
}
