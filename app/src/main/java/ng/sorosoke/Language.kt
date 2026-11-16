package ng.sorosoke

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

enum class Language(val tag: String, val nativeName: String, val englishName: String, val ttsLocale: Locale) {
    PIDGIN("pcm", "Naijá Pidgin", "Nigerian Pidgin", Locale("en", "NG")),
    HAUSA("ha", "Hausa", "Hausa", Locale("ha", "NG")),
    YORUBA("yo", "Yorùbá", "Yoruba", Locale("yo", "NG")),
    IGBO("ig", "Igbo", "Igbo", Locale("ig", "NG")),
    ENGLISH("en", "English", "English", Locale("en", "NG"));

    /** Name of the voice the user needs to install, shown in the voice guide. */
    val voiceName: String get() = if (this == PIDGIN || this == ENGLISH) "English" else nativeName

    companion object {
        fun current(): Language {
            val tag = AppCompatDelegate.getApplicationLocales()[0]?.language
                ?: Locale.getDefault().language
            return entries.firstOrNull { it.tag == tag } ?: ENGLISH
        }

        /** Switches the whole app's language. AppCompat recreates the activity and remembers the choice. */
        fun apply(language: Language) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        }
    }
}
