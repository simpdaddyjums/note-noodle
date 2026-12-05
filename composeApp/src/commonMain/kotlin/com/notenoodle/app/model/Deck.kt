package com.notenoodle.app.model

import kotlin.random.Random

/** One question: which interval, in which octave (−12, 0, +12 semitones) and on which instrument. */
data class Question(
    val semis: Int,
    val octave: Int,
    /** The instrument C plays on (only meaningful in the Instruments lessons). */
    val instrument: Instrument,
    /** The instrument the other note plays on; same as [instrument] outside the Instruments lessons. */
    val instrument2: Instrument = instrument,
) {
    fun encode(): String = "$semis:$octave:${instrument.id}:${instrument2.id}"

    companion object {
        fun decode(s: String): Question? {
            val p = s.split(':')
            if (p.size !in 3..4) return null
            val inst = Instrument.fromId(p[2])
            return Question(p[0].toIntOrNull() ?: return null, p[1].toIntOrNull() ?: return null, inst, if (p.size == 4) Instrument.fromId(p[3]) else inst)
        }
    }
}

/** The instruments the Instruments and Mix it up levels rotate through. */
val LESSON_INSTRUMENTS: List<Instrument> = listOf(Instrument.PIANO, Instrument.FLUTE, Instrument.GUITAR, Instrument.SYNTH)

object DeckBuilder {
    private const val TONIC_WEIGHT = 0.35

    /**
     * One lesson's question order: every interval in the lesson at least once (when there
     * are enough questions), extra picks weighted so the tonic is rarer, shuffled with no
     * back-to-back repeats. Octave and instrument are picked per question when the category
     * calls for them, never the same twice in a row.
     */
    fun build(
        pool: List<Int>,
        mode: Mode,
        total: Int,
        defaultInstrument: Instrument,
        random: Random = Random.Default,
    ): List<Question> {
        val deck = if (pool.size <= total) pool.toMutableList() else mutableListOf()
        val weights = pool.map { if (it == 0) TONIC_WEIGHT else 1.0 }
        val sum = weights.sum()
        while (deck.size < total) {
            var roll = random.nextDouble() * sum
            var pick = pool.last()
            for (i in pool.indices) {
                roll -= weights[i]
                if (roll < 0) { pick = pool[i]; break }
            }
            deck += pick
        }
        deck.shuffle(random)
        for (i in 1 until deck.size) {
            if (deck[i] != deck[i - 1]) continue
            for (j in i + 1 until deck.size) {
                val okLeft = deck[j] != deck[i - 1]
                val okRight = j + 1 >= deck.size || deck[i] != deck[j + 1]
                if (okLeft && okRight) {
                    val t = deck[i]; deck[i] = deck[j]; deck[j] = t
                    break
                }
            }
        }
        var prevOctIndex: Int? = null
        var prevInst: Instrument? = null
        return deck.map { s ->
            var inst = defaultInstrument
            var inst2 = defaultInstrument
            if (mode.instruments) {
                // C on one instrument, the other note on a different one; the next question's
                // first instrument differs from this question's last.
                val opts = LESSON_INSTRUMENTS.filter { it != prevInst }
                inst = opts[random.nextInt(opts.size)]
                val opts2 = LESSON_INSTRUMENTS.filter { it != inst }
                inst2 = opts2[random.nextInt(opts2.size)]
                prevInst = inst2
            }
            var oct = 0
            if (mode.octaves) {
                // Pick low / middle / high by index so the flute's higher set behaves the same.
                val opts = (0..2).filter { it != prevOctIndex }
                val idx = opts[random.nextInt(opts.size)]
                prevOctIndex = idx
                oct = inst.lessonOctaves[idx]
            }
            Question(s, oct, inst, inst2)
        }
    }
}
