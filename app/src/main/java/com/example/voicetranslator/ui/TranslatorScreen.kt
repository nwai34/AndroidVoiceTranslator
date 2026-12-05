package com.example.voicetranslator.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.voicetranslator.model.ActiveSpeaker
import com.example.voicetranslator.model.AppMode
import com.example.voicetranslator.model.LanguageOption
import com.example.voicetranslator.model.SupportedLanguages
import com.example.voicetranslator.model.TranslationMessage
import com.example.voicetranslator.model.TranslatorUiState
import com.example.voicetranslator.viewmodel.TranslatorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslatorScreen(viewModel: TranslatorViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var pendingSpeaker by remember { mutableStateOf<ActiveSpeaker?>(null) }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            pendingSpeaker?.let { viewModel.toggleListening(it) }
        }
        pendingSpeaker = null
    }

    fun onMicPressed(speaker: ActiveSpeaker) {
        if (hasAudioPermission) {
            viewModel.toggleListening(speaker)
        } else {
            pendingSpeaker = speaker
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "即時語音翻譯",
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleAutoSpeak() }) {
                        Icon(
                            imageVector = if (uiState.autoSpeak) {
                                Icons.Default.VolumeUp
                            } else {
                                Icons.Default.VolumeOff
                            },
                            contentDescription = "自動朗讀譯文"
                        )
                    }
                    if (uiState.messages.isNotEmpty()) {
                        IconButton(onClick = { viewModel.clearHistory() }) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "清除紀錄"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // 模式切換：即時翻譯 / 面對面雙向對話
            ModeSelector(
                selectedMode = uiState.mode,
                onSelectMode = { viewModel.setMode(it) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 語言選擇列
            LanguageSelectorBar(
                sourceLanguage = uiState.sourceLanguage,
                targetLanguage = uiState.targetLanguage,
                onSourceSelected = { viewModel.setSourceLanguage(it) },
                onTargetSelected = { viewModel.setTargetLanguage(it) },
                onSwap = { viewModel.swapLanguages() }
            )

            // 翻譯模型下載狀態列
            AnimatedVisibility(visible = uiState.isDownloadingModel) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    uiState.modelStatusMessage?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            // 錯誤提示列
            AnimatedVisibility(visible = uiState.errorMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = uiState.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.dismissError() }) {
                            Text("關閉")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (uiState.mode == AppMode.SINGLE) {
                SingleModeContent(
                    uiState = uiState,
                    onMicClick = { onMicPressed(ActiveSpeaker.SOURCE) },
                    onToggleContinuous = { viewModel.toggleContinuousMode() },
                    onSpeakMessage = { viewModel.speakMessage(it) },
                    onCopyText = { clipboardManager.setText(AnnotatedString(it)) }
                )
            } else {
                ConversationModeContent(
                    uiState = uiState,
                    onSourceMicClick = { onMicPressed(ActiveSpeaker.SOURCE) },
                    onTargetMicClick = { onMicPressed(ActiveSpeaker.TARGET) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeSelector(
    selectedMode: AppMode,
    onSelectMode: (AppMode) -> Unit
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = selectedMode == AppMode.SINGLE,
            onClick = { onSelectMode(AppMode.SINGLE) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
        ) {
            Text("即時翻譯")
        }
        SegmentedButton(
            selected = selectedMode == AppMode.CONVERSATION,
            onClick = { onSelectMode(AppMode.CONVERSATION) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
        ) {
            Text("面對面雙向對話")
        }
    }
}

@Composable
private fun LanguageSelectorBar(
    sourceLanguage: LanguageOption,
    targetLanguage: LanguageOption,
    onSourceSelected: (LanguageOption) -> Unit,
    onTargetSelected: (LanguageOption) -> Unit,
    onSwap: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LanguageDropdownButton(
            selected = sourceLanguage,
            onSelected = onSourceSelected,
            modifier = Modifier.weight(1f)
        )

        IconButton(onClick = onSwap) {
            Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = "互換語言"
            )
        }

        LanguageDropdownButton(
            selected = targetLanguage,
            onSelected = onTargetSelected,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun LanguageDropdownButton(
    selected: LanguageOption,
    onSelected: (LanguageOption) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        FilledTonalButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = selected.displayName,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            SupportedLanguages.all.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(option.displayName, fontWeight = FontWeight.Medium)
                            Text(
                                option.nativeName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun SingleModeContent(
    uiState: TranslatorUiState,
    onMicClick: () -> Unit,
    onToggleContinuous: () -> Unit,
    onSpeakMessage: (TranslationMessage) -> Unit,
    onCopyText: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // 即時語音串流卡片
        AnimatedVisibility(
            visible = uiState.isListening || uiState.livePartialTranscript.isNotBlank()
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.livePartialTranscript.isBlank()) {
                                "正在聆聽（${uiState.sourceLanguage.displayName}）…"
                            } else {
                                "即時辨識中…"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    if (uiState.livePartialTranscript.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = uiState.livePartialTranscript,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    if (uiState.livePartialTranslation.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = uiState.livePartialTranslation,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // 翻譯紀錄列表
        if (uiState.messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "按下下方麥克風開始即時語音翻譯",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(uiState.messages, key = { it.id }) { message ->
                    TranslationHistoryCard(
                        message = message,
                        onSpeak = { onSpeakMessage(message) },
                        onCopy = { onCopyText(message.translatedText) }
                    )
                }
            }
        }

        // 底部控制列（連續聆聽開關 + 麥克風按鈕）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "連續聆聽",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = uiState.continuousMode,
                    onCheckedChange = { onToggleContinuous() }
                )
            }

            MicPulseButton(
                isListening = uiState.isListening && uiState.activeSpeaker == ActiveSpeaker.SOURCE,
                audioLevel = uiState.audioLevel,
                onClick = onMicClick
            )

            Spacer(modifier = Modifier.width(72.dp))
        }
    }
}

@Composable
private fun ConversationModeContent(
    uiState: TranslatorUiState,
    onSourceMicClick: () -> Unit,
    onTargetMicClick: () -> Unit
) {
    val latestMessage = uiState.messages.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 上半部：對方視角（旋轉 180 度，方便面對面閱讀與點擊）
        ConversationHalfCard(
            language = uiState.targetLanguage,
            isListening = uiState.isListening && uiState.activeSpeaker == ActiveSpeaker.TARGET,
            audioLevel = if (uiState.activeSpeaker == ActiveSpeaker.TARGET) uiState.audioLevel else 0f,
            primaryText = when {
                uiState.activeSpeaker == ActiveSpeaker.TARGET && uiState.livePartialTranscript.isNotBlank() ->
                    uiState.livePartialTranscript
                uiState.activeSpeaker == ActiveSpeaker.SOURCE && uiState.livePartialTranslation.isNotBlank() ->
                    uiState.livePartialTranslation
                latestMessage != null ->
                    if (latestMessage.targetLanguage.id == uiState.targetLanguage.id) {
                        latestMessage.translatedText
                    } else {
                        latestMessage.originalText
                    }
                else -> "輕按麥克風以${uiState.targetLanguage.displayName}說話"
            },
            onMicClick = onTargetMicClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .rotate(180f)
        )

        // 下半部：自己視角
        ConversationHalfCard(
            language = uiState.sourceLanguage,
            isListening = uiState.isListening && uiState.activeSpeaker == ActiveSpeaker.SOURCE,
            audioLevel = if (uiState.activeSpeaker == ActiveSpeaker.SOURCE) uiState.audioLevel else 0f,
            primaryText = when {
                uiState.activeSpeaker == ActiveSpeaker.SOURCE && uiState.livePartialTranscript.isNotBlank() ->
                    uiState.livePartialTranscript
                uiState.activeSpeaker == ActiveSpeaker.TARGET && uiState.livePartialTranslation.isNotBlank() ->
                    uiState.livePartialTranslation
                latestMessage != null ->
                    if (latestMessage.sourceLanguage.id == uiState.sourceLanguage.id) {
                        latestMessage.originalText
                    } else {
                        latestMessage.translatedText
                    }
                else -> "輕按麥克風以${uiState.sourceLanguage.displayName}說話"
            },
            onMicClick = onSourceMicClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }
}

@Composable
private fun ConversationHalfCard(
    language: LanguageOption,
    isListening: Boolean,
    audioLevel: Float,
    primaryText: String,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isListening) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = language.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = primaryText,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                MicPulseButton(
                    isListening = isListening,
                    audioLevel = audioLevel,
                    onClick = onMicClick
                )
            }
        }
    }
}

@Composable
private fun TranslationHistoryCard(
    message: TranslationMessage,
    onSpeak: () -> Unit,
    onCopy: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "${message.sourceLanguage.displayName} → ${message.targetLanguage.displayName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message.originalText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message.translatedText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "複製譯文",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onSpeak, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "朗讀譯文",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MicPulseButton(
    isListening: Boolean,
    audioLevel: Float,
    onClick: () -> Unit
) {
    val pulseScale by animateFloatAsState(
        targetValue = if (isListening) 1f + (audioLevel * 0.35f) else 1f,
        label = "micPulseScale"
    )

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(84.dp)) {
        if (isListening) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.22f))
            )
        }

        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (isListening) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            },
            shadowElevation = 4.dp,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = if (isListening) "停止聆聽" else "開始語音翻譯",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}
