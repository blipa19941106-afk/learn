package app.priors.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.priors.R
import app.priors.model.Block
import app.priors.model.Check
import app.priors.model.LearningPath

@Composable
fun LearnScreen() {
    val app = LocalApp.current
    val c = app.content
    val d = app.store.data
    RootList {
        item {
            ScreenHeader(
                "Learn",
                sub = "Short lessons that build on one another. Each ends with a question, and finishing one puts its findings into your review.",
            )
        }
        if (c.paths.isEmpty()) item { EmptyNote("Lessons are not included in this build.") }
        items(c.paths, key = { it.id }) { path ->
            val done = path.lessons.count { it.id in d.lessons }
            PathCard(path, done) { app.open("path", path.id) }
        }
    }
}

@Composable
private fun PathCard(path: LearningPath, done: Int, onClick: () -> Unit) {
    val app = LocalApp.current
    val p = pal
    val t = type
    val col = areaColor(path.area, p.dark)
    Panel(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), onClick = onClick, padding = 0.dp) {
        PathArt(path, Modifier.fillMaxWidth().height(104.dp))
        Column(Modifier.padding(18.dp)) {
            AreaTag(path.area, app.areaName(path.area))
            Spacer(Modifier.height(8.dp))
            Text(path.title, style = t.titleM, color = p.ink)
            Spacer(Modifier.height(4.dp))
            Text(path.subtitle, style = t.uiS, color = p.muted)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${path.lessons.size} lessons · ${path.lessons.sumOf { it.minutes }} min" + if (done > 0) " · $done done" else "",
                    style = t.tiny, color = p.faint, modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))
            Bar(if (path.lessons.isEmpty()) 0f else done / path.lessons.size.toFloat(), col)
        }
    }
}

@Composable
fun PathScreen(id: String) {
    val app = LocalApp.current
    val c = app.content
    val d = app.store.data
    val p = pal
    val t = type
    val path = c.pathById[id]
    if (path == null) { Missing(); return }
    val col = areaColor(path.area, p.dark)
    val done = path.lessons.count { it.id in d.lessons }
    val next = path.lessons.firstOrNull { it.id !in d.lessons } ?: path.lessons.firstOrNull()
    SubScreen("Path") {
        item { PathArt(path, Modifier.fillMaxWidth().height(160.dp)) }
        item {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                AreaTag(path.area, app.areaName(path.area))
                Spacer(Modifier.height(10.dp))
                Text(path.title, style = t.title, color = p.ink)
                Spacer(Modifier.height(8.dp))
                Text(path.subtitle, style = t.bodyS, color = p.muted)
                Spacer(Modifier.height(16.dp))
                Bar(if (path.lessons.isEmpty()) 0f else done / path.lessons.size.toFloat(), col)
                Spacer(Modifier.height(6.dp))
                Text("$done of ${path.lessons.size} lessons complete", style = t.tiny, color = p.faint)
                if (next != null) {
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton(
                        when (done) { 0 -> "Start the first lesson"; path.lessons.size -> "Read again"; else -> "Continue" },
                        color = col, onColor = if (p.dark) p.bg else Color.White,
                    ) { app.open("lesson", next.id) }
                }
            }
        }
        itemsIndexed(path.lessons, key = { _, l -> l.id }) { i, l ->
            val isDone = l.id in d.lessons
            Row(
                Modifier.fillMaxWidth().clickable { app.open("lesson", l.id) }.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(if (isDone) col else Color.Transparent)
                        .border(1.5.dp, if (isDone) col else p.line, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isDone) Ico(R.drawable.ic_check, if (p.dark) p.bg else Color.White, 18.dp)
                    else Text("${i + 1}", style = t.uiStrong, color = p.muted)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(l.title, style = t.titleS, color = p.ink)
                    Text("${l.minutes} min" + if (l.findings.isNotEmpty()) " · ${l.findings.size} finding" + (if (l.findings.size == 1) "" else "s") else "", style = t.uiS, color = p.faint)
                }
                Ico(R.drawable.ic_chevron, p.faint, 18.dp)
            }
        }
    }
}

