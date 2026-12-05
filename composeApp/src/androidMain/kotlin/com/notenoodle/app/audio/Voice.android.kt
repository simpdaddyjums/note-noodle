package com.notenoodle.app.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.notenoodle.app.platform.AppContext
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "Voice"

/**
 * Plays the recorded clips from `assets/voice`. Android's text-to-speech is only started when the
 * app was built without clips, and then stands in for them.
 */
actual class Voice actual constructor() {
    private val main = Handler(Looper.getMainLooper())
    private val assets = AppContext.context.assets
    /** Clip name -> file name ("deg_3" -> "deg_3.m4a"). */
    private val clips: Map<String, String> =
        runCatching { assets.list("voice").orEmpty() }.getOrDefault(emptyArray()).associateBy { it.substringBeforeLast('.') }
    private val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private var player: MediaPlayer? = null

    private val waiting = ConcurrentHashMap<String, () -> Unit>()
    @Volatile private var ttsReady = false
    private var next = 0
    private var tts: TextToSpeech? = null

    init {
        if (clips.isEmpty()) {
            Log.w(TAG, "no voice clips bundled; using the phone's text-to-speech (run tools/build_voice.py)")
            startTts()
        }
    }

    private fun startTts() {
        tts = TextToSpeech(AppContext.context) { status ->
            val t = tts
            if (status == TextToSpeech.SUCCESS && t != null) {
                runCatching { t.setLanguage(Locale.US) }
                t.setSpeechRate(0.82f)
                t.setPitch(0.88f)
                t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) = finish(utteranceId)
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) = finish(utteranceId)
                    override fun onError(utteranceId: String?, errorCode: Int) = finish(utteranceId)
                    override fun onStop(utteranceId: String?, interrupted: Boolean) = finish(utteranceId)
                })
                ttsReady = true
            } else {
                Log.w(TAG, "text-to-speech is not available ($status)")
            }
        }
    }

    private fun finish(id: String?) {
        val done = waiting.remove(id ?: return) ?: return
        main.post(done)
    }

    actual val available: Boolean get() = clips.isNotEmpty() || ttsReady

    actual fun speak(clip: String, text: String, volume: Float, onDone: () -> Unit) {
        val file = clips[clip]
        if (file != null && playClip(file, volume, onDone)) return
        val t = tts
        if (!ttsReady || t == null) { onDone(); return }
        val id = "v${next++}"
        waiting[id] = onDone
        val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f)) }
        if (t.speak(text, TextToSpeech.QUEUE_FLUSH, params, id) != TextToSpeech.SUCCESS) finish(id)
    }

    private fun playClip(file: String, volume: Float, onDone: () -> Unit): Boolean {
        stopClip()
        return try {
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
            assets.openFd("voice/$file").use { mp.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            val v = volume.coerceIn(0f, 1f)
            mp.setVolume(v, v)
            mp.setOnCompletionListener { end() }
            mp.setOnErrorListener { _, what, extra -> Log.w(TAG, "clip $file failed ($what, $extra)"); end(); true }
            mp.setOnPreparedListener { it.start() }
            mp.prepareAsync()
            true
        } catch (e: Exception) {
            Log.w(TAG, "clip $file could not be played", e)
            stopClip()
            false
        }
    }

    private fun stopClip() {
        player?.let { runCatching { it.release() } }
        player = null
    }

    actual fun stop() {
        stopClip()
        waiting.clear()
        runCatching { tts?.stop() }
    }

    actual fun release() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        ttsReady = false
    }
}
