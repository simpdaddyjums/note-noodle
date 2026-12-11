package com.notenoodle.app.model

import com.notenoodle.app.platform.Prefs

data class AppSettings(
    val look: Look = Look.LIGHT,
    val showNames: Boolean = true,
    /** Note names (C D E) out of the box; Settings offers numbers and solfège. */
    val labelMode: LabelMode = LabelMode.NOTES,
    val coloredKeys: Boolean = true,
    /** Writes the notes on a music staff in the lessons and Auto mode as well. */
    val showStaff: Boolean = true,
    val autoRotate: Boolean = true,
    /** The lesson sound: every level except the Instruments one, which mixes sounds on purpose. */
    val instrument: Instrument = Instrument.SYNTH,
    /** The free piano's own sound, picked on the Piano screen and nowhere else. */
    val pianoInstrument: Instrument = Instrument.SYNTH,
    val volume: Int = 80,
    val gap: NoteGap = NoteGap.NORMAL,
    val questionsPerLesson: Int = 10,
    val autoPlayNext: Boolean = true,
    /** How many times a new question plays on its own before you answer (the play button plays once). */
    val autoRepeats: Int = 3,
    val unlockAll: Boolean = true,
    /** Press-and-hold anywhere plays a short well-known lick on a surprise instrument. */
    val holdArpeggio: Boolean = true,
    /** The lick that plays while the Home screen bounces in. */
    val startupSound: Boolean = true,
    /** Loudness of the opening lick and the hold lick, 0 to 100, independent of the main volume. */
    val startupVolume: Int = 10,
) {
    val volumeFraction: Float get() = volume.coerceIn(0, 100) / 100f
    val startupVolumeFraction: Float get() = startupVolume.coerceIn(0, 100) / 100f

    fun save(prefs: Prefs) {
        prefs.put("look", look.id)
        prefs.put("showNames", showNames.toString())
        prefs.put("labelMode", labelMode.id)
        prefs.put("coloredKeys", coloredKeys.toString())
        prefs.put("showStaff", showStaff.toString())
        prefs.put("autoRotate", autoRotate.toString())
        prefs.put("instrument", instrument.id)
        prefs.put("pianoInstrument", pianoInstrument.id)
        prefs.put("volume", volume.toString())
        prefs.put("gap", gap.id)
        prefs.put("questions", questionsPerLesson.toString())
        prefs.put("autoPlayNext", autoPlayNext.toString())
        prefs.put("autoRepeats", autoRepeats.toString())
        prefs.put("unlockAllLessons", unlockAll.toString())
        prefs.put("holdArpeggio", holdArpeggio.toString())
        prefs.put("startupSound", startupSound.toString())
        prefs.put("startupVolume", startupVolume.toString())
    }

    companion object {
        fun load(prefs: Prefs): AppSettings {
            val d = AppSettings()
            return AppSettings(
                look = Look.fromId(prefs.get("look")),
                showNames = prefs.get("showNames")?.toBooleanStrictOrNull() ?: d.showNames,
                labelMode = LabelMode.fromId(prefs.get("labelMode")),
                coloredKeys = prefs.get("coloredKeys")?.toBooleanStrictOrNull() ?: d.coloredKeys,
                showStaff = prefs.get("showStaff")?.toBooleanStrictOrNull() ?: d.showStaff,
                autoRotate = prefs.get("autoRotate")?.toBooleanStrictOrNull() ?: d.autoRotate,
                instrument = Instrument.fromId(prefs.get("instrument")).let { if (it in Instrument.pickable) it else d.instrument },
                pianoInstrument = Instrument.fromId(prefs.get("pianoInstrument") ?: prefs.get("instrument")).let { if (it in Instrument.pickable) it else d.pianoInstrument },
                volume = prefs.get("volume")?.toIntOrNull() ?: d.volume,
                gap = NoteGap.fromId(prefs.get("gap")),
                questionsPerLesson = prefs.get("questions")?.toIntOrNull() ?: d.questionsPerLesson,
                autoPlayNext = prefs.get("autoPlayNext")?.toBooleanStrictOrNull() ?: d.autoPlayNext,
                autoRepeats = prefs.get("autoRepeats")?.toIntOrNull()?.coerceIn(1, 5) ?: d.autoRepeats,
                unlockAll = prefs.get("unlockAllLessons")?.toBooleanStrictOrNull() ?: d.unlockAll,
                holdArpeggio = prefs.get("holdArpeggio")?.toBooleanStrictOrNull() ?: d.holdArpeggio,
                startupSound = prefs.get("startupSound")?.toBooleanStrictOrNull() ?: d.startupSound,
                startupVolume = prefs.get("startupVolume")?.toIntOrNull() ?: d.startupVolume,
            )
        }
    }
}
