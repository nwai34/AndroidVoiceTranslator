package com.example.voicetranslator.model

import java.util.UUID

enum class AppMode {
    SINGLE,         // 單向即時語音翻譯
    CONVERSATION    // 面對面雙向對話模式
}

enum class ActiveSpeaker {
    NONE,
    SOURCE,         // 下方說話者（來源語言 -> 目標語言）
    TARGET          // 上方說話者（目標語言 -> 來源語言）
}

data class TranslationMessage(
    val id: String = UUID.randomUUID().toString(),
    val originalText: String,
    val translatedText: String,
    val sourceLanguage: LanguageOption,
    val targetLanguage: LanguageOption,
    val speaker: ActiveSpeaker,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class TranslatorUiState(
    val mode: AppMode = AppMode.SINGLE,
    val sourceLanguage: LanguageOption = SupportedLanguages.defaultSource,
    val targetLanguage: LanguageOption = SupportedLanguages.defaultTarget,
    val activeSpeaker: ActiveSpeaker = ActiveSpeaker.NONE,
    val isListening: Boolean = false,
    val audioLevel: Float = 0f,
    val livePartialTranscript: String = "",
    val livePartialTranslation: String = "",
    val isDownloadingModel: Boolean = false,
    val modelStatusMessage: String? = null,
    val autoSpeak: Boolean = true,
    val continuousMode: Boolean = true,
    val errorMessage: String? = null,
    val messages: List<TranslationMessage> = emptyList()
)
