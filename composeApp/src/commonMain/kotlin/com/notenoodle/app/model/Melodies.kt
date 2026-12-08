package com.notenoodle.app.model

import kotlin.random.Random

/**
 * The opening of a tune, written from its key note: [notes] are semitones above (or below) the key
 * note, [beats] how long each lasts. Every tune here is public domain (traditional, or written
 * before 1900; "Happy Birthday" since the 2016 settlement), so the app can be sold with them in it.
 */
data class Tune(
    val id: String, val title: String, val origin: String, val notes: List<Int>, val beats: List<Float>,
    /** A minor-key tune: [notes] count from its minor key note. */
    val minor: Boolean = false,
    /** The key (pitch class) it is played in when a level keeps every tune at home, 0 = C. */
    val home: Int = 0,
) {
    val low: Int get() = notes.min()
    val high: Int get() = notes.max()
}

private fun tune(id: String, title: String, origin: String, notes: String, beats: String, minor: Boolean = false, home: Int = 0): Tune {
    val n = notes.trim().split(Regex("\\s+")).map { it.toInt() }
    val b = beats.trim().split(Regex("\\s+")).map { it.toFloat() }
    require(n.size == b.size) { "$id: ${n.size} notes but ${b.size} beats" }
    return Tune(id, title, origin, n, b, minor, home)
}

/** Which keys a level may put a tune in. */
enum class KeyPool { C_ONLY, C_F_G, ANY }

data class MelodyLevel(
    val num: Int,
    val title: String,
    val subtitle: String,
    val tunes: List<Tune>,
    val keys: KeyPool,
    /** After the notes are found, ask which key the tune was in. */
    val askKey: Boolean,
    /** The first note is named as a head start (you still play it). */
    val giveFirst: Boolean,
    /** Set for the few tunes at the end of a lesson section; those are not in the Melodies list. */
    val section: Category? = null,
)

/** One tune placed in a key: [tonic] is the MIDI note of the key note. */
data class MelodyExercise(val tune: Tune, val tonic: Int, val keyOptions: List<Int>) {
    val key: Int get() = tonic.mod(12)
    val midis: List<Int> get() = tune.notes.map { tonic + it }
    fun noteName(midi: Int): String = AutoConfig(key = key, scale = if (tune.minor) ScaleKind.NATURAL_MINOR else ScaleKind.MAJOR).noteName(midi)
    /** "C major", "A minor". */
    val keyName: String get() = KEY_NAMES[key] + if (tune.minor) " minor" else " major"
}

object MelodyBook {
    /** The piano on the melody screen: C4 up to E5, the same ten white keys whatever the key. */
    const val LOW = 60
    const val HIGH = 76
    const val PER_LESSON = 5

