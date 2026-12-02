package com.bharat.jarvis.assistant

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentOrchestratorTest {
    @Test
    fun retriesWorkerOnceAfterTransientFailure() = runBlocking {
        var workerCalls = 0
        val orchestrator = AgentOrchestrator { prompt, _ ->
            if (prompt.contains("FOUR WORKER REPORTS:")) {
                "BOSS final answer"
            } else {
                workerCalls += 1
                if (workerCalls == 1) error("temporary model error")
                "worker result"
            }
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
    fun preservesWorkerResultsWhenBossSynthesisThrows() = runBlocking {
        val orchestrator = AgentOrchestrator { prompt, _ ->
            if (prompt.contains("FOUR WORKER REPORTS:")) error("boss unavailable")
            "worker result"
        }

        val result = orchestrator.run("एक multi-step योजना बनाओ", "", "JARVIS", parallelWorkers = false)

        assertTrue(result.workers.all { it.succeeded })
        assertTrue(result.answer.contains("BOSS synthesis असफल रहा"))
        assertTrue(result.answer.contains("ARYA: worker result"))
        assertTrue(result.answer.contains("LEKH: worker result"))
    }

    @Test
    fun marksWorkerFailedAfterTwoEmptyReplies() = runBlocking {
        val orchestrator = AgentOrchestrator { prompt, _ ->
            if (prompt.contains("FOUR WORKER REPORTS:")) "BOSS reviewed partial reports" else "   "
        }

        val result = orchestrator.run("एक multi-step योजना बनाओ", "", "JARVIS", parallelWorkers = false)

        assertEquals(4, result.workers.count { !it.succeeded })
        assertTrue(result.workers.all { it.attempts == 2 })
        assertTrue(result.displayText().contains("0/4 worker प्रयासों"))
    }
}
