package com.notenoodle.app.model

import com.notenoodle.app.platform.Prefs

/**
 * The scales Auto mode can draw notes from, as semitones above the key note. [relativeMajor] is how
 * far above the key note the major scale with the same notes starts; it decides sharps or flats.
 */
enum class ScaleKind(val id: String, val label: String, val steps: List<Int>, val relativeMajor: Int) {
    MAJOR("major", "Major", listOf(0, 2, 4, 5, 7, 9, 11), 0),
    NATURAL_MINOR("minor", "Natural minor", listOf(0, 2, 3, 5, 7, 8, 10), 3),
    HARMONIC_MINOR("harmonic", "Harmonic minor", listOf(0, 2, 3, 5, 7, 8, 11), 3),
    MELODIC_MINOR("melodic", "Melodic minor", listOf(0, 2, 3, 5, 7, 9, 11), 3),
    MAJOR_PENTATONIC("majpent", "Major pentatonic", listOf(0, 2, 4, 7, 9), 0),
    MINOR_PENTATONIC("minpent", "Minor pentatonic", listOf(0, 3, 5, 7, 10), 3),
    BLUES("blues", "Blues", listOf(0, 3, 5, 6, 7, 10), 3),
    DORIAN("dorian", "Dorian", listOf(0, 2, 3, 5, 7, 9, 10), 10),
    PHRYGIAN("phrygian", "Phrygian", listOf(0, 1, 3, 5, 7, 8, 10), 8),
    LYDIAN("lydian", "Lydian", listOf(0, 2, 4, 6, 7, 9, 11), 7),
    MIXOLYDIAN("mixolydian", "Mixolydian", listOf(0, 2, 4, 5, 7, 9, 10), 5),
    LOCRIAN("locrian", "Locrian", listOf(0, 1, 3, 5, 6, 8, 10), 1),
    WHOLE_TONE("wholetone", "Whole tone", listOf(0, 2, 4, 6, 8, 10), 0),
    CHROMATIC("chromatic", "Chromatic", (0..11).toList(), 0);

    companion object {
        fun fromId(id: String?): ScaleKind = entries.firstOrNull { it.id == id } ?: MAJOR
    }
}

/** The twelve keys, by pitch class, the way they are usually named. */
val KEY_NAMES = listOf("C", "D♭", "D", "E♭", "E", "F", "F♯", "G", "A♭", "A", "B♭", "B")

private val SHARP_SPELLING = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")
private val FLAT_SPELLING = listOf("C", "D♭", "D", "E♭", "E", "F", "G♭", "G", "A♭", "A", "B♭", "B")
private val SPOKEN_DEGREES = listOf("one", "flat two", "two", "flat three", "three", "four", "sharp four", "five", "flat six", "six", "flat seven", "seven")
/** Solfège spelled the way it sounds, so a speech engine does not read "Do" as "doo". */
private val SPOKEN_SOLFEGE = listOf("doh", "rah", "ray", "may", "mee", "fah", "fee", "soh", "lay", "lah", "tay", "tee")

/** Which keys Random can pick from. */
enum class RandomKeys(val id: String, val label: String, val keys: List<Int>) {
    ALL("all", "All keys", (0..11).toList()),
    NATURALS("naturals", "Naturals only", listOf(0, 2, 4, 5, 7, 9, 11)),
    ACCIDENTALS("accidentals", "Sharps and flats only", listOf(1, 3, 6, 8, 10));

    companion object {
        fun fromId(id: String?): RandomKeys = entries.firstOrNull { it.id == id } ?: ALL
    }
}

/** How often a random key changes during a session. */
enum class KeyChange(val id: String, val label: String, val notes: Int) {
    EACH_NOTE("each", "Every note", 1),
    EVERY_FEW("few", "Every 4 notes", 4);

    companion object {
        fun fromId(id: String?): KeyChange = entries.firstOrNull { it.id == id } ?: EACH_NOTE
    }
}

