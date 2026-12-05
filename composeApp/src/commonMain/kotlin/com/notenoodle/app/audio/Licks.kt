package com.notenoodle.app.audio


/**
 * Short, well-known tunes for the app's opening and for a press-and-hold: each one a complete
 * little phrase of around three seconds, played at an unhurried pace.
 *
 * Everything here is safe to ship in a paid app: the melodies are public domain (traditional, or
 * composers who died long enough ago), and the rock, blues, jazz and hip-hop entries are
 * genre idioms (a boogie bass, a shuffle riff, a ii-V-I, a lo-fi chord loop) rather than any
 * particular song, since specific modern riffs are still under copyright.
 *
 * Notation: tokens separated by spaces; "E5" plays a note for the default length, "E5:300" for
 * 300 ms, "C4+E4+G4:400" plays a chord, "-:150" rests.
 */
data class Lick(val name: String, val origin: String, val notes: String, val step: Long = 240)

val LICKS: List<Lick> = listOf(
    // --- classical ---
    Lick("Für Elise", "Beethoven, 1810", "E5 D#5 E5 D#5 E5 B4 D5 C5 >A4:600", 230),
    Lick("Ode to Joy", "Beethoven, 1824", ">E4 E4 F4 G4 >G4 F4 E4 D4 >C4 C4 D4 E4 >E4:300 D4:100 D4:500", 200),
    Lick("Symphony No. 5", "Beethoven, 1808", ">G4:200 G4:200 G4:200 D#4:1000 -:200 >F4:200 F4:200 F4:200 D4:1200"),
    Lick("Moonlight Sonata", "Beethoven, 1801", "G#3 C#4 E4 G#3 C#4 E4 G#3 C#4 E4 G#3 C#4 E4", 240),
    Lick("The Entertainer", "Scott Joplin, 1902", "D4:150 D#4:150 E4:150 >C5:300 E4:150 >C5:300 E4:150 >C5:700"),
    Lick("Maple Leaf Rag", "Scott Joplin, 1899", "E4:130 F#4:130 G4:130 A4:130 B4:130 C5:130 D5:130 E5:130 D#5:130 >E5:260 D5:130 E5:260 C5:130 E5:260 B4:130 >E5:450"),
    Lick("Canon in D", "Pachelbel, c. 1680", "D4+F#4+A4:330 A3+C#4+E4:330 B3+D4+F#4:330 F#3+A3+C#4:330 G3+B3+D4:330 D4+F#4+A4:330 G3+B3+D4:330 A3+C#4+E4:330 >D4+F#4+A4:700"),
    Lick("Prelude in C", "J. S. Bach, 1722", "C4 E4 G4 C5 E5 G4 C5 E5 C4 E4 G4 C5 E5 G4 C5 E5", 200),
    Lick("Toccata and Fugue in D minor", "J. S. Bach, c. 1704", ">A5:140 G5:140 A5:700 -:150 G5:130 F5:130 E5:130 D5:130 C#5:350 >D5:800"),
    Lick("Jesu, Joy of Man's Desiring", "J. S. Bach, 1723", "G4 A4 B4 D5 C5 C5 E5 D5 D5 G5 F#5 G5 D5 B4 G4", 220),
    Lick("Minuet in G", "Petzold, c. 1725", ">D5:440 G4:220 A4:220 B4:220 C5:220 >D5:440 G4:440 G4:440"),
    Lick("Eine kleine Nachtmusik", "Mozart, 1787", ">G4:280 -:140 D4:280 -:140 G4:140 D4:140 G4:140 B4:140 >D5:600"),
    Lick("Rondo alla Turca", "Mozart, 1783", "B4:140 A4:140 G#4:140 A4:140 >C5:560 D5:140 C5:140 B4:140 C5:140 >E5:600"),
    Lick("Spring", "Vivaldi, 1725", ">E5:220 G#5:220 G#5:220 G#5:220 F#5:110 E5:110 >B5:660 B5:220 A5:110 G#5:110 F#5:220 E5:600"),
    Lick("Bridal Chorus", "Wagner, 1850", "G4:300 >C5:450 C5:150 C5:600 G4:300 >D5:450 B4:150 C5:600"),
    Lick("Ride of the Valkyries", "Wagner, 1856", "B3:110 F#4:330 B3:110 >D4:600 B3:110 D4:330 B3:110 >F#4:600 D4:110 F#4:330 D4:110 >B4:700"),
    Lick("The Blue Danube", "Johann Strauss II, 1866", "D4:300 F#4:300 A4:300 >A4:600 -:150 A5:300 >A5:600 -:150 F#5:300 >F#5:600"),
    Lick("William Tell Overture", "Rossini, 1829", "G4:130 G4:130 >G4:260 G4:130 G4:130 >G4:260 G4:130 G4:130 G4:130 C5:130 E5:130 >G5:130 E5:130 C5:130 >G4:520"),
    Lick("In the Hall of the Mountain King", "Grieg, 1875", "B3 C#4 D4 E4 F#4 D4 >F#4:400 F4 C#4 >F4:400 E4 C4 >E4:500", 200),
    Lick("Morning Mood", "Grieg, 1875", "G#4 E4 D#4 C#4 D#4 E4 G#4 E4 D#4 C#4 D#4 E4 >G#4:600", 220),
    Lick("Swan Lake", "Tchaikovsky, 1876", ">B4:700 E5:350 F#5:175 G5:175 A5:175 B5:175 G5:350 >E5:700"),
    Lick("Hungarian Dance No. 5", "Brahms, 1869", ">A4:250 C5:250 B4:250 A4:250 G#4:250 A4:500 >E5:700"),
    Lick("Brahms' Lullaby", "Brahms, 1868", "E4:260 E4:260 >G4:780 E4:260 E4:260 >G4:780"),
    Lick("Promenade", "Mussorgsky, 1874", ">G4:230 F4:230 A#4:230 C5:230 F5:230 D5:230 >C5:460 F5:230 D5:230 A#4:230 C5:230 G4:230 >F4:600"),
    Lick("Flight of the Bumblebee", "Rimsky-Korsakov, 1900", "E5:120 D#5:120 D5:120 C#5:120 C5:120 B4:120 A#4:120 A4:120 G#4:120 G4:120 F#4:120 F4:120 E4:120 F4:120 F#4:120 G4:120 G#4:120 A4:120 A#4:120 B4:120 C5:120 C#5:120 D5:120 D#5:120 >E5:500"),
    Lick("Also sprach Zarathustra", "Richard Strauss, 1896", "C4:700 G4:700 >C5:900 E5:300 >D#5:900"),
    Lick("Gymnopédie No. 1", "Satie, 1888", "F#5:350 A5:350 G5:350 F#5:350 C#5:350 B4:350 C#5:350 D5:350 >A4:700"),
    Lick("Carol of the Bells", "Leontovych, 1914", ">B4:270 A4:135 B4:135 G4:270 >B4:270 A4:135 B4:135 G4:270 >B4:270 A4:135 B4:135 G4:270 >B4:270 A4:135 B4:135 G4:600"),
    Lick("Korobeiniki", "traditional, Russia", ">E5:220 B4:110 C5:110 D5:220 C5:110 B4:110 >A4:220 A4:110 C5:110 E5:220 D5:110 C5:110 >B4:330 C5:110 D5:220 E5:220 C5:220 A4:220 >A4:450"),
    Lick("Chopsticks", "Euphemia Allen, 1877", "F4+G4 F4+G4 F4+G4 F4+G4 F4+G4 F4+G4 E4+G4 E4+G4 E4+G4 E4+G4 E4+G4 E4+G4 >C4+C5:500", 160),
    // --- traditional and folk ---
    Lick("Twinkle, Twinkle", "traditional", ">C4 C4 G4 G4 A4 A4 >G4:420 F4 F4 E4 E4 D4 D4 >C4:520", 210),
    Lick("Happy Birthday", "traditional", "G4:150 G4:150 >A4:300 G4:300 C5:300 >B4:600 G4:150 G4:150 >A4:300 G4:300 D5:300 >C5:600"),
    Lick("When the Saints Go Marching In", "traditional", "C4:230 E4:230 F4:230 >G4:800 -:120 C4:230 E4:230 F4:230 >G4:800"),
    Lick("Greensleeves", "traditional", "A4:220 >C5:440 D5:220 E5:330 F5:110 E5:220 >D5:440 B4:600"),
    Lick("Amazing Grace", "traditional", "G4:280 >C5:560 E5:190 C5:190 E5:560 D5:280 >C5:560 A4:280 >G4:700"),
    Lick("Scarborough Fair", "traditional", ">A4:330 A4:330 E5:330 E5:330 >E5:330 B4:165 C5:165 B4:330 >A4:700"),
    Lick("Frère Jacques", "traditional", ">C4 D4 E4 C4 >C4 D4 E4 C4 >E4 F4 G4:420 >E4 F4 G4:420", 210),
    Lick("Yankee Doodle", "traditional", ">C4 C4 D4 E4 >C4 E4 D4:400 >C4 C4 D4 E4 >C4:400 B3:500", 200),
    Lick("Oh! Susanna", "Stephen Foster, 1848", "C4:115 D4:115 >E4:230 G4:230 G4:230 A4:230 >G4:230 E4:230 C4:230 D4:230 >E4:230 E4:230 D4:230 C4:230 >D4:600"),
    Lick("Camptown Races", "Stephen Foster, 1850", ">G4:220 G4:220 E4:220 G4:220 A4:220 G4:220 >E4:440 E4:220 >D4:660 E4:220 >D4:660"),
    Lick("House of the Rising Sun", "traditional", "A3+C4+E4:340 C4+E4+G4:340 D4+F#4+A4:340 F4+A4+C5:340 A3+C4+E4:340 C4+E4+G4:340 E4+G#4+B4:340 >A3+C4+E4:700"),
    Lick("Jingle Bells", "traditional", ">E4 E4 E4:400 >E4 E4 E4:400 >E4 G4 C4:300 D4:100 >E4:800", 200),
    Lick("Silent Night", "traditional", ">G4:400 A4:130 G4:270 >E4:800 >G4:400 A4:130 G4:270 >E4:800"),
    Lick("Auld Lang Syne", "traditional", "G3:210 >C4:320 B3:110 C4:210 E4:210 >D4:320 C4:110 D4:210 E4:210 >C4:320 C4:110 E4:210 G4:210 >A4:650"),
    Lick("Mary Had a Little Lamb", "traditional", ">E4 D4 C4 D4 >E4 E4 E4:450 >D4 D4 D4:450 >E4 G4 G4:550", 190),
    Lick("Old MacDonald", "traditional", ">C4 C4 C4 G3 >A3 A3 G3:500 >E4 E4 D4 D4 >C4:600", 230),
    Lick("London Bridge", "traditional", ">G4:300 A4:100 G4:200 F4:200 >E4:200 F4:200 G4:400 >D4:200 E4:200 F4:400 >E4:200 F4:200 G4:400"),
    Lick("Row, Row, Row Your Boat", "traditional", ">C4:400 C4:400 C4:270 D4:130 >E4:400 E4:270 D4:130 E4:270 F4:130 >G4:800"),
    Lick("Deck the Halls", "traditional", ">G4:300 F4:100 E4:200 D4:200 >C4:200 D4:200 E4:200 C4:200 D4:100 E4:100 F4:100 D4:100 >E4:300 D4:100 C4:200 B3:200 >C4:600"),
    Lick("Joy to the World", "Handel / Mason, 1839", ">C5:400 B4:300 A4:100 G4:600 F4:200 >E4:400 D4:400 >C4:600"),
    Lick("We Wish You a Merry Christmas", "traditional", "C4:200 >F4:200 F4:100 G4:100 F4:100 E4:100 >D4:200 D4:200 D4:200 >G4:200 G4:100 A4:100 G4:100 F4:100 >E4:200 C4:500"),
    Lick("The Star-Spangled Banner", "J. S. Smith, c. 1773", "G4:250 E4:250 >C4:500 E4:500 G4:500 >C5:900"),
    Lick("Take Me Out to the Ball Game", "Albert Von Tilzer, 1908", ">C5:440 C4:220 A4:220 G4:220 E4:220 >G4:660 D4:660"),
    Lick("Sakura", "traditional, Japan", ">A4:360 A4:360 B4:720 >A4:360 A4:360 B4:720"),
    Lick("La Cucaracha", "traditional, Mexico", "C4:110 C4:110 C4:110 >F4:340 A4:340 C4:110 C4:110 C4:110 >F4:340 A4:340 >F4:150 F4:150 E4:150 E4:150 D4:150 D4:150 >C4:500"),
    // --- genre idioms (no particular song) ---
    Lick("Boogie-woogie bass", "blues idiom", ">C3:230 E3:230 G3:230 A3:230 >A#3:230 A3:230 G3:230 E3:230 >C3+E4+G4+A#4:700"),
    Lick("Rock and roll shuffle", "rock idiom", ">C4+G4:300 C4+G4:150 C4+A4:300 C4+A4:150 >C4+A#4:300 C4+A#4:150 C4+A4:300 C4+A4:150 >C4+E4+G4:700"),
    Lick("Jazz ii-V-I", "jazz idiom", "D4:150 F4:150 A4:150 >C5:150 B4:150 G4:150 F4:150 D4:150 E4:150 G4:150 B4:150 >D5:150 C5:150 A4:150 G4:150 E4:150 >C4+E4+G4+B4:900"),
    Lick("Lo-fi piano loop", "hip-hop idiom", ">F3+A3+C4+E4:450 A4:120 G4:120 E4:210 >E3+G3+B3+D4:450 B4:120 A4:120 G4:210 >D3+F3+A3+C4:450 A4:120 F4:120 D4:210 >C3+E3+G3+B3:700"),
    Lick("Ragtime stride", "ragtime idiom", ">C3:170 C4+E4+G4:170 G3:170 C4+E4+G4:170 >A3:170 C4+E4+A4:170 G3:170 C4+E4+G4:170 >F3:170 A3+C4+F4:170 G3:170 B3+D4+G4:170 >C3:170 C4+E4+G4:500"),
)

