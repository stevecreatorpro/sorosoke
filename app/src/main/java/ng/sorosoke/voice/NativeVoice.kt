package ng.sorosoke.voice

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.nio.FloatBuffer
import java.nio.LongBuffer

/**
 * Offline Yoruba, Hausa, Igbo and Nigerian Pidgin voices that ship inside the app (the .onnx files in assets/voices),
 * so they work on every phone without downloading anything.
 *
 * Voices: Yoruba/Hausa/Igbo are "VITS Open Bible" models by multilingual-tts (CC BY-SA 4.0);
 * Pidgin is Meta MMS-TTS "mms-tts-pcm" (CC BY-NC 4.0, non-commercial). All converted to ONNX
 * and quantized to int8 for Sorosoke.
 */
class NativeVoice(context: Context) {
    private val app = context.applicationContext
    // Created on first use, so the native library only loads when someone taps "Hear am".
    private val env by lazy { OrtEnvironment.getEnvironment() }
    private var loaded: Loaded? = null
    private var track: AudioTrack? = null

    private class Loaded(
        val lang: String,
        val session: OrtSession,
        val tokenizer: VoiceTokenizer,
        val sampleRate: Int,
        val scales: FloatArray,
    )

    companion object {
        val LANGUAGES = setOf("yo", "ha", "ig", "pcm")
        fun supports(lang: String) = lang in LANGUAGES
    }

    private fun load(lang: String): Loaded {
        loaded?.let { if (it.lang == lang) return it; it.session.close() }
        val cfg = JSONObject(app.assets.open("voices/$lang.json").bufferedReader().use { it.readText() })
        val vocabJson = cfg.getJSONArray("vocab")
        val vocab = (0 until vocabJson.length()).map { vocabJson.getString(it) }
        val blank = if (cfg.optBoolean("add_blank", true)) cfg.getInt("blank_id") else null
        val bytes = app.assets.open("voices/$lang.onnx").use { it.readBytes() }
        val threads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
        val opts = OrtSession.SessionOptions().apply { setIntraOpNumThreads(threads) }
        return Loaded(
            lang,
            env.createSession(bytes, opts),
            VoiceTokenizer(vocab, blank),
            cfg.getInt("sample_rate"),
            floatArrayOf(
                cfg.optDouble("noise_scale", 0.667).toFloat(),
                cfg.optDouble("length_scale", 1.0).toFloat(),
                cfg.optDouble("noise_scale_dp", 0.8).toFloat(),
            ),
        ).also { loaded = it }
    }

    /** Text the voice will actually read: numbers spelled out, split into sentences. */
    private fun sentences(lang: String, text: String): List<String> =
        NumberWords.spellAll(lang, text).split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() }

    private fun synthOne(voice: Loaded, sentence: String): FloatArray {
        val ids = voice.tokenizer.encode(sentence)
        if (ids.size < 3) return FloatArray(0)
        OnnxTensor.createTensor(env, LongBuffer.wrap(ids), longArrayOf(1, ids.size.toLong())).use { input ->
            OnnxTensor.createTensor(env, LongBuffer.wrap(longArrayOf(ids.size.toLong())), longArrayOf(1)).use { lengths ->
                OnnxTensor.createTensor(env, FloatBuffer.wrap(voice.scales), longArrayOf(3)).use { scales ->
                    voice.session.run(mapOf("input" to input, "input_lengths" to lengths, "scales" to scales)).use { r ->
                        val fb = (r[0] as OnnxTensor).floatBuffer
                        return FloatArray(fb.remaining()).also { fb.get(it) }
                    }
                }
            }
        }
    }

    /**
     * Speaks [text]: each sentence is played as soon as it is ready, so speech starts after the
     * first sentence instead of after the whole forecast. [onStarted] fires when sound begins.
     * Cancelling the calling coroutine stops speech.
     */
    suspend fun speak(lang: String, text: String, onStarted: () -> Unit = {}) = withContext(Dispatchers.Default) {
        val t0 = android.os.SystemClock.elapsedRealtime()
        val voice = load(lang)
        val parts = sentences(lang, text)
        stop()
        val minBuf = AudioTrack.getMinBufferSize(voice.sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(voice.sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(maxOf(minBuf, voice.sampleRate)) // ~0.5 s buffer
            .build()
        track = t
        val pause = ShortArray(voice.sampleRate / 4)
        try {
            parts.forEachIndexed { i, sentence ->
                ensureActive()
                val audio = synthOne(voice, sentence)
                ensureActive()
                if (i == 0) {
                    android.util.Log.i("Sorosoke", "Voice $lang: first sound after ${android.os.SystemClock.elapsedRealtime() - t0} ms")
                    t.play()
                    withContext(Dispatchers.Main) { onStarted() }
                } else {
                    t.write(pause, 0, pause.size)
                }
                val pcm = ShortArray(audio.size) { (audio[it].coerceIn(-1f, 1f) * 32767).toInt().toShort() }
                t.write(pcm, 0, pcm.size) // blocks while earlier audio plays
            }
            // Let the last bit of audio finish before releasing the track.
            t.write(ShortArray(voice.sampleRate / 2), 0, voice.sampleRate / 2)
            android.util.Log.i("Sorosoke", "Voice $lang: done in ${android.os.SystemClock.elapsedRealtime() - t0} ms, ${parts.size} sentences")
        } finally {
            if (track === t) stop()
        }
    }

    fun stop() {
        track?.let { runCatching { it.stop() }; it.release() }
        track = null
    }

    fun close() {
        stop()
        loaded?.session?.close()
        loaded = null
    }
}
