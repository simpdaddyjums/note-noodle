package com.notenoodle.app.model

/** One piece of practice advice shown when a lesson ends. */
data class Tip(val title: String, val body: String)

/**
 * Shown one per finished lesson, in order, then around again. The first ones are about
 * using your own voice, because singing an interval is the fastest way to own it.
 */
val TIPS: List<Tip> = listOf(
    Tip("Sing it back", "After the piano plays the two notes, sing them. Use the number (“one, five”) or the solfège name (“Do, Sol”). Your own voice is the strongest link your ear can make."),
    Tip("Hum the home note", "Before you answer, hum C. Then the second note is a distance from a sound inside you, not just a sound outside."),
    Tip("Say the name out loud", "When you hear it, say “fifth” or “Sol” before you tap. Hearing and saying together make the memory stick twice as fast."),
    Tip("Sing before you tap", "Try to sing the answer, then press the key to check. Being wrong out loud is exactly how your voice and ear learn."),
    Tip("Walk up to it", "If a jump is hard, sing the scale up to it: Do, Re, Mi, Fa, Sol. Counting steps with your voice is slow at first and automatic later."),
    Tip("Borrow a song", "Each interval opens a tune you know. Sing the first two notes of that song and the interval lives in your head for free."),
    Tip("Match before you measure", "If you cannot sing the second note, sing the first one until it matches the piano, then move. Matching pitch comes before judging distance."),
    Tip("Feel it, then name it", "Listen to the two notes together and notice the feel: smooth, hollow, bright, crunchy. Put the name on the feel, not on the math."),
    Tip("Short and often", "Ten minutes a day trains an ear far better than an hour on Sunday. Stop while it still feels easy."),
    Tip("Change the sound", "Pick a different instrument on the Piano screen for a round. An interval that survives a new sound is really learned."),
    Tip("Practice away from the app", "Hum any note, then try to sing a 5th above it. Check it on the piano later. Practice you can do in the car counts double."),
    Tip("Replay the tutorial", "The booklet button on a lesson, or at the top of one, replays the sounds and words. A second listen a day later is worth more than the first."),
)
