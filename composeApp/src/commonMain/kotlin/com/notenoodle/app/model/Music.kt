package com.notenoodle.app.model

/** The four sounds the app can make. Picked on the Piano screen, not in Settings. */
enum class Instrument(
    val id: String,
    val label: String,
    val sampled: Boolean,
    val lessonOctaves: List<Int> = listOf(-12, 0, 12),
    /** Blown or bowed: the note lasts while the key is held and stops when it is released. */
    val sustains: Boolean = false,
) {
    SYNTH("synth", "Synth", sampled = false),
    PIANO("piano", "Piano", sampled = true),
    /** A concert flute starts at middle C, so its three lesson octaves sit one higher than the others. */
    FLUTE("flute", "Flute", sampled = true, lessonOctaves = listOf(0, 12, 24), sustains = true),
    GUITAR("guitar", "Guitar", sampled = true);

    companion object {
        fun fromId(id: String?): Instrument = entries.firstOrNull { it.id == id } ?: SYNTH
        /** The sounds you can pick for the piano or as the lesson sound; the flute only ever appears in the Instruments lesson. */
        val pickable: List<Instrument> get() = entries.filter { it != FLUTE }
        /** The one sound for everything outside lessons and the Piano screen: the opening and hold licks, the toy piano, the About tune. */
        val PLAYFUL: Instrument get() = SYNTH
    }
}

enum class LabelMode(val id: String, val label: String) {
    NUMBERS("numbers", "1 2 3"),
    NOTES("notes", "C D E"),
    SOLFEGE("solfege", "Do Re Mi");

    companion object {
        fun fromId(id: String?): LabelMode = entries.firstOrNull { it.id == id } ?: NOTES
    }
}

enum class Look(val id: String, val label: String) {
    LIGHT("light", "Light"), DARK("dark", "Dark"), SYSTEM("system", "Match phone");

    companion object {
        fun fromId(id: String?): Look = entries.firstOrNull { it.id == id } ?: LIGHT
    }
}

enum class NoteGap(val id: String, val label: String, val millis: Long) {
    SLOW("slow", "Slow", 1200), NORMAL("normal", "Normal", 800), FAST("fast", "Fast", 500);

