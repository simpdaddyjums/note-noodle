package com.notenoodle.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.notenoodle.app.model.Instrument
import com.notenoodle.app.platform.AppContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

private const val TAG = "AudioEngine"
private const val MAX_SHIFT = 3
private const val STALE_MS = 250L

/**
 * Sampled instruments play through [SoundPool] from `assets/<instrument>/<midi>.mp3`.
 * Notes with no sample of their own use the nearest one, pitch-shifted by the playback rate.
 * The synth renders a short triangle-plus-octave tone into a static [AudioTrack].
 */
actual class AudioEngine actual constructor() {
    private val assets = AppContext.context.assets
    private val attrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private val pool = SoundPool.Builder().setMaxStreams(16).setAudioAttributes(attrs).build()
    private val handler = Handler(Looper.getMainLooper())
    private val synth = Synth(attrs, handler)

    /** Sample file name per midi, per instrument (`60.m4a`, `60.mp3` ...). */
    private val files: Map<Instrument, Map<Int, String>> = Instrument.entries.filter { it.sampled }.associateWith { inst ->
        runCatching { assets.list(inst.id).orEmpty() }.getOrDefault(emptyArray())
            .mapNotNull { name -> name.substringBefore('.').toIntOrNull()?.let { it to name } }.toMap()
    }
    /** Midis that have a sample file, per instrument, sorted. */
    private val available: Map<Instrument, IntArray> = files.mapValues { (_, m) -> m.keys.sorted().toIntArray() }
    private val soundIds = HashMap<String, Int>()
    private val loaded = HashSet<Int>()
    /** Plays waiting on a sample still decoding, with the time they were asked for. */
    private val pending = HashMap<Int, MutableList<Pair<Long, () -> Unit>>>()

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loaded += sampleId
                // only plays asked for in the last moment still make sense; older ones would pile up
                val now = System.currentTimeMillis()
                pending.remove(sampleId)?.forEach { (asked, fire) -> if (now - asked < STALE_MS) fire() }
            } else {
                pending.remove(sampleId)
                Log.w(TAG, "sample $sampleId failed to load ($status)")
            }
        }
        available.forEach { (inst, midis) -> if (midis.isEmpty()) Log.w(TAG, "no samples found for ${inst.id}; run tools/fetch_samples.sh") }
    }

    private fun nearest(inst: Instrument, midi: Int): Int? {
        val midis = available[inst] ?: return null
        if (midis.isEmpty()) return null
        return midis.minByOrNull { abs(it - midi) }
    }

    /**
     * Picks the sample to play for [midi]. Notes more than [MAX_SHIFT] semitones outside the
     * instrument's recorded range are moved by whole octaves into range first: a flute has no
     * notes below middle C, and a sample slowed to half speed sounds nothing like one.
     */
    private fun resolve(inst: Instrument, midi: Int): Pair<Int, Int>? {
        val midis = available[inst] ?: return null
        if (midis.isEmpty()) return null
        var m = midi
        while (m < midis.first() - MAX_SHIFT) m += 12
        while (m > midis.last() + MAX_SHIFT) m -= 12
        val base = midis.minByOrNull { abs(it - m) } ?: return null
        return base to m
    }

    /** Streams started recently enough that they may still be sounding. */
    private val active = ArrayList<Pair<Int, Long>>()

    private fun soundId(inst: Instrument, midi: Int): Int {
        val key = "${inst.id}/$midi"
        return soundIds.getOrPut(key) {
            val afd = assets.openFd("${inst.id}/${files.getValue(inst).getValue(midi)}")
            pool.load(afd, 1).also { afd.close() }
        }
    }

    actual fun isLoaded(instrument: Instrument, midiRange: IntRange): Boolean {
        if (!instrument.sampled) return true
        val ids = midiRange.mapNotNull { resolve(instrument, it)?.first }.distinct().map { soundIds["${instrument.id}/$it"] ?: return false }
        return ids.all { it in loaded }
    }

    actual fun preload(instrument: Instrument, midiRange: IntRange) {
        if (!instrument.sampled) { synth.warm(midiRange); return }
        midiRange.mapNotNull { resolve(instrument, it)?.first }.distinct().forEach { runCatching { soundId(instrument, it) } }
    }

    actual fun play(instrument: Instrument, midi: Int, volume: Float): Int {
        val vol = volume.coerceIn(0f, 1f)
        if (!instrument.sampled) { synth.play(midi, vol); return 0 }
        val (base, target) = resolve(instrument, midi) ?: run { synth.play(midi, vol); return 0 }
        val rate = 2.0.pow((target - base) / 12.0).toFloat().coerceIn(0.5f, 2f)
        val id = runCatching { soundId(instrument, base) }.getOrElse { Log.w(TAG, "cannot open sample", it); synth.play(midi, vol); return 0 }
        var handle = 0
        val fire = {
            val stream = pool.play(id, vol, vol, 1, 0, rate)
            if (stream != 0) {
                val now = System.currentTimeMillis()
                active.removeAll { now - it.second > 5000 }
                active += stream to now
                handle = stream
                // a stop may already be waiting for this stream (key released before the sample loaded)
                if (pendingStops.remove(id)) fadeStream(stream, 160)
            }
            Unit
        }
        if (id in loaded) { fire(); return handle }
        pending.getOrPut(id) { ArrayList() }.add(System.currentTimeMillis() to fire)
        return -id  // negative: "the sample is still loading"; stop() resolves it
    }

    private val pendingStops = HashSet<Int>()

    private fun fadeStream(stream: Int, millis: Long) {
        val steps = 5
        for (k in 1..steps) {
            handler.postDelayed({
                val g = 1f - k / steps.toFloat()
                if (k == steps) pool.stop(stream) else pool.setVolume(stream, g, g)
            }, millis * k / steps)
        }
    }

    actual fun stop(handle: Int, fadeMillis: Long) {
        when {
            handle > 0 -> { active.removeAll { it.first == handle }; fadeStream(handle, fadeMillis) }
            handle < 0 -> pendingStops += -handle
        }
    }

    actual fun fadeOutAll(millis: Long) {
        val streams = active.map { it.first }
        active.clear()
        val steps = 5
        for (k in 1..steps) {
            handler.postDelayed({
                val g = 1f - k / steps.toFloat()
                streams.forEach { s -> if (k == steps) pool.stop(s) else pool.setVolume(s, g, g) }
            }, millis * k / steps)
        }
        synth.fadeOutAll(millis)
    }

    actual fun release() {
        pool.release()
        synth.release()
    }
}

