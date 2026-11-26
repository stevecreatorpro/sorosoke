# Sorosoke

<img src="assets/sorosoke_logo_512.png" alt="Sorosoke logo" width="120" align="right">

Android weather app that reports the weather in **Nigerian Pidgin, Hausa, Yorùbá, Igbo** and English.
*Weather wey sabi your language.*

## Download

**[⬇️ Download the latest APK](https://github.com/stevecreatorpro/sorosoke/releases/latest/download/Sorosoke.apk)** (most phones) · [Older 32-bit phones](https://github.com/stevecreatorpro/sorosoke/releases/latest/download/Sorosoke-armv7.apk) · [All releases](https://github.com/stevecreatorpro/sorosoke/releases)

🔊 **Built-in Yoruba, Hausa, Igbo and Nigerian Pidgin voices**: "Hear am" reads the forecast aloud offline, with nothing extra to download. See [VOICES.md](VOICES.md).

📱 **Home-screen widget** with a 🔊 button that reads the weather aloud (Settings › ➕ Add widget, or long-press your home screen › Widgets › Sorosoke).

🔔 **Daily weather report** every morning (time is adjustable in ⚙️ Settings). If reports don't arrive, Settings shows what is blocking them and how to fix it on Samsung, Tecno, Infinix, itel, Xiaomi, Oppo and others.

To install on an Android phone (Android 7.0 or newer):
1. Download `Sorosoke.apk` on your phone.
2. Open it. If asked, allow installing apps from your browser or Files app.
3. If Google Play Protect warns about an unknown developer, tap **Install anyway** (the app is not on the Play Store yet).

![Screenshots: Hausa 7-day forecast, town search, Yoruba voice guide, no-results message](assets/screenshots.png)
Design notes and research: [SOROSOKE.md](SOROSOKE.md). Logo: [assets/sorosoke_logo_512.png](assets/sorosoke_logo_512.png).

## Build from source
1. Install [Android Studio](https://developer.android.com/studio) (includes the Android SDK and JDK 17+).
2. *File → Open* this folder and let Gradle sync.
3. Press **Run** to install on a phone or emulator, or build an APK from the command line:

```bash
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`. To build a signed release, create a `keystore.properties` file in the project root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) and run `./gradlew assembleRelease`.

## What's inside
| Feature | Where |
|---|---|
| First-launch language picker, per-app language (AppCompat) | `MainActivity.kt`, `Language.kt`, `res/xml/locales_config.xml` |
| Forecast sentences in 5 languages | `res/values*/strings.xml` (`values-b+pcm` = Pidgin) |
| Weather code → sentence and advice (rain, heat, harmattan) | `Phrases.kt` |
| Open-Meteo forecast + Nigerian town search as you type (no API key) | `data/WeatherApi.kt`, `ui/MainViewModel.kt` |
| Offline cache of the last forecast | `data/WeatherRepository.kt` |
| Built-in offline Yoruba/Hausa/Igbo voices (ONNX Runtime) | `voice/NativeVoice.kt`, `voice/VoiceTokenizer.kt`, `voice/NumberWords.kt`, `assets/voices/` |
| English/Pidgin readout (phone TTS) + voice install guide | `Speaker.kt`, `VoiceHelpDialog` in `ui/Screens.kt` |
| Morning report (inexact alarm, re-armed after reboot/update) | `notify/DailyReport.kt`, `notify/Notifier.kt` |
| Heavy-rain / heat alerts + missed-report backup every 3h | `worker/AlertWorker.kt` |
| Settings: report time, test notification, fix-it checklist, add widget | `ui/SettingsSheet.kt` |
| Resizable home-screen widget (Jetpack Glance) | `widget/WeatherWidget.kt` |
| Widget 🔊 button: short media-playback service that speaks the report | `widget/SpeakService.kt` |
| Yoruba-cap adaptive launcher icon | `res/drawable/ic_launcher_*.xml` |

## Known limitations
- Hausa, Yoruba and Igbo translations need review by native speakers before release.
- The built-in voices are trained on Bible readings, so they sound formal. The number words (`voice/NumberWords.kt`) should be checked by native speakers.
- No NiMet/NIHSA official warnings yet (they publish no public API).

## Tests
```bash
./gradlew testDebugUnitTest
```
Covers weather parsing (including a real response), app launch, the Hausa layout on a small phone with large text, the search dropdown, and the voice guide in every language.

## License

App code: [MIT](LICENSE). Weather data by [Open-Meteo.com](https://open-meteo.com) (CC BY 4.0).
Yoruba, Hausa and Igbo voices (`app/src/main/assets/voices/`): **CC BY-SA 4.0**, converted from
[multilingual-tts VITS Open Bible](https://huggingface.co/multilingual-tts) models.
Nigerian Pidgin voice (`pcm.onnx`): **CC BY-NC 4.0 (non-commercial)**, converted from
[facebook/mms-tts-pcm](https://huggingface.co/facebook/mms-tts-pcm). See [VOICES.md](VOICES.md).
