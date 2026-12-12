package com.notenoodle.app.model

import com.notenoodle.app.platform.Prefs
import com.notenoodle.app.platform.localDay

/**
 * The daily practice goal and the one daily reminder. Kept apart from [AppSettings] (and saved under
 * "rem.*") because the phone reads them with the app closed, when a reminder comes due.
 * Times are minutes after midnight in the phone's own time zone. Interval training and Auto mode
 * time both count toward the goal.
 */
data class Reminders(
    val on: Boolean = false,
    val at: Int = 18 * 60,
    /** Minutes of practice a day; 0 is no goal. */
    val goal: Int = DEFAULT_GOAL,
    /** After the first reminder, remind again this many minutes later until the goal is met; 0 is once. */
    val every: Int = 0,
) {
    val nudging: Boolean get() = goal > 0 && every > 0
    /** Repeat reminders stop at 10 pm, or two hours after a later first reminder. */
    val nudgeUntil: Int get() = maxOf(NUDGE_STOP, at + 120).coerceAtMost(DAY - 1)

    /** Today's practice is done: the goal is met, or with no goal, some practice at all. */
    fun done(secondsToday: Int, practisedToday: Boolean): Boolean = if (goal > 0) secondsToday >= goal * 60 else practisedToday

    /** Minutes from [now] to the next reminder: today's first one, a repeat, or tomorrow's. */
    fun delay(now: Int, doneToday: Boolean): Int {
        if (at > now) return at - now
        if (nudging && !doneToday && now + every <= nudgeUntil) return every
        return untilNext(at, now)
    }

    /** What the reminder says, given today's minutes so far. */
    fun message(minutesToday: Int): String = when {
        goal == 0 -> "A few minutes of interval training or Auto mode keeps your ear sharp."
        minutesToday == 0 -> "Today's goal is $goal minutes. A lesson or some Auto mode both count."
        else -> "You've done $minutesToday of $goal minutes today. ${goal - minutesToday} to go."
    }

    fun save(prefs: Prefs) {
        prefs.put("rem.on", on.toString())
        prefs.put("rem.at", at.toString())
        prefs.put("rem.goal", goal.toString())
        prefs.put("rem.every", every.toString())
    }

    companion object {
        const val DAY = 24 * 60
        const val NUDGE_STOP = 22 * 60
        const val MAX_GOAL = 60
        const val GOAL_STEP = 5
        const val DEFAULT_GOAL = 5
        const val TITLE = "Time to practice?"
        /** "Remind me again" choices, in minutes; 0 is just once. */
        val EVERY = listOf(0) + (60..600 step 60)

        /** Loads the saved reminder; from before 1.1.6, the separate lesson and Auto mode reminders become one. */
        fun load(prefs: Prefs): Reminders {
            val d = Reminders()
            fun bool(k: String) = prefs.get(k)?.toBooleanStrictOrNull()
            fun int(k: String) = prefs.get(k)?.toIntOrNull()
            val oldAuto = bool("rem.autoOn") == true
            val oldLessons = bool("rem.lessonsOn") == true
            return Reminders(
                on = bool("rem.on") ?: (oldAuto || oldLessons),
                at = (int("rem.at") ?: (if (!oldAuto && oldLessons) int("rem.lessonsAt") else int("rem.autoAt")) ?: d.at).mod(DAY),
                goal = (int("rem.goal") ?: int("rem.autoGoal")?.takeIf { it > 0 } ?: d.goal).coerceIn(0, MAX_GOAL),
                every = (int("rem.every") ?: int("rem.autoEvery") ?: 0).let { if (it in EVERY) it else 0 },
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
 * What was practised on which day: practice time per day (Interval training and Auto mode), the last
 * day a lesson was finished, and which days had any practice at all, for the day streak (a lesson,
 * a melody or Auto mode all count).
 */
object PracticeLog {
    /** Saved under the old Auto-mode-only key, so time from before 1.1.6 still counts. */
    private fun secondsKey(day: Long) = "practice.auto.$day"
    private fun dayKey(day: Long) = "practice.day.$day"
    private const val LONGEST = "practice.longestStreak"
    /** How far back a streak is counted; far longer than anyone's streak, just a safety stop. */
    private const val MAX_STREAK = 3650

    fun seconds(prefs: Prefs, day: Long): Int = prefs.get(secondsKey(day))?.toIntOrNull() ?: 0

    fun addSeconds(prefs: Prefs, seconds: Int) {
        if (seconds <= 0) return
        val day = localDay()
        prefs.put(secondsKey(day), (seconds(prefs, day) + seconds).toString())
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

    /** Some practice on [day]. Practice time from before the streak was kept still counts. */
    fun practised(prefs: Prefs, day: Long): Boolean = prefs.get(dayKey(day)) == "1" || seconds(prefs, day) > 0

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
}
