package com.notenoodle.app.model

import com.notenoodle.app.platform.Prefs
import com.notenoodle.app.platform.localDay

/**
 * Daily practice reminders and the Auto mode goal. Kept apart from [AppSettings] (and saved under
 * "rem.*") because the phone reads them with the app closed, when a reminder comes due.
 * Times are minutes after midnight in the phone's own time zone.
 */
data class Reminders(
    val lessonsOn: Boolean = false,
    val lessonsAt: Int = 18 * 60,
    /** Minutes of Auto mode a day; 0 is no goal. */
    val autoGoal: Int = 0,
    val autoOn: Boolean = false,
    val autoAt: Int = 18 * 60,
    /** After the first Auto reminder, remind again this many minutes later until the goal is met; 0 is once. */
    val autoEvery: Int = 0,
) {
    val anyOn: Boolean get() = lessonsOn || autoOn
    val nudging: Boolean get() = autoGoal > 0 && autoEvery > 0
    /** Repeat reminders stop at 10 pm, or two hours after a later first reminder. */
    val nudgeUntil: Int get() = maxOf(NUDGE_STOP, autoAt + 120).coerceAtMost(DAY - 1)

    /** Today's Auto mode is done: the goal is met, or with no goal, some Auto mode at all. */
    fun autoDone(secondsToday: Int): Boolean = if (autoGoal > 0) secondsToday >= autoGoal * 60 else secondsToday > 0

    /** Minutes from [now] (minutes after midnight) to the next lesson reminder. */
    fun lessonsDelay(now: Int): Int = untilNext(lessonsAt, now)

    /** Minutes from [now] to the next Auto reminder: today's first one, a repeat, or tomorrow's. */
    fun autoDelay(now: Int, doneToday: Boolean): Int {
        if (autoAt > now) return autoAt - now
        if (nudging && !doneToday && now + autoEvery <= nudgeUntil) return autoEvery
        return untilNext(autoAt, now)
    }

    fun save(prefs: Prefs) {
        prefs.put("rem.lessonsOn", lessonsOn.toString())
        prefs.put("rem.lessonsAt", lessonsAt.toString())
        prefs.put("rem.autoGoal", autoGoal.toString())
        prefs.put("rem.autoOn", autoOn.toString())
        prefs.put("rem.autoAt", autoAt.toString())
        prefs.put("rem.autoEvery", autoEvery.toString())
    }

    companion object {
        const val DAY = 24 * 60
        const val NUDGE_STOP = 22 * 60
        const val MAX_GOAL = 60
        const val GOAL_STEP = 5
        /** "Remind me again" choices, in minutes; 0 is just once. */
        val EVERY = listOf(0) + (60..600 step 60)

        fun load(prefs: Prefs): Reminders {
            val d = Reminders()
            fun bool(k: String, def: Boolean) = prefs.get(k)?.toBooleanStrictOrNull() ?: def
            fun int(k: String, def: Int) = prefs.get(k)?.toIntOrNull() ?: def
            return Reminders(
                lessonsOn = bool("rem.lessonsOn", d.lessonsOn),
                lessonsAt = int("rem.lessonsAt", d.lessonsAt).mod(DAY),
                autoGoal = int("rem.autoGoal", d.autoGoal).coerceIn(0, MAX_GOAL),
                autoOn = bool("rem.autoOn", d.autoOn),
                autoAt = int("rem.autoAt", d.autoAt).mod(DAY),
                autoEvery = int("rem.autoEvery", d.autoEvery).let { if (it in EVERY) it else 0 },
            )
        }

        fun everyLabel(minutes: Int): String = when {
            minutes == 0 -> "No, just once"
            minutes < 60 -> "Every $minutes minutes"
            minutes == 60 -> "Every hour"
            else -> "Every ${minutes / 60} hours"
        }

        fun goalLabel(minutes: Int): String = if (minutes == 0) "No goal" else "$minutes minutes a day"
    }
}

private fun untilNext(at: Int, now: Int): Int = if (at > now) at - now else Reminders.DAY - now + at

/** "6:00 pm" for minutes after midnight. */
fun clockLabel(minutes: Int): String {
    val m = minutes.mod(Reminders.DAY)
    val h = m / 60
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "$h12:${(m % 60).toString().padStart(2, '0')} ${if (h < 12) "am" else "pm"}"
}

/**
 * What was practised on which day: Auto mode time per day, the last day a lesson was finished, and
 * which days had any practice at all, for the day streak (Auto mode, a lesson or a melody all count).
 */
object PracticeLog {
    private fun autoKey(day: Long) = "practice.auto.$day"
    private fun dayKey(day: Long) = "practice.day.$day"
    private const val LONGEST = "practice.longestStreak"
    /** How far back a streak is counted; far longer than anyone's streak, just a safety stop. */
    private const val MAX_STREAK = 3650

    fun autoSeconds(prefs: Prefs, day: Long): Int = prefs.get(autoKey(day))?.toIntOrNull() ?: 0

    fun addAutoSeconds(prefs: Prefs, seconds: Int) {
        if (seconds <= 0) return
        val day = localDay()
        prefs.put(autoKey(day), (autoSeconds(prefs, day) + seconds).toString())
        markDay(prefs, day)
    }

    fun markLesson(prefs: Prefs) {
        prefs.put("practice.lessonDay", localDay().toString())
        markDay(prefs, localDay())
    }

    private fun markDay(prefs: Prefs, day: Long) {
        if (prefs.get(dayKey(day)) != "1") prefs.put(dayKey(day), "1")
        val now = streak(prefs, day)
        if (now > (prefs.get(LONGEST)?.toIntOrNull() ?: 0)) prefs.put(LONGEST, now.toString())
    }

    /** Some practice on [day]. Auto mode time from before the streak was kept still counts. */
    fun practised(prefs: Prefs, day: Long): Boolean = prefs.get(dayKey(day)) == "1" || autoSeconds(prefs, day) > 0

    /**
     * Days in a row with practice, up to [today]. A streak isn't broken until a whole day is missed,
     * so before today's practice it still counts up to yesterday.
     */
    fun streak(prefs: Prefs, today: Long): Int {
        var d = if (practised(prefs, today)) today else today - 1
        var n = 0
        while (n < MAX_STREAK && practised(prefs, d)) { n++; d-- }
        return n
    }

    /** The longest streak ever, which is never less than the streak running now. */
    fun longestStreak(prefs: Prefs, today: Long): Int = maxOf(prefs.get(LONGEST)?.toIntOrNull() ?: 0, streak(prefs, today))

    fun lessonToday(prefs: Prefs): Boolean = prefs.get("practice.lessonDay")?.toLongOrNull() == localDay()
}
