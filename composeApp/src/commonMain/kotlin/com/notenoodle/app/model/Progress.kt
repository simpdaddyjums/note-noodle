package com.notenoodle.app.model

import com.notenoodle.app.platform.Prefs

/** A lesson that was started and not finished: the deck and the answers so far. */
data class LessonSession(
    val key: LessonKey,
    val deck: List<Question>,
    /** Picked interval per answered question, in order. */
    val picks: List<Int>,
) {
    val answered: Int get() = picks.size
    val total: Int get() = deck.size
    val score: Int get() = picks.indices.count { picks[it] == deck[it].semis }
    val finished: Boolean get() = answered >= total

    fun encode(): String = deck.joinToString(",") { it.encode() } + "|" + picks.joinToString(",")

    companion object {
        fun decode(key: LessonKey, s: String): LessonSession? {
            val bar = s.indexOf('|')
            if (bar < 0) return null
            val deck = s.substring(0, bar).split(',').filter { it.isNotEmpty() }.map { Question.decode(it) ?: return null }
            val picks = s.substring(bar + 1).split(',').filter { it.isNotEmpty() }.map { it.toIntOrNull() ?: return null }
            if (deck.isEmpty() || picks.size > deck.size) return null
            return LessonSession(key, deck, picks)
        }
    }
}

/** A finished lesson's best result, kept for the lesson list and the results screen. */
data class LessonResult(val score: Int, val total: Int)

enum class LessonStatus { DONE, IN_PROGRESS, NEXT, LOCKED }

data class Progress(
    val results: Map<String, LessonResult> = emptyMap(),
    val sessions: Map<String, LessonSession> = emptyMap(),
    /** Lessons whose tutorial has been seen at least once. */
    val introSeen: Set<String> = emptySet(),
) {
    fun isDone(key: LessonKey): Boolean = results.containsKey(key.id)
    fun result(key: LessonKey): LessonResult? = results[key.id]
    fun session(key: LessonKey): LessonSession? = sessions[key.id]
    fun hasSeenIntro(key: LessonKey): Boolean = key.id in introSeen

    /** The one in-progress lesson shown in the "Keep going" card, if any. */
    val resumable: LessonSession? get() = sessions.values.firstOrNull { !it.finished }

    fun status(key: LessonKey, unlockAll: Boolean): LessonStatus {
        if (isDone(key)) return LessonStatus.DONE
        if (session(key) != null) return LessonStatus.IN_PROGRESS
        if (unlockAll || isUnlocked(key)) return LessonStatus.NEXT
        return LessonStatus.LOCKED
    }

    /**
     * Lesson 1 of C major is always open. Each lesson opens when the one before it in the
     * same level is done; each level opens when every lesson of the level before it is done.
     */
    fun isUnlocked(key: LessonKey): Boolean {
        val lessons = Lessons.of(key.category)
        val idx = lessons.indexOfFirst { it.num == key.num }
        if (idx > 0) return isDone(lessons[idx - 1].key)
        val cats = Category.entries
        val ci = cats.indexOf(key.category)
        if (ci == 0) return true
        return Lessons.of(cats[ci - 1]).all { isDone(it.key) }
    }

    fun withResult(key: LessonKey, score: Int, total: Int): Progress {
        val old = results[key.id]
        val best = if (old == null || score * old.total > old.score * total) LessonResult(score, total) else old
        return copy(results = results + (key.id to best), sessions = sessions - key.id, introSeen = introSeen + key.id)
    }

    fun withSession(session: LessonSession): Progress = copy(sessions = sessions + (session.key.id to session))
    fun withoutSession(key: LessonKey): Progress = copy(sessions = sessions - key.id)
    fun withIntroSeen(key: LessonKey): Progress = copy(introSeen = introSeen + key.id)

    fun save(prefs: Prefs) {
        prefs.put("results", results.entries.joinToString(";") { "${it.key}=${it.value.score}/${it.value.total}" })
        prefs.put("sessions", sessions.entries.joinToString(";") { "${it.key}=${it.value.encode()}" })
        prefs.put("introSeen", introSeen.joinToString(";"))
    }

    companion object {
        fun load(prefs: Prefs): Progress {
            val results = HashMap<String, LessonResult>()
            prefs.get("results").orEmpty().split(';').filter { it.isNotEmpty() }.forEach { e ->
                val (k, v) = e.split('=', limit = 2).let { if (it.size == 2) it[0] to it[1] else return@forEach }
                val (s, t) = v.split('/').let { if (it.size == 2) it[0].toIntOrNull() to it[1].toIntOrNull() else return@forEach }
                if (s != null && t != null && LessonKey.parse(k)?.let { Lessons.exists(it) } == true) results[k] = LessonResult(s, t)
            }
            val sessions = HashMap<String, LessonSession>()
            prefs.get("sessions").orEmpty().split(';').filter { it.isNotEmpty() }.forEach { e ->
                val parts = e.split('=', limit = 2)
                if (parts.size != 2) return@forEach
                val key = LessonKey.parse(parts[0])?.takeIf { Lessons.exists(it) } ?: return@forEach
                LessonSession.decode(key, parts[1])?.let { sessions[parts[0]] = it }
            }
            val seen = prefs.get("introSeen").orEmpty().split(';').filter { it.isNotEmpty() }.toSet()
            return Progress(results, sessions, seen)
        }

        fun clear(prefs: Prefs) {
            prefs.put("results", null)
            prefs.put("sessions", null)
            prefs.put("introSeen", null)
        }
    }
}