/** A tiny additive synth: triangle fundamental plus a quieter sine an octave up, plucked envelope. */
private class Synth(private val attrs: AudioAttributes, private val handler: Handler) {
    private val rate = 44100
    private val seconds = 1.4
    private val cache = ConcurrentHashMap<Int, ShortArray>()
    /** Waveforms are rendered off the main thread; a note asked for before its render is done just renders inline. */
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "synth-warm").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }
    private val tracks = ArrayList<AudioTrack>()

    fun warm(range: IntRange) { worker.execute { range.forEach { render(it) } } }

    private fun render(midi: Int): ShortArray = cache.getOrPut(midi) {
        val f = 440.0 * 2.0.pow((midi - 69) / 12.0)
        val n = (rate * seconds).toInt()
        val peak = 0.78                       // matched to the sampled instruments' loudness
        val k = ln(peak / 0.0001) / (seconds - 0.015)
        ShortArray(n) { i ->
            val t = i.toDouble() / rate
            val env = if (t < 0.015) peak * (t / 0.015) else peak * exp(-k * (t - 0.015))
            val ph = (t * f) % 1.0
            val tri = 4.0 * abs(ph - 0.5) - 1.0
            val s = (tri + 0.25 * sin(2 * PI * 2 * f * t) + 0.12 * sin(2 * PI * 3 * f * t)) * env / 1.37
            (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    fun play(midi: Int, volume: Float) {
        val pcm = render(midi)
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(
                    AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * 2)
                .build()
        }.getOrElse { Log.w(TAG, "AudioTrack failed", it); return }
        track.write(pcm, 0, pcm.size)
        track.setVolume(volume)
        track.play()
        tracks += track
        handler.postDelayed({ if (tracks.remove(track)) runCatching { track.stop(); track.release() } }, (seconds * 1000).toLong() + 100)
    }

    fun fadeOutAll(millis: Long) {
        val snapshot = ArrayList(tracks)
        tracks.clear()
        val steps = 5
        for (k in 1..steps) {
            handler.postDelayed({
                val g = 1f - k / steps.toFloat()
                snapshot.forEach { t -> runCatching { if (k == steps) { t.stop(); t.release() } else t.setVolume(g) } }
            }, millis * k / steps)
        }
    }

    fun release() {
        tracks.forEach { runCatching { it.release() } }
        tracks.clear()
    }
}
