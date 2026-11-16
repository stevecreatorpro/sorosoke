package ng.sorosoke

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Reads the forecast aloud with the phone's text-to-speech engine.
 * Many phones have no Hausa, Yoruba or Igbo voice; then the UI shows a guide to install one.
 */
class Speaker(context: Context) {

    enum class Result { SPOKEN, NOT_READY, NO_ENGINE, MISSING_VOICE }

    private var status: Int? = null // null = still starting
    private val tts = TextToSpeech(context.applicationContext) { status = it }

    fun speak(text: String, language: Language): Result {
        when (status) {
            null -> return Result.NOT_READY
            TextToSpeech.SUCCESS -> Unit
            else -> return Result.NO_ENGINE
        }
        if (tts.engines.isEmpty()) return Result.NO_ENGINE
        // Pidgin is read with an English voice, so try Nigerian English first, then any English.
        val candidates = when (language) {
            Language.PIDGIN, Language.ENGLISH -> listOf(Locale("en", "NG"), Locale.UK, Locale.US, Locale.ENGLISH)
            else -> listOf(language.ttsLocale, Locale(language.tag))
        }
        val locale = candidates.firstOrNull {
            val r = tts.isLanguageAvailable(it)
            r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
        } ?: return Result.MISSING_VOICE
        tts.language = locale
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "sorosoke")
        return Result.SPOKEN
    }

    fun shutdown() = tts.shutdown()
}