    companion object {
        fun fromId(id: String?): NoteGap = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

/** Semitones above C for the eight white keys of one C major octave. */
val SEMIS: List<Int> = listOf(0, 2, 4, 5, 7, 9, 11, 12)

const val MIDDLE_C = 60

val SHARP_NAMES = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")
val DEGREE_NAMES = listOf("1", "♭2", "2", "♭3", "3", "4", "♯4", "5", "♭6", "6", "♭7", "7")
val SOLFEGE_NAMES = listOf("Do", "Ra", "Re", "Me", "Mi", "Fa", "Fi", "Sol", "Le", "La", "Te", "Ti")

/** Labels for the eight scale degrees, indexed like [SEMIS]. */
fun scaleLabels(mode: LabelMode): List<String> = when (mode) {
    LabelMode.NUMBERS -> listOf("1", "2", "3", "4", "5", "6", "7", "8")
    LabelMode.NOTES -> listOf("C", "D", "E", "F", "G", "A", "B", "C")
    LabelMode.SOLFEGE -> listOf("Do", "Re", "Mi", "Fa", "Sol", "La", "Ti", "Do")
}

val SCALE_NOTE_NAMES = listOf("C", "D", "E", "F", "G", "A", "B", "C")

/** Every interval a lesson can ask, as semitones above C: the tonic up to the octave. */
val ALL_SEMIS: List<Int> = (0..12).toList()

/** The five notes outside C major, as semitones above C. */
val ACCIDENTAL_SEMIS: List<Int> = listOf(1, 3, 6, 8, 10)

/** Note names the way they are usually spelled around C: flats, except F♯. */
val C_NOTE_NAMES = listOf("C", "D♭", "D", "E♭", "E", "F", "F♯", "G", "A♭", "A", "B♭", "B")

/** The note [semis] above C, by name. The octave is "C" again. */
fun semiNote(semis: Int): String = C_NOTE_NAMES[semis.mod(12)]

/** The label for the note [semis] above C in the chosen style; the octave is 8 / C / Do. */
fun semiLabel(semis: Int, mode: LabelMode): String = when (mode) {
    LabelMode.NUMBERS -> if (semis == 12) "8" else DEGREE_NAMES[semis.mod(12)]
    LabelMode.NOTES -> semiNote(semis)
    LabelMode.SOLFEGE -> SOLFEGE_NAMES[semis.mod(12)]
}

/** White key index (0..6) that the black key for [semis] sits after, or null for a white key. */
fun blackAfterIndex(semis: Int): Int? = when (semis) { 1 -> 0; 3 -> 1; 6 -> 3; 8 -> 4; 10 -> 5; else -> null }

/** "C4", "F♯3" and so on, with middle C = C4. */
fun noteName(midi: Int): String = SHARP_NAMES[midi.mod(12)] + (midi / 12 - 1)

fun keyLabel(midi: Int, mode: LabelMode): String {
    val pc = midi.mod(12)
    return when (mode) {
        LabelMode.NUMBERS -> DEGREE_NAMES[pc]
        LabelMode.SOLFEGE -> SOLFEGE_NAMES[pc]
        LabelMode.NOTES -> SHARP_NAMES[pc]
    }
}

fun isWhiteKey(midi: Int): Boolean = midi.mod(12) in setOf(0, 2, 4, 5, 7, 9, 11)

/** Pitch classes that have a black key directly above them. */
fun hasBlackAbove(midi: Int): Boolean = midi.mod(12) in setOf(0, 2, 5, 7, 9)

data class IntervalInfo(
    val name: String,
    val sound: String,
    /** A tune whose first two notes are this interval, going up. */
    val like: String,
    /** One line about the character to listen for. */
    val focus: String,
)

val INTERVAL_INFO: Map<Int, IntervalInfo> = mapOf(
    1 to IntervalInfo("Minor 2nd", "The smallest step there is. Together the two notes grind against each other, tight and uneasy.", "The two-note shark theme from “Jaws”", "Listen for the tightest rub of all: two notes almost on top of each other."),
    3 to IntervalInfo("Minor 3rd", "Soft and a little sad, the heart of a minor chord. Together it sounds dark but gentle.", "“Greensleeves” (a-las)", "Listen for a 3rd with the sun gone in: close and warm, but shaded."),
    6 to IntervalInfo("Tritone", "Exactly half an octave. Restless and spooky; together it sounds like it has to go somewhere else.", "“The Simpsons” theme (the Simp-)", "Listen for the unsettled one: wider than a 4th, short of a 5th, and it will not sit still."),
    8 to IntervalInfo("Minor 6th", "Wide and bittersweet. Together it aches a little, like a major 3rd turned upside down.", "“The Entertainer” (the leap after the two pickup notes)", "Listen for a wide reach with a sad colour: one half step past the 5th."),
    10 to IntervalInfo("Minor 7th", "Wide and bluesy. The top note leans down, not up. Together it sounds open and a little funky.", "“Somewhere” from West Side Story (there's a)", "Listen for a big, relaxed stretch that stops a whole step short of the octave."),
    0 to IntervalInfo("Tonic", "The exact same note twice. Together they melt into one sound, perfectly smooth with no wobble.", "A note echoing itself", "Listen for no movement at all: one sound, twice."),
    2 to IntervalInfo("Major 2nd", "A small step. Together the two notes rub against each other with a gentle buzz.", "“Happy Birthday” (hap-py)", "Listen for the rub: two close notes that buzz against each other."),
    4 to IntervalInfo("Major 3rd", "Bright and happy, the heart of a major chord. Together it sounds warm and cheerful.", "“When the Saints Go Marching In” (oh when)", "Listen for the warm, sunny glow of a major chord."),
    5 to IntervalInfo("Perfect 4th", "Open and a little restless, like it wants to move. Together it sounds hollow but bright.", "“Here Comes the Bride” (here comes)", "Listen for an open sound that feels unfinished, like a question."),
    7 to IntervalInfo("Perfect 5th", "Strong, stable and hollow. Together the notes lock into one big, open sound.", "Star Wars main theme (first two notes)", "Listen for the hollow, strong, bell-like ring. Nothing sweet, nothing sour."),
    9 to IntervalInfo("Major 6th", "Wide, warm and sweet. Together it sounds open and friendly.", "“My Bonnie Lies Over the Ocean” (my Bon-)", "Listen for a wide, sweet reach: bigger than a 5th but still soft."),
    11 to IntervalInfo("Major 7th", "Tense and shimmery. The top note sits just under the next C and wants to slide up. Together it sounds dreamy but crunchy.", "“Take On Me” (chorus leap)", "Listen for tension: the top note leans hard toward the octave above it."),
    12 to IntervalInfo("Octave", "The same note, only higher. Together they blend so well they can sound like one rich note.", "“Somewhere Over the Rainbow” (some-where)", "Listen for the same note, taller: together they melt into one."),
)

val INTERVAL_PHRASE: Map<Int, String> = mapOf(
    1 to "a minor 2nd", 3 to "a minor 3rd", 6 to "a tritone", 8 to "a minor 6th", 10 to "a minor 7th",
    0 to "the tonic (the same note)", 2 to "a major 2nd", 4 to "a major 3rd", 5 to "a perfect 4th",
    7 to "a perfect 5th", 9 to "a major 6th", 11 to "a major 7th", 12 to "an octave",
)

/** "low octave" / "middle octave" / "high octave" relative to the instrument's own three lesson octaves. */
fun octaveName(oct: Int, instrument: Instrument, capital: Boolean = false): String {
    val i = instrument.lessonOctaves.indexOf(oct).takeIf { it >= 0 } ?: 1
    val s = listOf("low octave", "middle octave", "high octave")[i.coerceIn(0, 2)]
    return if (capital) s.replaceFirstChar { it.uppercase() } else s
}