/** Everything picked on the Auto mode menu. */
data class AutoConfig(
    /** Pitch class of the key note, 0 = C. */
    val key: Int = 0,
    val scale: ScaleKind = ScaleKind.MAJOR,
    val instrument: Instrument = Instrument.SYNTH,
    /** Session length in minutes, 2 to 60; 0 means no limit. */
    val minutes: Int = 5,
    /** How many times each note plays before the answer. */
    val plays: Int = 2,
    /** Play the key note before each mystery note, the way the lessons play C first. */
    val keyNoteFirst: Boolean = true,
    /** Pick the key at random from [keyPool] instead of using [key], changing it as often as [keyChange] says. */
    val randomKey: Boolean = false,
    val keyPool: RandomKeys = RandomKeys.ALL,
    val keyChange: KeyChange = KeyChange.EACH_NOTE,
    /** With a new key every note, the voice names each new key so you can follow without looking. */
    val announceKey: Boolean = false,
    /** The key note stays around middle C, but the note to name may play an octave higher or lower. */
    val randomOctave: Boolean = false,
    /** Lets Random octave use any octave on the piano instead of one up or down at most. */
    val wholePiano: Boolean = false,
) {
    val infinite: Boolean get() = minutes <= 0
    val root: Int get() = MIDDLE_C + key
    val title: String get() = "${KEY_NAMES[key]} ${scale.label.lowercase()}"
    /** The menu's name for the session: the key, or "Random" and which keys. */
    val menuTitle: String get() = if (randomKey) "Random ${scale.label.lowercase()}" else title
    val randomEachNote: Boolean get() = randomKey && keyChange == KeyChange.EACH_NOTE
    /** With a new key every note, the key note always plays first: it is the only way to hear the key. */
    val playsKeyNote: Boolean get() = keyNoteFirst || randomEachNote
    /** Where this setup's history is kept: by key, or by the random pool. */
    val historyKey: String get() = if (randomKey) "random-${keyPool.id}" else key.toString()

    /** A random key from the pool for the next stretch of the session, never [after] again if there is a choice. */
    fun nextRandomKey(after: Int?): Int = keyPool.keys.filter { it != after }.ifEmpty { keyPool.keys }.random()
    val timeLabel: String get() = if (infinite) "Infinite" else "$minutes minutes"

    /** One octave of the scale from the key note up to the key note again. */
    fun notes(): List<Int> = scale.steps.map { root + it } + (root + 12)

    private fun spelling(): List<String> {
        val major = (key + scale.relativeMajor).mod(12)
        return when {
            major in setOf(1, 3, 5, 8, 10) -> FLAT_SPELLING
            major == 0 && scale != ScaleKind.HARMONIC_MINOR && scale != ScaleKind.MELODIC_MINOR -> C_NOTE_NAMES
            else -> SHARP_SPELLING
        }
    }

    fun noteName(midi: Int): String = spelling()[midi.mod(12)]

    /** What the screen shows for a note: its number or solfège in this key, or its name. */
    fun label(midi: Int, mode: LabelMode): String = when (mode) {
        LabelMode.NUMBERS -> DEGREE_NAMES[(midi - root).mod(12)]
        LabelMode.SOLFEGE -> SOLFEGE_NAMES[(midi - root).mod(12)]
        LabelMode.NOTES -> noteName(midi)
    }

    /** The same answer in words a speech engine reads cleanly. */
    fun spoken(midi: Int, mode: LabelMode): String = when (mode) {
        LabelMode.NUMBERS -> SPOKEN_DEGREES[(midi - root).mod(12)]
        LabelMode.SOLFEGE -> SPOKEN_SOLFEGE[(midi - root).mod(12)]
        LabelMode.NOTES -> speakable(noteName(midi))
    }

    /** The recorded clip for a note's answer: `deg_3`, `sol_3` or `note_eb` (see tools/build_voice.py). */
    fun clip(midi: Int, mode: LabelMode): String = when (mode) {
        LabelMode.NUMBERS -> "deg_${(midi - root).mod(12)}"
        LabelMode.SOLFEGE -> "sol_${(midi - root).mod(12)}"
        LabelMode.NOTES -> "note_" + noteName(midi).lowercase().replace("♯", "s").replace("♭", "b")
    }

    /** The recorded clip that announces the key and scale. */
    val titleClip: String get() = "title_${key}_${scale.id}"

    val spokenTitle: String get() = speakable(KEY_NAMES[key]) + " " + scale.label.lowercase()

    private fun speakable(name: String): String = name.replace("♯", "-sharp").replace("♭", "-flat")

    fun save(prefs: Prefs) {
        prefs.put("auto.key", key.toString())
        prefs.put("auto.scale", scale.id)
        prefs.put("auto.instrument", instrument.id)
        prefs.put("auto.minutes", minutes.toString())
        prefs.put("auto.plays", plays.toString())
        prefs.put("auto.keyNoteFirst", keyNoteFirst.toString())
        prefs.put("auto.randomKey", randomKey.toString())
        prefs.put("auto.keyPool", keyPool.id)
        prefs.put("auto.keyChange", keyChange.id)
        prefs.put("auto.announceKey", announceKey.toString())
        prefs.put("auto.randomOctave", randomOctave.toString())
        prefs.put("auto.wholePiano", wholePiano.toString())
    }

    companion object {
        const val MIN_MINUTES = 2
        const val MAX_MINUTES = 60

        fun load(prefs: Prefs): AutoConfig {
            val d = AutoConfig()
            return AutoConfig(
                key = prefs.get("auto.key")?.toIntOrNull()?.coerceIn(0, 11) ?: d.key,
                scale = ScaleKind.fromId(prefs.get("auto.scale")),
                instrument = prefs.get("auto.instrument")?.let { Instrument.fromId(it) } ?: d.instrument,
                minutes = prefs.get("auto.minutes")?.toIntOrNull()?.let { if (it <= 0) 0 else it.coerceIn(MIN_MINUTES, MAX_MINUTES) } ?: d.minutes,
                plays = prefs.get("auto.plays")?.toIntOrNull()?.coerceIn(1, 5) ?: d.plays,
                keyNoteFirst = prefs.get("auto.keyNoteFirst")?.toBooleanStrictOrNull() ?: d.keyNoteFirst,
                randomKey = prefs.get("auto.randomKey")?.toBooleanStrictOrNull() ?: d.randomKey,
                keyPool = RandomKeys.fromId(prefs.get("auto.keyPool")),
                keyChange = KeyChange.fromId(prefs.get("auto.keyChange")),
                announceKey = prefs.get("auto.announceKey")?.toBooleanStrictOrNull() ?: d.announceKey,
                randomOctave = prefs.get("auto.randomOctave")?.toBooleanStrictOrNull() ?: d.randomOctave,
                wholePiano = prefs.get("auto.wholePiano")?.toBooleanStrictOrNull() ?: d.wholePiano,
            )
        }
    }
}