    // ---- Easy: eight to fourteen notes, in C, F or G ----
    private val TWINKLE = tune("twinkle", "Twinkle, Twinkle, Little Star", "French melody, 1761", "0 0 7 7 9 9 7 5 5 4 4 2 2 0", "1 1 1 1 1 1 2 1 1 1 1 1 1 2")
    private val MARY = tune("mary", "Mary Had a Little Lamb", "Lowell Mason, 1830s", "4 2 0 2 4 4 4 2 2 2 4 7 7", "1 1 1 1 1 1 2 1 1 2 1 1 2")
    private val FRERE_JACQUES = tune("jacques", "Frère Jacques", "French round, 1700s", "0 2 4 0 0 2 4 0 4 5 7 4 5 7", "1 1 1 1 1 1 1 1 1 1 2 1 1 2")
    private val LIGHTLY = tune("lightly", "Lightly Row", "German folk song, 1800s", "7 4 4 5 2 2 0 2 4 5 7 7 7", "1 1 2 1 1 2 1 1 1 1 1 1 2")
    private val LONDON = tune("london", "London Bridge", "English nursery rhyme, 1700s", "7 9 7 5 4 5 7 2 4 5 4 5 7", "1.5 0.5 1 1 1 1 2 1 1 2 1 1 2")
    private val ROW = tune("row", "Row, Row, Row Your Boat", "American round, 1852", "0 0 0 2 4 4 2 4 5 7", "1.5 1.5 1 0.5 1.5 1 0.5 1 0.5 3")
    private val CLAIR = tune("clair", "Au clair de la lune", "French folk song, 1700s", "0 0 0 2 4 2 0 4 2 2 0", "1 1 1 1 2 2 1 1 1 1 4")
    private val BIRTHDAY = tune("birthday", "Happy Birthday to You", "Hill sisters' melody, 1893", "-5 -5 -3 -5 0 -1 -5 -5 -3 -5 2 0", "0.75 0.25 1 1 1 2 0.75 0.25 1 1 1 2")
    private val MACDONALD = tune("macdonald", "Old MacDonald Had a Farm", "Traditional, 1700s", "0 0 0 -5 -3 -3 -5 4 4 2 2 0", "1 1 1 1 1 1 2 1 1 1 1 4")
    private val ODE = tune("ode", "Ode to Joy", "Beethoven, 1824", "4 4 5 7 7 5 4 2 0 0 2 4", "1 1 1 1 1 1 1 1 1 1 1 1")
    private val DECK = tune("deck", "Deck the Halls", "Welsh carol melody, 1700s", "7 5 4 2 0 2 4 0", "1.5 0.5 1 1 1 1 1 1")
    private val CLEMENTINE = tune("clementine", "Oh My Darling, Clementine", "American ballad, 1884", "0 0 0 -5 4 4 4 0", "0.75 0.25 1 1 0.75 0.25 1 1")
    private val AMAZING = tune("amazing", "Amazing Grace", "\"New Britain\", 1829", "-5 0 4 0 4 2 0 -3 -5", "1 2 0.5 0.5 2 1 2 1 2")
    private val NACHTMUSIK = tune("nachtmusik", "Eine kleine Nachtmusik", "Mozart, 1787", "0 -5 0 -5 0 -5 0 4 7", "1.5 0.5 1.5 0.5 0.5 0.5 0.5 0.5 2")
    private val BRIDAL = tune("bridal", "Bridal Chorus (Here Comes the Bride)", "Richard Wagner, 1850", "-5 0 0 0 -5 2 -1 0", "1 0.75 0.25 2 1 0.75 0.25 2")

    // ---- Medium: ten to seventeen notes, any major key ----
    private val BUNS = tune("buns", "Hot Cross Buns", "English street cry, 1700s", "4 2 0 4 2 0 0 0 0 0 2 2 2 2 4 2 0", "1 1 2 1 1 2 0.5 0.5 0.5 0.5 0.5 0.5 0.5 0.5 1 1 2")
    private val JINGLE = tune("jingle", "Jingle Bells", "James Pierpont, 1857", "4 4 4 4 4 4 4 7 0 2 4", "1 1 2 1 1 2 1 1 1.5 0.5 4")
    private val SILENT = tune("silent", "Silent Night", "Franz Gruber, 1818", "7 9 7 4 7 9 7 4 14 14 11 12 12 7", "1.5 0.5 1 3 1.5 0.5 1 3 2 1 3 2 1 3")
    private val AULD = tune("auld", "Auld Lang Syne", "Scottish folk melody, 1700s", "-5 0 0 0 4 2 0 2 4 0 0 4 7 9", "1 1.5 0.5 1 1 1.5 0.5 1 1 1.5 0.5 1 1 3")
    private val BRAHMS = tune("lullaby", "Brahms' Lullaby", "Johannes Brahms, 1868", "4 4 7 4 4 7 4 7 12 11 9 9 7", "0.5 0.5 1.5 0.5 0.5 1.5 0.5 0.5 1 1.5 0.5 1 2")
    private val SURPRISE = tune("surprise", "Surprise Symphony", "Joseph Haydn, 1791", "0 0 4 4 7 7 4 5 5 2 2 -1 -1 -5", "0.5 0.5 0.5 0.5 0.5 0.5 1 0.5 0.5 0.5 0.5 0.5 0.5 1")
    private val CANCAN = tune("cancan", "Can-Can (Orpheus in the Underworld)", "Jacques Offenbach, 1858", "0 2 5 4 2 7 7 7 9 4 5 2 2", "1.5 0.375 0.375 0.375 0.375 0.75 0.75 0.375 0.375 0.375 0.375 0.75 0.75")
    private val DONNA = tune("donna", "La donna è mobile (Rigoletto)", "Giuseppe Verdi, 1851", "7 7 7 11 9 5 5 5 5 9 7 4", "0.5 0.5 0.5 0.75 0.25 1 0.5 0.5 0.5 0.75 0.25 1")
    private val SIMPLE_GIFTS = tune("gifts", "Simple Gifts", "Joseph Brackett, 1848", "-5 -5 0 0 2 4 0 4 5 7 7 5 4", "0.5 0.5 1 0.5 0.5 0.5 0.5 0.5 0.5 1 0.5 0.5 2")
    private val ALOUETTE = tune("alouette", "Alouette", "French-Canadian folk song, 1800s", "0 2 4 4 2 0 2 4 0 -5", "1.5 0.5 1 1 0.5 0.5 0.5 0.5 1 1")
    private val RHODY = tune("rhody", "Go Tell Aunt Rhody", "Melody by Rousseau, 1752", "4 4 2 0 0 2 2 5 4 2", "1 0.5 0.5 1 1 1 0.5 0.5 1 2")
    private val WILLIAM_TELL = tune("tell", "William Tell Overture", "Gioachino Rossini, 1829", "-5 -5 -5 -5 -5 -5 -5 -5 0 2 4", "0.25 0.25 0.5 0.25 0.25 0.5 0.25 0.25 0.5 0.5 1")
    private val OVERTURE_1812 = tune("1812", "1812 Overture", "Tchaikovsky, 1880", "-5 0 2 4 2 0 2 4 0 0", "0.5 0.5 0.5 0.5 0.5 0.5 0.5 1 1 2")

