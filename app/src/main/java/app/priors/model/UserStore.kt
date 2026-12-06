package app.priors.model

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Serializable
data class Card(val ivl: Int = 0, val reps: Int = 0, val lapses: Int = 0, val due: Long = 0L, val last: Long = 0L)

@Serializable
data class Guess(val chosen: Int, val answer: Int, val ordered: Boolean, val options: Int, val t: Long)

@Serializable
data class LogItem(val t: Long, val k: String, val id: String, val r: Int = -1)

@Serializable
data class Prefs(
    val theme: String = "system",
    val textScale: Float = 1f,
    val reminder: Boolean = false,
    val remHour: Int = 19,
    val remMin: Int = 30,
)

@Serializable
data class UserData(
    val v: Int = 2,
    val saved: Map<String, Long> = emptyMap(),
    val studied: Map<String, Long> = emptyMap(),
    val seen: Map<String, Long> = emptyMap(),
    val lessons: Map<String, Long> = emptyMap(),
    val cards: Map<String, Card> = emptyMap(),
    val guesses: Map<String, Guess> = emptyMap(),
    val notes: Map<String, String> = emptyMap(),
    val trying: Map<String, Long> = emptyMap(),
    val log: List<LogItem> = emptyList(),
    val daily: Map<String, String> = emptyMap(),
    val lastLesson: String? = null,
    val prefs: Prefs = Prefs(),
)

/** Direction of a guess on an ordered scale: -1 too small, 0 right, 1 too large. Null when unordered. */
fun Guess.direction(): Int? = if (!ordered) null else (chosen - answer).coerceIn(-1, 1)

const val DAY = 86_400_000L

/** The review day starts at 04:00 local time, so late-night study counts towards the previous day. */
fun dayStart(now: Long): Long {
    val zone = ZoneId.systemDefault()
    val dt = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(now), zone)
    val date = if (dt.hour < 4) dt.toLocalDate().minusDays(1) else dt.toLocalDate()
    return date.atTime(LocalTime.of(4, 0)).atZone(zone).toInstant().toEpochMilli()
}

fun cardKey(id: String, i: Int) = "$id|$i"

fun keyFinding(key: String) = key.substringBefore('|')

fun keyIndex(key: String) = key.substringAfter('|').toIntOrNull() ?: 0

/** The review schedule shared with Evidence Ledger: forgot comes back in 10 minutes, recalled 1, 3, then x2.3 days. */
fun schedule(c: Card, r: Int, now: Long): Card {
    val ivl: Int
    val due: Long
    var lapses = c.lapses
    when (r) {
        0 -> { ivl = 0; lapses += 1; due = now + 10 * 60_000L }
        1 -> { ivl = max(1, (c.ivl * 1.2).roundToInt()); due = dayStart(now) + ivl * DAY }
        else -> {
            ivl = when (c.ivl) { 0 -> 1; 1 -> 3; else -> min(365, (c.ivl * 2.3).roundToInt()) }
            due = dayStart(now) + ivl * DAY
        }
    }
    return c.copy(ivl = ivl, reps = c.reps + 1, lapses = lapses, due = due, last = now)
}

fun nextIntervalLabel(c: Card, r: Int): String {
    val n = schedule(c, r, System.currentTimeMillis())
    return when {
        r == 0 -> "10 min"
        n.ivl == 1 -> "1 day"
        n.ivl < 31 -> "${n.ivl} days"
        n.ivl < 365 -> "${(n.ivl / 30.4).roundToInt()} mo"
        else -> "1 year"
    }
}

class UserStore(ctx: Context) {
    private val file = File(ctx.filesDir, "user.json")
    private val writer = Executors.newSingleThreadExecutor()

    var data by mutableStateOf(read(file))
        private set

    fun update(f: (UserData) -> UserData) {
        val next = f(data)
        if (next == data) return
        data = next
        val text = json.encodeToString(UserData.serializer(), next)
        writer.execute {
            try {
                val tmp = File(file.parentFile, "user.json.tmp")
                tmp.writeText(text)
                if (!tmp.renameTo(file)) {
                    file.writeText(text)
                    tmp.delete()
                }
            } catch (e: Exception) {
                // Storage full or unavailable: the in-memory state remains, the next write retries.
            }
        }
    }

    fun replace(d: UserData) = update { d }

    fun exportText(): String = json.encodeToString(UserData.serializer(), data)

    // ---- actions ----

    private fun withLog(d: UserData, k: String, id: String, r: Int = -1): UserData {
        val log = (d.log + LogItem(System.currentTimeMillis(), k, id, r)).takeLast(4000)
        return d.copy(log = log)
    }

    fun toggleSaved(id: String) = update { d ->
        if (id in d.saved) d.copy(saved = d.saved - id) else d.copy(saved = d.saved + (id to System.currentTimeMillis()))
    }

    fun markSeen(id: String) = update { d ->
        if (id in d.seen) d else d.copy(seen = d.seen + (id to System.currentTimeMillis()))
    }

    private fun studyInto(d: UserData, f: Finding, now: Long): UserData {
        if (f.id in d.studied) return d
        val cards = d.cards.toMutableMap()
        f.questions.indices.forEach { i ->
            val k = cardKey(f.id, i)
            if (k !in cards) cards[k] = Card(due = dayStart(now) + DAY)
        }
        return withLog(d.copy(studied = d.studied + (f.id to now), cards = cards), "study", f.id)
    }

    fun markStudied(f: Finding) = update { d -> studyInto(d, f, System.currentTimeMillis()) }

    fun unmarkStudied(f: Finding) = update { d ->
        d.copy(studied = d.studied - f.id, cards = d.cards.filterKeys { keyFinding(it) != f.id })
    }

