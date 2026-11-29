package com.tva.assistant.core.llama

import android.util.Log
import com.tva.assistant.core.intent.SemanticIntentParser

object LlamaBridge {
    private const val TAG = "TVA_LlamaBridge"
    private var isNativeLoaded = false

    init {
        try {
            System.loadLibrary("llama-bridge")
            isNativeLoaded = true
        } catch (e: UnsatisfiedLinkError) {
            Log.w(TAG, "Native llama-bridge not yet compiled; running in simulation fallback mode", e)
            isNativeLoaded = false
        }
    }

    private external fun nativeLoadModel(modelPath: String, nThreads: Int, nCtx: Int): Boolean
    private external fun nativeGenerateIntentJSON(prompt: String, grammar: String): String
    private external fun nativeUnloadModel()

    fun loadModel(modelPath: String, nThreads: Int = 4, nCtx: Int = 1024): Boolean {
        return if (isNativeLoaded) {
            nativeLoadModel(modelPath, nThreads, nCtx)
        } else {
            true
        }
    }

    fun parseIntent(prompt: String, grammar: String = ""): String {
        return if (isNativeLoaded) {
            nativeGenerateIntentJSON(prompt, grammar)
        } else {
            // Generalized semantic resolution simulating GBNF constrained generation
            val parsed = SemanticIntentParser.parse(prompt)
            val escapedSummary = parsed.actionSummary.replace("\"", "\\\"")
            val paramsJson = parsed.parameters.entries.joinToString(",") { "\"${it.key}\": \"${it.value.replace("\"", "\\\"")}\"" }
            """
            {
              "packageName": "${parsed.packageName}",
              "intent": "${parsed.intent}",
              "actionSummary": "$escapedSummary",
              "parameters": { $paramsJson },
              "requiresConfirmation": ${parsed.requiresConfirmation},
              "confidence": ${parsed.confidence}
            }
            """.trimIndent()
        }
    }

    fun unloadModel() {
        if (isNativeLoaded) {
            nativeUnloadModel()
        }
    }
}