    // ---- Hard: fifteen notes and up, any key, major or minor ----
    private val TWINKLE_3 = tune("twinkle3", "Twinkle, Twinkle, Little Star", "French melody, 1761", "0 0 7 7 9 9 7 5 5 4 4 2 2 0 7 7 5 5 4 4 2", "1 1 1 1 1 1 2 1 1 1 1 1 1 2 1 1 1 1 1 1 2")
    private val ODE_LONG = tune("odelong", "Ode to Joy", "Beethoven, 1824", "4 4 5 7 7 5 4 2 0 0 2 4 4 2 2", "1 1 1 1 1 1 1 1 1 1 1 1 1.5 0.5 2")
    private val SAINTS = tune("saints", "When the Saints Go Marching In", "American spiritual, 1800s", "0 4 5 7 0 4 5 7 0 4 5 7 4 0 4 2", "1 1 1 3 1 1 1 3 1 1 1 2 1 1 1 3")
    private val SUSANNA = tune("susanna", "Oh! Susanna", "Stephen Foster, 1848", "0 2 4 7 7 9 7 4 0 2 4 4 2 0 2", "0.5 0.5 1 1 1.5 0.5 1 1 1.5 0.5 1 1 1 1 3")
    private val MINUET = tune("minuet", "Minuet in G", "Christian Petzold, 1725", "7 0 2 4 5 7 0 0 9 5 7 9 10 12 0 0", "1 0.5 0.5 0.5 0.5 1 1 1 1 0.5 0.5 0.5 0.5 1 1 1")
    private val JESU = tune("jesu", "Jesu, Joy of Man's Desiring", "J. S. Bach, 1723", "0 2 4 7 5 5 9 7 7 12 11 12 7 4 0", "0.7 0.7 0.7 0.7 0.7 0.7 0.7 0.7 0.7 0.7 0.7 0.7 0.7 0.7 1.4")
    private val GREENSLEEVES_LONG = tune("greensleeveslong", "Greensleeves", "English folk song, 1500s", "0 3 5 7 8 7 5 2 -2 0 2 3 0 0 -1 0 2 -1 -5", "1 2 1 1.5 0.5 1 2 1 1.5 0.5 1 2 1 1.5 0.5 1 2 1 3", minor = true)
    private val DRUNKEN_LONG = tune("sailorlong", "Drunken Sailor", "Sea shanty, 1800s", "7 7 7 7 7 7 7 0 3 7 7 7 7 7 7 7 7 0 3 7", "1 0.5 0.5 1 0.5 0.5 1 1 1 1 1 0.5 0.5 1 0.5 0.5 1 1 1 1", minor = true)
    private val FUR_ELISE = tune("elise", "Für Elise", "Beethoven, 1810", "7 6 7 6 7 2 5 3 0 -9 -5 0 2 -5 -1 2 3", "0.5 0.5 0.5 0.5 0.5 0.5 0.5 0.5 1.5 0.5 0.5 0.5 1.5 0.5 0.5 0.5 1.5", minor = true, home = 9)

