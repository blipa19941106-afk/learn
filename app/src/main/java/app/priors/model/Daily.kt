package app.priors.model

import java.time.LocalDate

/** Picks the day's guess-first question: stable for the day, preferring findings not yet guessed. */
object Daily {
    fun pick(c: Content, d: UserData, date: LocalDate): Finding? {
        d.daily[date.toString()]?.let { id -> c.byId[id]?.let { if (it.predict != null) return it } }
        val fresh = c.predictable.filter { it.id !in d.guesses }
        val pool = fresh.ifEmpty { c.predictable }
        if (pool.isEmpty()) return null
        val i = Math.floorMod(date.toEpochDay() * 37 + 11, pool.size.toLong()).toInt()
        return pool[i]
    }

    /** The next lesson to offer: continue the path last opened, otherwise the first unfinished one. */
    fun nextLesson(c: Content, d: UserData): LessonRef? {
        val last = d.lastLesson?.let { c.lessonById[it] }
        if (last != null) {
            val p = last.path
            val next = p.lessons.withIndex().firstOrNull { it.value.id !in d.lessons }
            if (next != null) return LessonRef(p, next.value, next.index)
        }
        for (p in c.paths) {
            val next = p.lessons.withIndex().firstOrNull { it.value.id !in d.lessons } ?: continue
            return LessonRef(p, next.value, next.index)
        }
        return null
    }
}