/** One self-scored Auto session: the day it happened, the stars given and how many notes were heard. */
data class AutoEntry(val day: Long, val stars: Int, val notes: Int) {
    fun encode(): String = "$day:$stars:$notes"

    companion object {
        const val MAX_STARS = 5

        fun decode(s: String): AutoEntry? {
            val p = s.split(':')
            if (p.size != 3) return null
            return AutoEntry(p[0].toLongOrNull() ?: return null, (p[1].toIntOrNull() ?: return null).coerceIn(1, MAX_STARS), p[2].toIntOrNull() ?: return null)
        }
    }
}

/** Every scored session, kept separately for each key (or random pool) and scale, oldest first. */
object AutoHistory {
    private const val KEEP = 365

    private fun prefKey(key: String, scale: ScaleKind) = "auto.history.$key.${scale.id}"

    fun load(prefs: Prefs, key: String, scale: ScaleKind): List<AutoEntry> =
        prefs.get(prefKey(key, scale)).orEmpty().split(';').filter { it.isNotEmpty() }.mapNotNull { AutoEntry.decode(it) }

    fun add(prefs: Prefs, key: String, scale: ScaleKind, entry: AutoEntry) {
        val all = (load(prefs, key, scale) + entry).takeLast(KEEP)
        prefs.put(prefKey(key, scale), all.joinToString(";") { it.encode() })
    }
}

private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** "Today", "Yesterday", or a date like "5 Dec 2026" for a day number from [com.notenoodle.app.platform.localDay]. */
fun dayLabel(day: Long, today: Long): String {
    if (day == today) return "Today"
    if (day == today - 1) return "Yesterday"
    // days since 1970 to a calendar date (Howard Hinnant's civil-from-days)
    val z = day + 719468
    val era = z.floorDiv(146097L)
    val doe = z - era * 146097
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1
    val m = if (mp < 10) mp + 3 else mp - 9
    val y = yoe + era * 400 + (if (m <= 2) 1 else 0)
    return "$d ${MONTHS[(m - 1).toInt()]} $y"
}