    // ---- The few tunes at the end of each lesson section (in C, short enough for the piano's range) ----
    private val GOD_REST = tune("godrest", "God Rest Ye Merry, Gentlemen", "English carol, 1700s", "0 0 7 7 5 3 2 0", "1 1 1 1 1 1 1 2", minor = true)
    private val DRUNKEN = tune("sailor", "Drunken Sailor", "Sea shanty, 1800s", "7 7 7 7 7 7 7 0 3 7", "1 0.5 0.5 1 0.5 0.5 1 1 1 1", minor = true)
    private val GREENSLEEVES = tune("greensleeves", "Greensleeves", "English folk song, 1500s", "0 3 5 7 8 7 5 2", "1 2 1 1.5 0.5 1 2 1", minor = true)
    private val HABANERA = tune("habanera", "Habanera (Carmen)", "Georges Bizet, 1875", "12 11 10 10 9 8 7", "0.75 0.25 0.5 0.5 0.75 0.25 1", minor = true)
    private val ENTERTAINER = tune("entertainer", "The Entertainer", "Scott Joplin, 1902", "2 3 4 12 4 12 4 12", "0.5 0.5 0.5 1 0.5 1 0.5 2.5")
    private val JOY_WORLD = tune("joyworld", "Joy to the World", "Lowell Mason, 1839", "12 11 9 7 5 4 2 0", "1.5 1.125 0.375 2.25 0.75 1.5 1.5 2.25")

    private val ITSY = tune("itsy", "The Itsy Bitsy Spider", "American nursery rhyme, 1900s", "-5 0 0 0 2 4 4 4 2 0 2 4 0", "0.5 1 1 0.5 0.5 1.5 0.5 1 0.5 0.5 0.5 0.5 2")
    private val AMERICA = tune("america", "God Save the King (America)", "British anthem, 1744", "0 0 2 -1 0 2 4 4 5 4 2 0", "1.5 0.5 1 1.5 0.5 1 1.5 0.5 1 1.5 0.5 1")
    private val JOY_EASY = tune("joyworldeasy", "Joy to the World", "Lowell Mason, 1839", "12 11 9 7 5 4 2 0", "1.5 1.125 0.375 2.25 0.75 1.5 1.5 2.25")
    private val YANKEE = tune("yankee", "Yankee Doodle", "American, 1700s", "0 0 2 4 0 4 2 0 0 2 4 0 -1 -5", "1 1 1 1 1 1 1 2 1 1 1 1 1 2")
    private val WISH = tune("wish", "We Wish You a Merry Christmas", "English carol, 1500s", "-5 0 0 2 0 -1 -3 -3 -3 2 2 4 2 0 -1 -5", "1 1 0.5 0.5 0.5 0.5 1 1 1 1 0.5 0.5 0.5 0.5 1 1")
    private val JINGLE_LONG = tune("jinglelong", "Jingle Bells", "James Pierpont, 1857", "4 4 4 4 4 4 4 7 0 2 4 5 5 5 5 5 4 4 4 4 2 2 4 2 7", "1 1 2 1 1 2 1 1 1.5 0.5 4 1 1 1.5 0.5 1 1 1 0.5 0.5 1 1 1 2 2")
    private val FIFTH = tune("fifth", "Beethoven's Fifth Symphony", "Beethoven, 1808", "7 7 7 3 5 5 5 2 7 7 7 3", "0.5 0.5 0.5 3 0.5 0.5 0.5 3 0.5 0.5 0.5 3", minor = true)

    private val EASY = listOf(TWINKLE, MARY, FRERE_JACQUES, LIGHTLY, LONDON, ROW, CLAIR, BIRTHDAY, MACDONALD, ODE, DECK, CLEMENTINE, AMAZING, NACHTMUSIK, BRIDAL, ITSY, AMERICA, JOY_EASY)
    private val MEDIUM = listOf(BUNS, JINGLE, SILENT, AULD, BRAHMS, SURPRISE, CANCAN, DONNA, SIMPLE_GIFTS, ALOUETTE, RHODY, WILLIAM_TELL, OVERTURE_1812, YANKEE, WISH)
    private val HARD = listOf(TWINKLE_3, ODE_LONG, SAINTS, SUSANNA, MINUET, JESU, GREENSLEEVES_LONG, DRUNKEN_LONG, FUR_ELISE, BUNS, JINGLE_LONG, FIFTH)

    /** Three difficulties. Every lesson is five random tunes from the pool, each in a random key, and the key is always asked. */
    val LEVELS: List<MelodyLevel> = listOf(
        MelodyLevel(1, "Easy", "Eight to fourteen notes in C, F or G", EASY, KeyPool.C_F_G, askKey = true, giveFirst = false),
        MelodyLevel(2, "Medium", "Ten to seventeen notes, any major key", MEDIUM, KeyPool.ANY, askKey = true, giveFirst = false),
        MelodyLevel(3, "Hard", "Longer tunes, major and minor keys", HARD, KeyPool.ANY, askKey = true, giveFirst = false),
    )

