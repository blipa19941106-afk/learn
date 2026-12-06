package app.priors.model

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class Area(val id: String, val name: String, val blurb: String, val subs: List<String> = emptyList())

@Serializable
data class Source(val authors: String, val year: Int, val title: String, val journal: String, val link: String)

@Serializable
data class QA(val q: String, val a: String)

@Serializable
data class EffectSize(val kind: String, val value: Double)

@Serializable
data class ForestRow(val label: String, val est: Double, val lo: Double? = null, val hi: Double? = null)

@Serializable
data class Forest(val kind: String, val note: String = "", val rows: List<ForestRow> = emptyList())

@Serializable
data class Predict(
    val q: String,
    val options: List<String>,
    val answer: Int,
    val ordered: Boolean = false,
    val explain: String = "",
)

@Serializable
data class Finding(
    val id: String,
    val area: String,
    val sub: String,
    val also: List<String> = emptyList(),
    val title: String,
    val claim: String,
    val found: String,
    val grade: String,
    val gradeWhy: String,
    val effect: String,
    val notShow: String,
    val misreads: List<String> = emptyList(),
    val use: String,
    val pro: String? = null,
    val debate: String? = null,
    val verdict: String? = null,
    val sources: List<Source> = emptyList(),
    val questions: List<QA> = emptyList(),
    val es: EffectSize? = null,
    val forest: Forest? = null,
    val predict: Predict? = null,
)

@Serializable
data class Block(
    val t: String,
    val x: String? = null,
    val id: String? = null,
    val v: String? = null,
    val items: List<String> = emptyList(),
)

@Serializable
data class Check(val q: String, val options: List<String>, val answer: Int, val explain: String = "")

@Serializable
data class Lesson(
    val id: String,
    val title: String,
    val minutes: Int = 3,
    val blocks: List<Block> = emptyList(),
    val findings: List<String> = emptyList(),
    val check: Check? = null,
)

@Serializable
data class LearningPath(
    val id: String,
    val title: String,
    val subtitle: String,
    val area: String,
    val lessons: List<Lesson> = emptyList(),
)

@Serializable
data class Principle(val id: String, val text: String, val finding: String)

@Serializable
data class Practice(
    val id: String,
    val title: String,
    val why: String,
    val how: List<String> = emptyList(),
    val findings: List<String> = emptyList(),
    val caution: String? = null,
    val area: String,
)

@Serializable
data class Concept(
    val id: String,
    val term: String,
    val short: String,
    val body: String,
    val example: String? = null,
    val findings: List<String> = emptyList(),
)

@Serializable
data class ContentFile(
    val version: Int,
    val checked: String,
    val areas: List<Area>,
    val findings: List<Finding>,
    val paths: List<LearningPath> = emptyList(),
    val principles: List<Principle> = emptyList(),
    val practices: List<Practice> = emptyList(),
    val concepts: List<Concept> = emptyList(),
)

data class LessonRef(val path: LearningPath, val lesson: Lesson, val index: Int)

class SearchResults(
    val findings: List<Finding>,
    val lessons: List<LessonRef>,
    val principles: List<Principle>,
    val practices: List<Practice>,
    val concepts: List<Concept>,
) {
    val isEmpty: Boolean
        get() = findings.isEmpty() && lessons.isEmpty() && principles.isEmpty() && practices.isEmpty() && concepts.isEmpty()
}

/** Everything the app shows, with the indexes the screens need. Immutable after loading. */
class Content(val file: ContentFile) {
    val checked: String = file.checked
    val areas: List<Area> = file.areas
    val findings: List<Finding> = file.findings
    val paths: List<LearningPath> = file.paths
    val principles: List<Principle> = file.principles
    val practices: List<Practice> = file.practices
    val concepts: List<Concept> = file.concepts.sortedBy { it.term.lowercase() }

