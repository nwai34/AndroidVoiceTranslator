# Android 即時語音翻譯 App（Kotlin + Jetpack Compose）

這是一個完整的 Android Studio 專案，採用 **Kotlin + Jetpack Compose (Material 3)** 開發，結合 Android 原生語音辨識（`SpeechRecognizer`）、**Google ML Kit 裝置端翻譯**（無需 API Key，首次下載語言包後可離線翻譯）及語音朗讀（`TextToSpeech`）。

## 主要功能

- **即時串流語音辨識與翻譯**：說話期間即時顯示部分辨識文字與翻譯預覽（`EXTRA_PARTIAL_RESULTS`）。
- **兩種使用模式**：
  - **即時翻譯模式**：支援連續聆聽開關、自動朗讀譯文、翻譯紀錄複製與重播。
  - **面對面雙向對話模式**：上半部畫面旋轉 180°，雙方可面對面輪流按麥克風對話。
- **多語言支援**：內建廣東話（香港 `yue-Hant-HK`）、繁體中文、普通話、英語、日語、韓語、法語、西班牙語、德語、泰語、越南語。
- **零 API Key 起步**：透過 Google ML Kit Translate 在手機本機完成翻譯；程式碼已抽離 `TranslationEngine` 介面，日後可輕鬆替換為 Gemini API 或 Google Cloud Translation API（特別適合需要更地道口語廣東話翻譯時擴充）。

## 如何在 Android Studio 開啟及安裝到手機

1. 解壓縮 `AndroidVoiceTranslator.zip`。
2. 開啟 **Android Studio**（建議 Ladybug 2024.2 或以上版本），選擇 **Open** 並選取解壓後的 `AndroidVoiceTranslator` 資料夾。
3. 等待 Gradle 自動同步（需保持網絡連線以下載依賴套件）。
4. 使用 USB 連接已開啟「USB 偵錯」的 Android 手機（Android 8.0 / API 26 或以上），按 **Run ▶** 即可編譯並安裝。
5. 首次開啟 App 時：
   - 允許「麥克風錄音」權限。
   - 保持網絡連線，讓 ML Kit 自動下載所選語言對的離線翻譯模型（每個語言約 30MB，下載完成後即可離線翻譯）。

## 專案結構

```text
AndroidVoiceTranslator/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/values/{strings.xml, themes.xml}
        └── java/com/example/voicetranslator/
            ├── MainActivity.kt
            ├── model/
            │   ├── LanguageOption.kt
            │   └── TranslationModels.kt
            ├── speech/
            │   ├── SpeechRecognizerManager.kt
            │   └── TextToSpeechManager.kt
            ├── translation/
            │   └── MlKitTranslator.kt
            ├── viewmodel/
            │   └── TranslatorViewModel.kt
            └── ui/
                ├── TranslatorScreen.kt
                └── theme/Theme.kt
```

## 常見問題排查

- **語音辨識無反應**：請確認手機已安裝並啟用 Google App（系統預設 `RecognitionService`），且 `AndroidManifest.xml` 中的 `<queries>` 未被移除。
- **粵語朗讀沒有聲音**：部分 Android 手機未預載粵語 TTS 語音包，可到手機「設定 → 系統 → 語言與輸入 → 文字轉語音輸出」下載廣東話語音包；若未安裝，App 會自動回退至繁體中文朗讀。
