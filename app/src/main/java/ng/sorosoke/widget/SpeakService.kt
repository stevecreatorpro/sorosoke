package ng.sorosoke.widget

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import ng.sorosoke.Language
import ng.sorosoke.Phrases
import ng.sorosoke.R
import ng.sorosoke.data.WeatherRepository
import ng.sorosoke.notify.Notifier
import ng.sorosoke.voice.NativeVoice
import java.util.Locale

/**
 * Reads the saved forecast aloud when the widget's 🔊 button is tapped.
 * Runs as a short media-playback foreground service (widget taps may start one from the
 * background), then stops itself. Tapping 🔊 again while it talks stops it.
 */
class SpeakService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private var voice: NativeVoice? = null
    private var tts: TextToSpeech? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startInForeground()
        if (job?.isActive == true) { // second tap = stop
            stopSpeaking(); return START_NOT_STICKY
        }
        job = scope.launch {
            try {
                speakForecast()
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.e("Sorosoke", "Widget speech failed", e)
            } finally {
                stopSpeaking()
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun speakForecast() {
        val forecast = WeatherRepository(this).cached() ?: return
        val lang = Language.current()
        val text = Phrases.spokenSummary(Notifier.localized(this), forecast)
        if (NativeVoice.supports(lang.tag)) {
            val v = NativeVoice(this).also { voice = it }
            v.speak(lang.tag, text)
        } else {
            speakWithPhoneVoice(text)
        }
    }

    /** English: use the phone's text-to-speech voice and wait until it finishes. */
    private suspend fun speakWithPhoneVoice(text: String) {
        val ready = CompletableDeferred<Boolean>()
        val done = CompletableDeferred<Unit>()
        val t = TextToSpeech(this) { ready.complete(it == TextToSpeech.SUCCESS) }.also { tts = it }
        if (withTimeoutOrNull(5_000) { ready.await() } != true) return
        t.language = Locale("en", "NG").takeIf { t.isLanguageAvailable(it) >= TextToSpeech.LANG_AVAILABLE } ?: Locale.UK
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { done.complete(Unit) }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) { done.complete(Unit) }
        })
        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "widget")
        withTimeoutOrNull(60_000) { done.await() }
    }

    private fun startInForeground() {
        val ch = "speech"
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(ch, Notifier.localized(this).getString(R.string.hear_am), NotificationManager.IMPORTANCE_LOW)
            )
        }
        val n = NotificationCompat.Builder(this, ch)
            .setSmallIcon(R.drawable.ic_stat_cap)
            .setContentTitle(Notifier.localized(this).getString(R.string.app_name))
            .setContentText("🔊 " + Notifier.localized(this).getString(R.string.hear_am))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        ServiceCompat.startForeground(this, 4242, n, type)
    }

    private fun stopSpeaking() {
        job?.cancel()
        voice?.close(); voice = null
        tts?.let { it.stop(); it.shutdown() }; tts = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        voice?.close()
        tts?.shutdown()
        super.onDestroy()
    }
}
