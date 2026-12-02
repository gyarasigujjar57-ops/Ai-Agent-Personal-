package com.bharat.jarvis.assistant

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentOrchestratorTest {
    @Test
    fun retriesWorkerOnceAfterTransientFailure() = runBlocking {
        var firstWorkerCall = true
        val orchestrator = AgentOrchestrator { prompt, _ ->
            if (prompt.startsWith("User request:") && firstWorkerCall) {
                firstWorkerCall = false
                error("temporary model error")
            }
            if (prompt.startsWith("USER GOAL:")) "BOSS final answer" else "worker result"
        }

        val result = orchestrator.run("एक multi-step योजना बनाओ", "", "JARVIS", parallelWorkers = false)

        assertEquals("BOSS final answer", result.answer)
        assertEquals(4, result.workers.size)
        assertTrue(result.workers.all { it.succeeded })
        assertEquals(2, result.workers.first().attempts)
        assertTrue(result.workers.drop(1).all { it.attempts == 1 })
        assertTrue(result.displayText().contains("4/4 worker प्रयासों"))
        assertTrue(result.displayText().contains("2 प्रयास"))
    }

    @Test
    fun marksWorkerFailedAfterTwoEmptyReplies() = runBlocking {
        val orchestrator = AgentOrchestrator { prompt, _ ->
            if (prompt.startsWith("USER GOAL:")) "BOSS reviewed partial reports" else "   "
        }

        val result = orchestrator.run("एक multi-step योजना बनाओ", "", "JARVIS", parallelWorkers = false)

        assertEquals(4, result.workers.count { !it.succeeded })
        assertTrue(result.workers.all { it.attempts == 2 })
        assertTrue(result.displayText().contains("0/4 worker प्रयासों"))
    }
}
