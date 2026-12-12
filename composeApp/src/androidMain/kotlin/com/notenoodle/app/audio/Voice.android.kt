package com.notenoodle.app.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.notenoodle.app.platform.AppContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "Voice"

/**
 * Says the answers with the phone's own text-to-speech voice. Each phrase is rendered to a file once
 * and played by the app itself, so it keeps playing while Auto mode runs with the screen off (Android
 * can mute the speech engine when it plays on its own in the background).
 */
actual class Voice actual constructor() {
    private val main = Handler(Looper.getMainLooper())
    private val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    /** Rendered phrases; emptied at each start so a new phone voice is picked up. */
    private val dir = File(AppContext.context.cacheDir, "voice").apply { deleteRecursively(); mkdirs() }
    private val rendering = ConcurrentHashMap<String, () -> Unit>()
    @Volatile private var ttsReady = false
    private var next = 0
    private var tts: TextToSpeech? = null
    private var player: MediaPlayer? = null
    /** Bumped by [stop], so a phrase that finishes rendering after a stop is not played. */
    private var generation = 0

    init {
        tts = TextToSpeech(AppContext.context) { status ->
            val t = tts
            if (status == TextToSpeech.SUCCESS && t != null) {
                runCatching { t.setLanguage(Locale.US) }
                t.setSpeechRate(0.82f)
                t.setPitch(0.88f)
                t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) = rendered(utteranceId)
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) = rendered(utteranceId)
                    override fun onError(utteranceId: String?, errorCode: Int) = rendered(utteranceId)
                    override fun onStop(utteranceId: String?, interrupted: Boolean) = rendered(utteranceId)
                })
                ttsReady = true
            } else {
                Log.w(TAG, "text-to-speech is not available ($status)")
            }
        }
    }

    private fun rendered(id: String?) {
        val then = rendering.remove(id ?: return) ?: return
        main.post(then)
    }

    actual val available: Boolean get() = ttsReady

    actual fun speak(text: String, volume: Float, onDone: () -> Unit) {
        val t = tts
        if (!ttsReady || t == null) { onDone(); return }
        stopPlayer()
        val gen = generation
        val file = File(dir, "${text.hashCode().toUInt()}.wav")
        if (file.length() > 0) { play(file, volume, onDone); return }
        val id = "v${next++}"
        val part = File(dir, "$id.part")
        rendering[id] = {
            when {
                gen != generation -> { part.delete(); onDone() }
                part.length() > 0 && part.renameTo(file) -> play(file, volume, onDone)
                else -> { part.delete(); onDone() }
            }
        }
        if (t.synthesizeToFile(text, null, part, id) != TextToSpeech.SUCCESS) rendered(id)
    }

    private fun play(file: File, volume: Float, onDone: () -> Unit) {
        stopPlayer()
        try {
            val mp = MediaPlayer()
            player = mp
            var finished = false
            fun end() {
                if (finished) return
                finished = true
                if (player === mp) player = null
                runCatching { mp.release() }
                main.post(onDone)
            }
            mp.setAudioAttributes(attrs)
            mp.setDataSource(file.path)
            val v = volume.coerceIn(0f, 1f)
            mp.setVolume(v, v)
            mp.setOnCompletionListener { end() }
            mp.setOnErrorListener { _, what, extra -> Log.w(TAG, "phrase failed ($what, $extra)"); end(); true }
            mp.setOnPreparedListener { it.start() }
            mp.prepareAsync()
        } catch (e: Exception) {
            Log.w(TAG, "phrase could not be played", e)
            stopPlayer()
            main.post(onDone)
        }
    }

    private fun stopPlayer() {
        player?.let { runCatching { it.release() } }
        player = null
    }

    actual fun stop() {
        generation++
        stopPlayer()
        runCatching { tts?.stop() }
    }

    actual fun release() {
        stop()
        rendering.clear()
        runCatching { tts?.shutdown() }
        tts = null
        ttsReady = false
    }
}