    /**
     * A few tunes at the end of each lesson section that use only that section's notes, in C
     * (Für Elise stays in A minor). Numbered 100 + the section's number.
     */
    val SECTION_LEVELS: List<MelodyLevel> = listOf(
        MelodyLevel(101, "Melodies in C major", "Tunes that use only the notes of C major", listOf(TWINKLE, ODE, MARY, FRERE_JACQUES), KeyPool.C_ONLY, askKey = false, giveFirst = true, section = Category.DIATONIC),
        MelodyLevel(102, "Melodies that leap", "Tunes that run down the scale and jump a whole octave", listOf(JOY_WORLD, BRAHMS, JESU, CANCAN), KeyPool.C_ONLY, askKey = false, giveFirst = true, section = Category.HARDER),
        MelodyLevel(103, "Melodies in C minor", "Tunes in a minor key", listOf(GOD_REST, DRUNKEN_LONG, GREENSLEEVES), KeyPool.C_ONLY, askKey = false, giveFirst = true, section = Category.MINOR),
        MelodyLevel(104, "Melodies with black keys", "Tunes that need notes outside the scale", listOf(FUR_ELISE, HABANERA, ENTERTAINER), KeyPool.C_ONLY, askKey = false, giveFirst = true, section = Category.CHROMATIC),
    )

    fun sectionLevel(cat: Category): MelodyLevel? = SECTION_LEVELS.firstOrNull { it.section == cat }

    fun level(num: Int): MelodyLevel = (LEVELS + SECTION_LEVELS).firstOrNull { it.num == num } ?: LEVELS.first()

    /** Every tune in the book, once, for the credits. */
    val ALL_TUNES: List<Tune> get() = (LEVELS + SECTION_LEVELS).flatMap { it.tunes }.distinctBy { it.title }

    /** Key notes (as MIDI) that keep the whole tune on the screen's piano. */
    private fun fits(tune: Tune, pitchClasses: Collection<Int>): List<Int> =
        (LOW - 12..HIGH).filter { it.mod(12) in pitchClasses && it + tune.low >= LOW && it + tune.high <= HIGH }

    /** One lesson: [PER_LESSON] different tunes from the level, each in a key the level allows. */
    fun deal(level: MelodyLevel, random: Random = Random.Default): List<MelodyExercise> {
        var prevKey = -1
        return level.tunes.shuffled(random).take(PER_LESSON).map { tune ->
            val allowed = when (level.keys) {
                KeyPool.C_ONLY -> listOf(tune.home)
                KeyPool.C_F_G -> listOf(0, 5, 7)
                KeyPool.ANY -> (0..11).toList()
            }
            val places = fits(tune, allowed).ifEmpty { fits(tune, (0..11).toList()) }
            // a different key from the tune before, when there is a choice
            val tonic = (places.filter { it.mod(12) != prevKey }.ifEmpty { places }).random(random)
            prevKey = tonic.mod(12)
            MelodyExercise(tune, tonic, keyOptions(tonic.mod(12), level.keys, random))
        }
    }

    /** The choices for "which key?": the right one plus its neighbours; the real key is always among them. */
    private fun keyOptions(key: Int, pool: KeyPool, random: Random): List<Int> {
        val base = when (pool) {
            KeyPool.C_ONLY -> listOf(key)
            KeyPool.C_F_G -> listOf(0, 5, 7)
            KeyPool.ANY -> {
                val near = listOf((key + 7).mod(12), (key + 5).mod(12))
                val far = (0..11).filter { it != key && it !in near }.random(random)
                near + far + key
            }
        }
        return (if (key in base) base else base.drop(1) + key).distinct().sorted()
    }
}

/** A finished melody lesson's best result: tunes found with no wrong answers, out of how many. */
data class MelodyBest(val clean: Int, val total: Int) {
    fun encode(): String = "$clean/$total"

    companion object {
        fun decode(s: String?): MelodyBest? {
            val p = s?.split('/') ?: return null
            if (p.size != 2) return null
            return MelodyBest(p[0].toIntOrNull() ?: return null, p[1].toIntOrNull() ?: return null)
        }
    }
}