private val NOTE_INDEX = mapOf("C" to 0, "C#" to 1, "DB" to 1, "D" to 2, "D#" to 3, "EB" to 3, "E" to 4, "F" to 5, "F#" to 6, "GB" to 6, "G" to 7, "G#" to 8, "AB" to 8, "A" to 9, "A#" to 10, "BB" to 10, "B" to 11)

private fun midiOf(name: String): Int {
    val octave = name.takeLastWhile { it.isDigit() || it == '-' }.toInt()
    val pc = NOTE_INDEX.getValue(name.dropLast(octave.toString().length).uppercase())
    return 12 * (octave + 1) + pc
}

/**
 * Turns a lick into playable steps. [tempo] stretches every duration; the last note is held a touch
 * longer so the phrase settles instead of stopping dead. (A leading ">" in the notation is accepted
 * and ignored: the notes play at one level.)
 */
fun Lick.steps(tempo: Float = 1f): List<SoundStep> {
    val out = notes.trim().split(Regex("\\s+")).map { tok0 ->
        val tok = tok0.removePrefix(">")
        val (body, dur) = if (':' in tok) tok.substringBefore(':') to tok.substringAfter(':').toLong() else tok to step
        val midis = if (body == "-") emptyList() else body.split('+').map { midiOf(it) }
        SoundStep(midis, (dur * tempo).toLong())
    }
    if (out.isEmpty()) return out
    val last = out.last()
    return out.dropLast(1) + last.copy(holdMs = last.holdMs + 400)
}

/** Total length in ms, for the sanity check (around three seconds, never past four). */
fun Lick.lengthMs(): Long = steps().sumOf { it.holdMs }
