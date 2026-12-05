package com.example.voicetranslator.translation

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

interface TranslationEngine {
    suspend fun ensureModelDownloaded(sourceCode: String, targetCode: String)
    suspend fun translate(text: String, sourceCode: String, targetCode: String): String
    fun close()
}

class MlKitTranslator : TranslationEngine {
    private val mutex = Mutex()
    private val translators = mutableMapOf<Pair<String, String>, Translator>()

    private fun getOrCreateTranslator(sourceCode: String, targetCode: String): Translator {
        val key = sourceCode to targetCode
        return translators.getOrPut(key) {
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(sourceCode)
                .setTargetLanguage(targetCode)
                .build()
            Translation.getClient(options)
        }
    }

    override suspend fun ensureModelDownloaded(sourceCode: String, targetCode: String) {
        if (sourceCode == targetCode) return
        val translator = mutex.withLock { getOrCreateTranslator(sourceCode, targetCode) }
        val conditions = DownloadConditions.Builder().build()
        translator.downloadModelIfNeeded(conditions).await()
    }

    override suspend fun translate(
        text: String,
        sourceCode: String,
        targetCode: String
    ): String {
        val cleanText = text.trim()
        if (cleanText.isEmpty() || sourceCode == targetCode) {
            return cleanText
        }
        val translator = mutex.withLock { getOrCreateTranslator(sourceCode, targetCode) }
        val conditions = DownloadConditions.Builder().build()
        translator.downloadModelIfNeeded(conditions).await()
        return translator.translate(cleanText).await()
    }

    override fun close() {
        translators.values.forEach { translator ->
            try {
                translator.close()
            } catch (_: Exception) {
            }
        }
        translators.clear()
    }
}