@Composable
fun LessonScreen(id: String) {
    val app = LocalApp.current
    val c = app.content
    val d = app.store.data
    val p = pal
    val t = type
    val ref = c.lessonById[id]
    if (ref == null) { Missing(); return }
    val lesson = ref.lesson
    val path = ref.path
    val col = areaColor(path.area, p.dark)
    LaunchedEffect(id) { app.store.openLesson(lesson) }
    val isDone = lesson.id in d.lessons
    val next = path.lessons.getOrNull(ref.index + 1)
    SubScreen(path.title, immersive = true) {
        item {
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 10.dp)) {
                Eyebrow("Lesson ${ref.index + 1} of ${path.lessons.size}", col)
                Spacer(Modifier.height(8.dp))
                Text(lesson.title, style = t.title, color = p.ink)
                Spacer(Modifier.height(6.dp))
                Text("${lesson.minutes} min read", style = t.uiS, color = p.faint)
            }
        }
        items(lesson.blocks.size) { i -> BlockView(lesson.blocks[i], col) }
        lesson.check?.let { chk -> item { CheckCard(chk, col) } }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
                if (!isDone) {
                    PrimaryButton("Mark lesson complete", Modifier.fillMaxWidth(), color = col, onColor = if (p.dark) p.bg else Color.White) {
                        app.store.completeLesson(lesson, c)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (lesson.findings.isEmpty()) "Completing marks your progress on this path."
                        else "Completing adds the questions of ${lesson.findings.size} findings to your review.",
                        style = t.uiS, color = p.faint,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Ico(R.drawable.ic_check, p.good, 18.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Lesson complete", style = t.uiStrong, color = p.good)
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (next != null) {
                    SecondaryButton("Next: ${next.title}", Modifier.fillMaxWidth()) { app.nav.replace(Route("lesson", next.id)) }
                } else {
                    SecondaryButton("Back to the path", Modifier.fillMaxWidth()) { app.nav.back() }
                }
            }
        }
    }
}

@Composable
private fun BlockView(b: Block, col: Color) {
    val app = LocalApp.current
    val c = app.content
    val p = pal
    val t = type
    when (b.t) {
        "p" -> Para(b.x ?: "")
        "h" -> Text(b.x ?: "", style = t.titleM, color = p.ink, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp))
        "key" -> Callout(b.x ?: "", col, title = "Key point")
        "q" -> Text(inline(b.x ?: ""), style = t.italic, color = p.muted, modifier = Modifier.padding(horizontal = 28.dp, vertical = 10.dp))
        "list" -> Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
            b.items.forEach { item ->
                Row(Modifier.padding(vertical = 4.dp)) {
                    Box(Modifier.padding(top = 10.dp).size(6.dp).clip(CircleShape).background(col))
                    Spacer(Modifier.width(12.dp))
                    Text(inline(item), style = t.body, color = p.ink)
                }
            }
        }
        "stat" -> Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(b.v ?: "", style = t.number, color = col)
            Spacer(Modifier.height(2.dp))
            Text(inline(b.x ?: ""), style = t.uiS, color = p.muted)
        }
        "f" -> {
            val f = c.byId[b.id ?: ""] ?: return
            Panel(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), onClick = { app.finding(f.id) }, padding = 0.dp) {
                CoverArt(f, Modifier.fillMaxWidth().height(84.dp))
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Eyebrow("Finding", areaColor(f.area, p.dark), Modifier.weight(1f))
                        GradeTag(f.grade)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(f.title, style = t.titleS, color = p.ink)
                    Spacer(Modifier.height(4.dp))
                    Text(f.claim, style = t.bodyS, color = p.muted, maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        "c" -> {
            val k = c.conceptById[b.id ?: ""] ?: return
            Panel(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), onClick = { app.open("concept", k.id) }, color = p.surface2) {
                Eyebrow("Concept", p.accent)
                Spacer(Modifier.height(6.dp))
                Text(k.term, style = t.titleS, color = p.ink)
                Spacer(Modifier.height(4.dp))
                Text(k.short, style = t.bodyS, color = p.ink)
            }
        }
        else -> Para(b.x ?: "")
    }
}

@Composable
fun CheckCard(chk: Check, col: Color) {
    val p = pal
    val t = type
    var chosen by rememberSaveable { mutableStateOf(-1) }
    Panel(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Eyebrow("Check yourself", col)
        Spacer(Modifier.height(10.dp))
        Text(chk.q, style = t.titleS, color = p.ink)
        Spacer(Modifier.height(12.dp))
        chk.options.forEachIndexed { i, o ->
            val state = when {
                chosen < 0 -> 0
                i == chk.answer -> 1
                i == chosen -> 2
                else -> 3
            }
            OptionButton(i, o, state) { if (chosen < 0) chosen = i }
            Spacer(Modifier.height(8.dp))
        }
        if (chosen >= 0) {
            Text(if (chosen == chk.answer) "Right." else "Not quite.", style = t.uiStrong, color = if (chosen == chk.answer) p.good else p.warn)
            Spacer(Modifier.height(4.dp))
            Text(inline(chk.explain), style = t.bodyS, color = p.ink)
        }
    }
}
