package com.example.voicetranslator.model

import com.google.mlkit.nl.translate.TranslateLanguage
import java.util.Locale

data class LanguageOption(
    val id: String,
    val displayName: String,
    val nativeName: String,
    val speechLocaleTag: String,
    val ttsLocale: Locale,
    val mlKitCode: String
)

object SupportedLanguages {
    val all: List<LanguageOption> = listOf(
        LanguageOption(
            id = "yue-HK",
            displayName = "廣東話 (香港)",
            nativeName = "粵語",
            speechLocaleTag = "yue-Hant-HK",
            ttsLocale = Locale("yue", "HK"),
            mlKitCode = TranslateLanguage.CHINESE
        ),
        LanguageOption(
            id = "zh-TW",
            displayName = "繁體中文",
            nativeName = "繁體中文",
            speechLocaleTag = "zh-TW",
            ttsLocale = Locale.TRADITIONAL_CHINESE,
            mlKitCode = TranslateLanguage.CHINESE
        ),
        LanguageOption(
            id = "zh-CN",
            displayName = "普通話",
            nativeName = "普通话",
            speechLocaleTag = "zh-CN",
            ttsLocale = Locale.SIMPLIFIED_CHINESE,
            mlKitCode = TranslateLanguage.CHINESE
        ),
        LanguageOption(
            id = "en-US",
            displayName = "英語",
            nativeName = "English",
            speechLocaleTag = "en-US",
            ttsLocale = Locale.US,
            mlKitCode = TranslateLanguage.ENGLISH
        ),
        LanguageOption(
            id = "ja-JP",
            displayName = "日語",
            nativeName = "日本語",
            speechLocaleTag = "ja-JP",
            ttsLocale = Locale.JAPANESE,
            mlKitCode = TranslateLanguage.JAPANESE
        ),
        LanguageOption(
            id = "ko-KR",
            displayName = "韓語",
            nativeName = "한국어",
            speechLocaleTag = "ko-KR",
            ttsLocale = Locale.KOREAN,
            mlKitCode = TranslateLanguage.KOREAN
        ),
        LanguageOption(
            id = "fr-FR",
            displayName = "法語",
            nativeName = "Français",
            speechLocaleTag = "fr-FR",
            ttsLocale = Locale.FRENCH,
            mlKitCode = TranslateLanguage.FRENCH
        ),
        LanguageOption(
            id = "es-ES",
            displayName = "西班牙語",
            nativeName = "Español",
            speechLocaleTag = "es-ES",
            ttsLocale = Locale("es", "ES"),
            mlKitCode = TranslateLanguage.SPANISH
        ),
        LanguageOption(
            id = "de-DE",
            displayName = "德語",
            nativeName = "Deutsch",
            speechLocaleTag = "de-DE",
            ttsLocale = Locale.GERMAN,
            mlKitCode = TranslateLanguage.GERMAN
        ),
        LanguageOption(
            id = "th-TH",
            displayName = "泰語",
            nativeName = "ไทย",
            speechLocaleTag = "th-TH",
            ttsLocale = Locale("th", "TH"),
            mlKitCode = TranslateLanguage.THAI
        ),
        LanguageOption(
            id = "vi-VN",
            displayName = "越南語",
            nativeName = "Tiếng Việt",
            speechLocaleTag = "vi-VN",
            ttsLocale = Locale("vi", "VN"),
            mlKitCode = TranslateLanguage.VIETNAMESE
        )
    )

    val defaultSource: LanguageOption = all.first { it.id == "yue-HK" }
    val defaultTarget: LanguageOption = all.first { it.id == "en-US" }
}