    val byId: Map<String, Finding> = findings.associateBy { it.id }
    val areaById: Map<String, Area> = areas.associateBy { it.id }
    val conceptById: Map<String, Concept> = concepts.associateBy { it.id }
    val practiceById: Map<String, Practice> = practices.associateBy { it.id }
    val pathById: Map<String, LearningPath> = paths.associateBy { it.id }
    val lessonById: Map<String, LessonRef> = buildMap {
        for (p in paths) p.lessons.forEachIndexed { i, l -> put(l.id, LessonRef(p, l, i)) }
    }
    val predictable: List<Finding> = findings.filter { it.predict != null }
    val revised: List<Finding> = findings.filter { it.area == "revised" }
    val questionCount: Int = findings.sumOf { it.questions.size }
    val sourceCount: Int = findings.sumOf { it.sources.size }

    private val haystack: Map<String, String> = findings.associate { f ->
        f.id to listOf(
            f.title, f.claim, f.sub, f.found, f.effect, f.notShow, f.use,
            f.misreads.joinToString(" "), f.debate ?: "", f.verdict ?: "",
            f.sources.joinToString(" ") { it.authors + " " + it.title + " " + it.journal + " " + it.year },
        ).joinToString(" ").lowercase()
    }

    fun inArea(area: String): List<Finding> = findings.filter { it.area == area || area in it.also }

    fun countInArea(area: String): Int = findings.count { it.area == area || area in it.also }

    fun principleOfDay(date: LocalDate): Principle? =
        if (principles.isEmpty()) null else principles[Math.floorMod(date.toEpochDay(), principles.size.toLong()).toInt()]

    fun revisedOfDay(date: LocalDate): Finding? =
        if (revised.isEmpty()) null else revised[Math.floorMod(date.toEpochDay() * 7 + 3, revised.size.toLong()).toInt()]

    fun related(f: Finding, limit: Int = 4): List<Finding> {
        val sameSub = findings.filter { it.id != f.id && it.sub == f.sub && it.area == f.area }
        val sameArea = findings.filter { it.id != f.id && it.sub != f.sub && (it.area == f.area || f.area in it.also || it.area in f.also) }
        val start = Math.floorMod(f.id.hashCode(), maxOf(1, sameArea.size))
        val rotated = if (sameArea.isEmpty()) sameArea else sameArea.drop(start) + sameArea.take(start)
        return (sameSub + rotated).distinctBy { it.id }.take(limit)
    }

    fun lessonsCiting(id: String): List<LessonRef> = lessonById.values.filter { id in it.lesson.findings }

    fun practicesCiting(id: String): List<Practice> = practices.filter { id in it.findings }

    fun search(query: String): SearchResults {
        val words = query.lowercase().split(' ', ',', '.', ';', ':').map { it.trim() }.filter { it.length >= 2 }
        if (words.isEmpty()) return SearchResults(emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        val scored = findings.mapNotNull { f ->
            val hay = haystack[f.id] ?: return@mapNotNull null
            if (!words.all { hay.contains(it) }) return@mapNotNull null
            var score = 0
            val title = f.title.lowercase()
            val claim = f.claim.lowercase()
            for (w in words) {
                if (title.contains(w)) score += 6
                if (claim.contains(w)) score += 3
                if (f.sub.lowercase().contains(w)) score += 2
                score += 1
            }
            f to score
        }.sortedByDescending { it.second }.map { it.first }
        fun hit(text: String): Boolean {
            val t = text.lowercase()
            return words.all { t.contains(it) }
        }
        val lessons = lessonById.values.filter { r ->
            hit(r.lesson.title + " " + r.path.title + " " + r.lesson.blocks.joinToString(" ") { (it.x ?: "") + " " + it.items.joinToString(" ") })
        }
        return SearchResults(
            findings = scored.take(60),
            lessons = lessons.take(20),
            principles = principles.filter { hit(it.text) }.take(20),
            practices = practices.filter { hit(it.title + " " + it.why + " " + it.how.joinToString(" ")) }.take(20),
            concepts = concepts.filter { hit(it.term + " " + it.short + " " + it.body) }.take(20),
        )
    }

    companion object {
        val json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            coerceInputValues = true
        }

        fun load(ctx: Context): Content {
            val text = ctx.assets.open("content.json").bufferedReader().use { it.readText() }
            return Content(json.decodeFromString(ContentFile.serializer(), text))
        }
    }
}