    fun grade(key: String, r: Int) = update { d ->
        val now = System.currentTimeMillis()
        val c = d.cards[key] ?: Card()
        withLog(d.copy(cards = d.cards + (key to schedule(c, r, now))), "review", keyFinding(key), r)
    }

    fun completeLesson(lesson: Lesson, content: Content) = update { d ->
        val now = System.currentTimeMillis()
        var next = d
        for (id in lesson.findings) {
            val f = content.byId[id] ?: continue
            next = studyInto(next, f, now)
        }
        withLog(next.copy(lessons = next.lessons + (lesson.id to now), lastLesson = lesson.id), "lesson", lesson.id)
    }

    fun openLesson(lesson: Lesson) = update { d -> if (d.lastLesson == lesson.id) d else d.copy(lastLesson = lesson.id) }

    fun guess(f: Finding, chosen: Int) = update { d ->
        val p = f.predict ?: return@update d
        if (f.id in d.guesses) return@update d
        val g = Guess(chosen, p.answer, p.ordered, p.options.size, System.currentTimeMillis())
        withLog(d.copy(guesses = d.guesses + (f.id to g)), "guess", f.id, if (chosen == p.answer) 2 else 0)
    }

    fun setNote(id: String, text: String) = update { d ->
        if (text.isBlank()) d.copy(notes = d.notes - id) else d.copy(notes = d.notes + (id to text))
    }

    fun toggleTrying(id: String) = update { d ->
        if (id in d.trying) d.copy(trying = d.trying - id) else withLog(d.copy(trying = d.trying + (id to System.currentTimeMillis())), "practice", id)
    }

    fun setDaily(date: LocalDate, id: String) = update { d ->
        val key = date.toString()
        if (d.daily[key] == id) d else d.copy(daily = (d.daily + (key to id)).entries.sortedBy { it.key }.takeLast(60).associate { it.key to it.value })
    }

    fun setPrefs(p: Prefs) = update { d -> d.copy(prefs = p) }

    // ---- queries ----

    fun dueKeys(content: Content, now: Long = System.currentTimeMillis()): List<String> =
        data.cards.filter { (k, c) -> c.due <= now && content.byId[keyFinding(k)]?.questions?.getOrNull(keyIndex(k)) != null }
            .entries.sortedBy { it.value.due }.map { it.key }

    fun nextDue(): Long? = data.cards.values.minOfOrNull { it.due }

    companion object {
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = false
            coerceInputValues = true
        }

        fun read(file: File): UserData = try {
            if (file.exists()) json.decodeFromString(UserData.serializer(), file.readText()) else UserData()
        } catch (e: Exception) {
            try { file.copyTo(File(file.parentFile, "user.corrupt.json"), overwrite = true) } catch (_: Exception) { }
            UserData()
        }

        fun read(ctx: Context): UserData = read(File(ctx.filesDir, "user.json"))

        /** Parses a Priors backup, or an Evidence Ledger (v1) backup merged into [current]. */
        fun parseBackup(text: String, current: UserData, content: Content): Pair<UserData, String> {
            val el: JsonElement = json.parseToJsonElement(text)
            val obj = el.jsonObject
            val version = (obj["v"] as? JsonPrimitive)?.content?.toIntOrNull() ?: 0
            if (version >= 2) {
                val d = json.decodeFromJsonElement(UserData.serializer(), el)
                return d to "Restored ${d.studied.size} studied findings and ${d.cards.size} review questions."
            }
            // Evidence Ledger: {v:1, saved, seen, done, cards:{"id|i":{ivl,reps,lapses,due,last}}, log:[{t,k,id,r}]}
            fun times(name: String): Map<String, Long> {
                val o = obj[name] as? JsonObject ?: return emptyMap()
                return o.mapNotNull { (k, v) -> num(v)?.let { k to it.toLong() } }.toMap()
            }
            val known = content.byId.keys
            val saved = times("saved").filterKeys { it in known }
            val seen = times("seen").filterKeys { it in known }
            val done = times("done").filterKeys { it in known }
            val cards = mutableMapOf<String, Card>()
            (obj["cards"] as? JsonObject)?.forEach { (k, v) ->
                val o = v as? JsonObject ?: return@forEach
                val f = content.byId[keyFinding(k)] ?: return@forEach
                if (f.questions.getOrNull(keyIndex(k)) == null) return@forEach
                cards[k] = Card(
                    ivl = num(o["ivl"])?.roundToInt() ?: 0,
                    reps = num(o["reps"])?.roundToInt() ?: 0,
                    lapses = num(o["lapses"])?.roundToInt() ?: 0,
                    due = num(o["due"])?.toLong() ?: 0L,
                    last = num(o["last"])?.toLong() ?: 0L,
                )
            }
            val log = (obj["log"] as? JsonArray)?.mapNotNull { item ->
                val o = item as? JsonObject ?: return@mapNotNull null
                val id = (o["id"] as? JsonPrimitive)?.content ?: return@mapNotNull null
                val t = num(o["t"])?.toLong() ?: return@mapNotNull null
                val k = (o["k"] as? JsonPrimitive)?.content ?: "read"
                LogItem(t, if (k == "rev") "review" else "study", id, num(o["r"])?.roundToInt() ?: -1)
            } ?: emptyList()
            val merged = current.copy(
                saved = saved + current.saved,
                seen = seen + current.seen,
                studied = done + current.studied,
                cards = cards.filterKeys { it !in current.cards } + current.cards,
                log = (log + current.log).sortedBy { it.t }.takeLast(4000),
            )
            return merged to "Imported ${done.size} studied entries, ${saved.size} saved and ${cards.size} review questions from Evidence Ledger."
        }

        private fun num(v: JsonElement?): Double? = (v as? JsonPrimitive)?.content?.toDoubleOrNull()
    }
}
