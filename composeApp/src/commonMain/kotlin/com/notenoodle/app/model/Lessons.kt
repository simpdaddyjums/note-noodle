package com.notenoodle.app.model

import androidx.compose.ui.graphics.Color

/** The levels on the lesson list, in play order. */
enum class Category(
    val id: String,
    val num: Int,
    val title: String,
    val subtitle: String,
    val color: Color,
    val isNewIdea: Boolean,
    /** Lessons are titled "Lesson 1: …" and build on each other, one or two new intervals at a time. */
    val numbered: Boolean,
) {
    DIATONIC("diatonic", 1, "C major", "Diatonic intervals, starting on C", Color(0xFFFF6B5E), isNewIdea = false, numbered = true),
    HARDER("harder", 2, "Let's make it harder!", "The full scale, with a new twist each lesson", Color(0xFF4D9DF7), isNewIdea = false, numbered = false),
    MINOR("minor", 3, "C minor", "The minor scale, starting on C", Color(0xFF1FA8A2), isNewIdea = false, numbered = true),
    CHROMATIC("chromatic", 4, "All twelve notes", "The last two black keys, then the whole chromatic scale", Color(0xFF8B7FF0), isNewIdea = false, numbered = true),
    CHROMATIC_HARDER("chromatic2", 5, "Twelve notes, harder!", "The chromatic scale, with a twist each lesson", Color(0xFFFF9B3D), isNewIdea = false, numbered = false);

    companion object {
        fun fromId(id: String?): Category? = entries.firstOrNull { it.id == id }
    }
}

/** What a lesson changes about the plain "C, then the other note" question. */
data class Mode(
    val reverse: Boolean = false,
    val octaves: Boolean = false,
    val instruments: Boolean = false,
) {
    val any: Boolean get() = reverse || octaves || instruments
}

enum class ConceptKind { REVERSE, OCTAVES, INSTRUMENTS, MIXED }

/** The "new idea" page shown before a harder lesson's intervals. */
data class Concept(
    val kind: ConceptKind,
    val title: String,
    val body: String,
    val demoTitle: String,
    val tip: String,
    val color: Color,
)

data class LessonKey(val category: Category, val num: Int) {
    val id: String get() = "${category.id}-$num"

    companion object {
        fun parse(id: String): LessonKey? {
            val dash = id.lastIndexOf('-')
            if (dash < 0) return null
            val cat = Category.fromId(id.substring(0, dash)) ?: return null
            val num = id.substring(dash + 1).toIntOrNull() ?: return null
            return LessonKey(cat, num)
        }
    }
}

data class Lesson(
    val key: LessonKey,
    val title: String,
    /** Intervals (semitones above C) asked in this lesson. */
    val semis: List<Int>,
    /** Intervals that are new in this lesson (taught first in the intro). */
    val fresh: List<Int>,
    /** One line under the title on the lesson list; empty for the C major lessons. */
    val subtitle: String = "",
    val mode: Mode = Mode(),
    val concept: Concept? = null,
) {
    /** Intervals the intro walks through: new ones first, then review. */
    val introOrder: List<Int> get() = fresh + semis.filter { it !in fresh }
    val category: Category get() = key.category
    val num: Int get() = key.num
}

object Lessons {
    private val STARTER = listOf(0, 5, 7, 12)

    private val DIATONIC = listOf(
        Lesson(LessonKey(Category.DIATONIC, 1), "Lesson 1: Tonic, 4th, 5th and octave", STARTER, STARTER),
        Lesson(LessonKey(Category.DIATONIC, 2), "Lesson 2: Add the 7th", listOf(0, 5, 7, 11, 12), listOf(11)),
        Lesson(LessonKey(Category.DIATONIC, 3), "Lesson 3: Add the 2nd", listOf(0, 2, 5, 7, 11, 12), listOf(2)),
        Lesson(LessonKey(Category.DIATONIC, 4), "Lesson 4: Add the 3rd and 6th", SEMIS, listOf(4, 9)),
    )

    private val REVERSE = Concept(
        ConceptKind.REVERSE, "Now in reverse",
        "This time the other note plays first, then C, then both together. Find the note that came before C.",
        "Try it: the same perfect 5th",
        "A 5th has the same feel whichever note comes first. Focus on how the two notes sound together.",
        Color(0xFF4D9DF7),
    )
    private val OCTAVES = Concept(
        ConceptKind.OCTAVES, "Any octave",
        "Each question picks a new octave: low, middle or high. Both notes stay in the same octave, and you still answer on the one-octave piano.",
        "Try it: a perfect 5th in three octaves",
        "Higher or lower, an interval keeps its feel. Focus on how the two notes sound together, not how high they are.",
        Color(0xFF4CC38A),
    )

