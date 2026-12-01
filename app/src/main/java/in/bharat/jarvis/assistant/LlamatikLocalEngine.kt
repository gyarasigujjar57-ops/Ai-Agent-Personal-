package com.bharat.jarvis.assistant

import com.llamatik.core.platform.LlamaBridge

/**
 * On-device inference adapter backed by Llamatik/llama.cpp.
 * A compatible GGUF model must be supplied by the user or model manager.
 * Call loadModel() and generate() from a background dispatcher.
 */
class LlamatikLocalEngine {

    @Volatile
    private var modelLoaded: Boolean = false

    @Synchronized
    fun loadModel(absoluteModelPath: String): Boolean {
        require(absoluteModelPath.isNotBlank()) { "Model path is empty." }
        LlamaBridge.updateGenerateParams(
            temperature = 0.7f,
            maxTokens = 512,
            topP = 0.9f,
            topK = 40,
            repeatPenalty = 1.1f,
            contextLength = 2048,
            batchSize = 512,
            numThreads = 4,
            useMmap = true,
            flashAttention = false,
            gpuLayers = 0
        )
        modelLoaded = LlamaBridge.initGenerateModel(absoluteModelPath)
        return modelLoaded
    }

    fun isReady(): Boolean = modelLoaded

    @Synchronized
    fun generate(prompt: String): String {
        check(modelLoaded) { "पहले एक compatible GGUF मॉडल लोड करें।" }
        require(prompt.isNotBlank()) { "Prompt is empty." }
        return LlamaBridge.generate(prompt)
    }

    @Synchronized
    fun close() {
        if (modelLoaded) {
            LlamaBridge.shutdown()
            modelLoaded = false
        }
    }
}
