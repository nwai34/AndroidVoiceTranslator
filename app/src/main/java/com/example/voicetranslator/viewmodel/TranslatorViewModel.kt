package com.example.voicetranslator.viewmodel

import android.app.Application
import android.speech.SpeechRecognizer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.voicetranslator.model.ActiveSpeaker
import com.example.voicetranslator.model.AppMode
import com.example.voicetranslator.model.LanguageOption
import com.example.voicetranslator.model.TranslationMessage
import com.example.voicetranslator.model.TranslatorUiState
import com.example.voicetranslator.speech.SpeechRecognizerManager
import com.example.voicetranslator.speech.TextToSpeechManager
import com.example.voicetranslator.translation.MlKitTranslator
import com.example.voicetranslator.translation.TranslationEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TranslatorViewModel(application: Application) : AndroidViewModel(application) {

    private val translationEngine: TranslationEngine = MlKitTranslator()
    private val ttsManager = TextToSpeechManager(application)

    private val _uiState = MutableStateFlow(TranslatorUiState())
    val uiState: StateFlow<TranslatorUiState> = _uiState.asStateFlow()

    private var partialTranslateJob: Job? = null
    private var restartJob: Job? = null

    private val speechManager = SpeechRecognizerManager(
        context = application,
        onReady = {
            _uiState.update { it.copy(isListening = true, errorMessage = null) }
        },
        onRmsChanged = { level ->
            _uiState.update { it.copy(audioLevel = level) }
        },
        onPartialResult = { partialText ->
            handlePartialTranscript(partialText)
        },
        onFinalResult = { finalText ->
            handleFinalTranscript(finalText)
        },
        onError = { errorCode, message ->
            handleSpeechError(errorCode, message)
        }
    )

    init {
        preloadCurrentLanguagePair()
    }

    fun setMode(mode: AppMode) {
        stopListening()
        _uiState.update { it.copy(mode = mode, errorMessage = null) }
    }

    fun setSourceLanguage(language: LanguageOption) {
        stopListening()
        _uiState.update { it.copy(sourceLanguage = language, errorMessage = null) }
        preloadCurrentLanguagePair()
    }

    fun setTargetLanguage(language: LanguageOption) {
        stopListening()
        _uiState.update { it.copy(targetLanguage = language, errorMessage = null) }
        preloadCurrentLanguagePair()
    }

    fun swapLanguages() {
        stopListening()
        _uiState.update { state ->
            state.copy(
                sourceLanguage = state.targetLanguage,
                targetLanguage = state.sourceLanguage,
                errorMessage = null
            )
        }
        preloadCurrentLanguagePair()
    }

    fun toggleAutoSpeak() {
        _uiState.update { it.copy(autoSpeak = !it.autoSpeak) }
        if (!_uiState.value.autoSpeak) {
            ttsManager.stop()
        }
    }

    fun toggleContinuousMode() {
        _uiState.update { it.copy(continuousMode = !it.continuousMode) }
    }

    fun clearHistory() {
        _uiState.update {
            it.copy(
                messages = emptyList(),
                livePartialTranscript = "",
                livePartialTranslation = ""
            )
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun speakMessage(message: TranslationMessage) {
        ttsManager.speak(message.translatedText, message.targetLanguage.ttsLocale)
    }

    fun toggleListening(speaker: ActiveSpeaker = ActiveSpeaker.SOURCE) {
        val current = _uiState.value
        if (current.isListening && current.activeSpeaker == speaker) {
            stopListening()
        } else {
            startListening(speaker)
        }
    }

    fun startListening(speaker: ActiveSpeaker) {
        restartJob?.cancel()
        ttsManager.stop()

        val state = _uiState.value
        val inputLang = if (speaker == ActiveSpeaker.SOURCE) {
            state.sourceLanguage
        } else {
            state.targetLanguage
        }

        _uiState.update {
            it.copy(
                activeSpeaker = speaker,
                isListening = true,
                livePartialTranscript = "",
                livePartialTranslation = "",
                errorMessage = null
            )
        }

        speechManager.startListening(inputLang.speechLocaleTag)
    }

    fun stopListening() {
        restartJob?.cancel()
        partialTranslateJob?.cancel()
        speechManager.cancel()
        _uiState.update {
            it.copy(
                isListening = false,
                activeSpeaker = ActiveSpeaker.NONE,
                audioLevel = 0f,
                livePartialTranscript = "",
                livePartialTranslation = ""
            )
        }
    }

    private fun preloadCurrentLanguagePair() {
        val state = _uiState.value
        val src = state.sourceLanguage
        val dst = state.targetLanguage

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingModel = true,
                    modelStatusMessage = "正在檢查／下載「${src.displayName} ↔ ${dst.displayName}」離線翻譯模型…"
                )
            }
            try {
                translationEngine.ensureModelDownloaded(src.mlKitCode, dst.mlKitCode)
                translationEngine.ensureModelDownloaded(dst.mlKitCode, src.mlKitCode)
                _uiState.update {
                    it.copy(isDownloadingModel = false, modelStatusMessage = null)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDownloadingModel = false,
                        modelStatusMessage = null,
                        errorMessage = "翻譯模型下載失敗：${e.localizedMessage ?: "請確認網絡連線後重試"}"
                    )
                }
            }
        }
    }

    private fun handlePartialTranscript(partialText: String) {
        _uiState.update { it.copy(livePartialTranscript = partialText) }

        partialTranslateJob?.cancel()
        partialTranslateJob = viewModelScope.launch {
            // 輕微節流（180ms），兼顧即時流暢感與效能
            delay(180L)
            val state = _uiState.value
            val (src, dst) = resolveLanguagePair(state)
            try {
                val translated = translationEngine.translate(partialText, src.mlKitCode, dst.mlKitCode)
                _uiState.update { it.copy(livePartialTranslation = translated) }
            } catch (_: Exception) {
                // 即時預覽翻譯失敗時不中斷語音辨識
            }
        }
    }

    private fun handleFinalTranscript(finalText: String) {
        partialTranslateJob?.cancel()
        val state = _uiState.value
        val speaker = state.activeSpeaker
        val (src, dst) = resolveLanguagePair(state)

        if (finalText.isBlank()) {
            maybeRestartListening(speaker)
            return
        }

        viewModelScope.launch {
            try {
                val translated = translationEngine.translate(finalText, src.mlKitCode, dst.mlKitCode)
                val newMessage = TranslationMessage(
                    originalText = finalText,
                    translatedText = translated,
                    sourceLanguage = src,
                    targetLanguage = dst,
                    speaker = speaker
                )

                _uiState.update { current ->
                    current.copy(
                        messages = listOf(newMessage) + current.messages,
                        livePartialTranscript = "",
                        livePartialTranslation = "",
                        errorMessage = null
                    )
                }

                if (_uiState.value.autoSpeak) {
                    ttsManager.speak(translated, dst.ttsLocale)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        errorMessage = "翻譯失敗：${e.localizedMessage ?: "未知錯誤"}",
                        livePartialTranscript = "",
                        livePartialTranslation = ""
                    )
                }
            } finally {
                maybeRestartListening(speaker)
            }
        }
    }

    private fun handleSpeechError(errorCode: Int, message: String) {
        val state = _uiState.value
        val speaker = state.activeSpeaker

        // 連續聆聽模式下，若只是靜音逾時或未偵測到語音，自動重新開始聆聽
        val isRecoverableSilence = errorCode == SpeechRecognizer.ERROR_NO_MATCH ||
            errorCode == SpeechRecognizer.ERROR_SPEECH_TIMEOUT

        if (isRecoverableSilence && state.continuousMode && speaker != ActiveSpeaker.NONE) {
            maybeRestartListening(speaker)
            return
        }

        _uiState.update {
            it.copy(
                isListening = false,
                activeSpeaker = ActiveSpeaker.NONE,
                audioLevel = 0f,
                livePartialTranscript = "",
                livePartialTranslation = "",
                errorMessage = if (isRecoverableSilence) null else message
            )
        }
    }

    private fun maybeRestartListening(speaker: ActiveSpeaker) {
        val state = _uiState.value
        if (state.continuousMode && state.mode == AppMode.SINGLE && speaker != ActiveSpeaker.NONE) {
            restartJob?.cancel()
            restartJob = viewModelScope.launch {
                delay(450L)
                if (_uiState.value.activeSpeaker == speaker) {
                    val inputLang = if (speaker == ActiveSpeaker.SOURCE) {
                        _uiState.value.sourceLanguage
                    } else {
                        _uiState.value.targetLanguage
                    }
                    speechManager.startListening(inputLang.speechLocaleTag)
                }
            }
        } else {
            _uiState.update {
                it.copy(
                    isListening = false,
                    activeSpeaker = ActiveSpeaker.NONE,
                    audioLevel = 0f
                )
            }
        }
    }

    private fun resolveLanguagePair(state: TranslatorUiState): Pair<LanguageOption, LanguageOption> {
        return if (state.activeSpeaker == ActiveSpeaker.TARGET) {
            state.targetLanguage to state.sourceLanguage
        } else {
            state.sourceLanguage to state.targetLanguage
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.destroy()
        ttsManager.shutdown()
        translationEngine.close()
    }
}
