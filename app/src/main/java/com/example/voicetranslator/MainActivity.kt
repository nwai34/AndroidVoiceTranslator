package com.example.voicetranslator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.voicetranslator.ui.TranslatorScreen
import com.example.voicetranslator.ui.theme.VoiceTranslatorTheme
import com.example.voicetranslator.viewmodel.TranslatorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VoiceTranslatorTheme {
                val translatorViewModel: TranslatorViewModel = viewModel()
                TranslatorScreen(viewModel = translatorViewModel)
            }
        }
    }
}