    private val HARDER = listOf(
        Lesson(LessonKey(Category.HARDER, 1), "Reverse", SEMIS, SEMIS, subtitle = "The other note first, then C", mode = Mode(reverse = true), concept = REVERSE),
        Lesson(LessonKey(Category.HARDER, 2), "Octaves", SEMIS, SEMIS, subtitle = "A new octave every question", mode = Mode(octaves = true), concept = OCTAVES),
    )

    /**
     * The natural minor scale, built up the way C major was: its three flat notes one at a time over
     * the 5th and octave already known, then the whole scale, then major and minor side by side.
     */
    private val MINOR = listOf(
        Lesson(LessonKey(Category.MINOR, 1), "Lesson 1: Tonic, minor 3rd, 5th and octave", listOf(0, 3, 7, 12), listOf(3)),
        Lesson(LessonKey(Category.MINOR, 2), "Lesson 2: Add the minor 7th", listOf(0, 3, 7, 10, 12), listOf(10)),
        Lesson(LessonKey(Category.MINOR, 3), "Lesson 3: Add the minor 6th", listOf(0, 3, 7, 8, 10, 12), listOf(8)),
        Lesson(LessonKey(Category.MINOR, 4), "Lesson 4: The full minor scale", listOf(0, 2, 3, 5, 7, 8, 10, 12), emptyList()),
        Lesson(LessonKey(Category.MINOR, 5), "Lesson 5: Major or minor?", listOf(0, 3, 4, 8, 9, 10, 11, 12), emptyList()),
    )

    /** C minor already taught three black keys; this adds the other two, then mixes all twelve notes. */
    private val CHROMATIC = listOf(
        Lesson(LessonKey(Category.CHROMATIC, 1), "Lesson 1: Add the tritone", listOf(0, 3, 6, 8, 10, 12), listOf(6)),
        Lesson(LessonKey(Category.CHROMATIC, 2), "Lesson 2: Add the minor 2nd", listOf(0, 1, 3, 6, 8, 10, 12), listOf(1)),
        Lesson(LessonKey(Category.CHROMATIC, 3), "Lesson 3: Every key from C to G", listOf(0, 1, 2, 3, 4, 5, 6, 7), emptyList()),
        Lesson(LessonKey(Category.CHROMATIC, 4), "Lesson 4: Every key from G to high C", listOf(0, 7, 8, 9, 10, 11, 12), emptyList()),
        Lesson(LessonKey(Category.CHROMATIC, 5), "Lesson 5: The full chromatic scale", ALL_SEMIS, emptyList()),
    )

    private val CHROMATIC_HARDER = listOf(
        Lesson(LessonKey(Category.CHROMATIC_HARDER, 1), "Reverse", ALL_SEMIS, emptyList(), subtitle = "The other note first, then C", mode = Mode(reverse = true), concept = REVERSE),
        Lesson(LessonKey(Category.CHROMATIC_HARDER, 2), "Octaves", ALL_SEMIS, emptyList(), subtitle = "A new octave every question", mode = Mode(octaves = true), concept = OCTAVES),
    )

    private val ALL: Map<Category, List<Lesson>> = mapOf(
        Category.DIATONIC to DIATONIC, Category.HARDER to HARDER,
        Category.MINOR to MINOR, Category.CHROMATIC to CHROMATIC, Category.CHROMATIC_HARDER to CHROMATIC_HARDER,
    )

    fun of(category: Category): List<Lesson> = ALL.getValue(category)

    fun exists(key: LessonKey): Boolean = of(key.category).any { it.num == key.num }

    fun get(key: LessonKey): Lesson =
        of(key.category).firstOrNull { it.num == key.num } ?: of(key.category).first()

    fun all(): List<Lesson> = Category.entries.flatMap { of(it) }

    /** The lesson after [key] in play order, or null after the very last one. */
    fun next(key: LessonKey): Lesson? {
        val all = all()
        val i = all.indexOfFirst { it.key == key }
        return if (i < 0 || i + 1 >= all.size) null else all[i + 1]
    }

    /** "Add the 7th" for a C major lesson, the plain title otherwise. */
    fun shortTitle(lesson: Lesson): String =
        if (lesson.category.numbered) lesson.title.substringAfter(": ") else lesson.title
}
