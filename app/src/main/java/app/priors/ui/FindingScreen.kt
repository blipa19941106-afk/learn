package app.priors.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import app.priors.R
import app.priors.model.Finding
import kotlinx.coroutines.delay

fun shareText(f: Finding): String = buildString {
    append(f.title).append("\n\n").append(f.claim)
    append("\n\nEvidence: ").append(gradeName(f.grade)).append(". ").append(f.gradeWhy)
    append("\n\nHow big: ").append(f.effect)
    append("\n\nWhat it does not show: ").append(f.notShow)
    f.sources.firstOrNull()?.let { s ->
        append("\n\nSource: ")
        if (s.authors.isNotBlank()) append(s.authors).append(" ")
        append("(").append(s.year).append("). ").append(s.title).append(". ").append(s.journal).append(". ").append(s.link)
    }
    append("\n\nFrom Priors, an evidence-graded science app.")
}

fun share(ctx: Context, f: Finding) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, f.title)
        putExtra(Intent.EXTRA_TEXT, shareText(f))
    }
    try {
        ctx.startActivity(Intent.createChooser(send, "Share finding"))
    } catch (e: Exception) {
        // No app can receive text: nothing to do.
    }
}

@Composable
private fun Heading(text: String, color: Color) {
    Eyebrow(text, color, Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 6.dp))
}

@Composable
fun FindingScreen(id: String) {
    val app = LocalApp.current
    val c = app.content
    val d = app.store.data
    val p = pal
    val t = type
    val ctx = LocalContext.current
    val uri = LocalUriHandler.current
    val f = c.byId[id]
    if (f == null) { Missing(); return }
    val col = areaColor(f.area, p.dark)
    LaunchedEffect(id) { app.store.markSeen(id) }
    val saved = id in d.saved
    // A finding with an unanswered prediction stays closed until the guess is made (or skipped), because the
    // claim and the details would give the answer away. The card stays on screen after guessing to show the result.
    val showGuess = remember(id) { f.predict != null && id !in d.guesses }
    var skipped by remember(id) { mutableStateOf(false) }
    val locked = showGuess && id !in d.guesses && !skipped
    SubScreen(
        app.areaName(f.area) + " · " + f.sub,
        actions = {
            IconAction(if (saved) R.drawable.ic_bookmark_on else R.drawable.ic_bookmark, if (saved) col else p.ink) { app.store.toggleSaved(id) }
            IconAction(R.drawable.ic_share) { share(ctx, f) }
        },
    ) {
        item { CoverArt(f, Modifier.fillMaxWidth().height(176.dp), strokeDp = 2.4f) }
        item {
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AreaTag(f.area, app.areaName(f.area) + " · " + f.sub, Modifier.weight(1f, fill = false))
                    if (f.verdict != null) {
                        Spacer(Modifier.width(10.dp))
                        VerdictTag(f.verdict)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(f.title, style = t.title, color = p.ink)
                if (!showGuess) {
                    Spacer(Modifier.height(12.dp))
                    Text(f.claim, style = t.claim, color = p.ink)
                }
            }
        }
        if (showGuess) item {
            Spacer(Modifier.height(14.dp))
            GuessCard(f, "Before you read: guess", onRead = null, onNext = null)
            if (locked) {
                Text(
                    "Skip the guess and read",
                    style = t.ui, color = p.muted,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp).clickable { skipped = true }.padding(vertical = 8.dp),
                )
            }
        }
        if (locked) return@SubScreen
        if (showGuess) item {
            Text(f.claim, style = t.claim, color = p.ink, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp))
        }
        item {
            val gc = gradeColor(f.grade)
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp).clip(SmallShape)
                    .background(gc.copy(alpha = if (p.dark) 0.12f else 0.07f)).padding(16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(Modifier.padding(top = 2.dp)) { GradeBars(f.grade, gc) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(gradeName(f.grade) + " evidence (" + f.grade + ")", style = t.uiStrong, color = p.ink)
                    Spacer(Modifier.height(3.dp))
                    Text(f.gradeWhy, style = t.uiS, color = p.muted)
                }
            }
        }
        item {
            Heading("What was found", col)
            Para(f.found)
        }
        item {
            Heading("How big", col)
            Para(f.effect)
            f.es?.let { es -> EffectPanel(es, col, Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) }
            f.forest?.let { fp -> ForestPlot(fp, col, Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) }
        }
        item {
            Spacer(Modifier.height(16.dp))
            Callout(f.notShow, p.bad, title = "What it does not show")
        }
        if (f.misreads.isNotEmpty()) item {
            Heading("Common misreadings", col)
            f.misreads.forEach { m ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp)) {
                    Text("✕", style = t.uiStrong, color = p.bad, modifier = Modifier.width(22.dp).padding(top = 3.dp))
                    Text(inline(m), style = t.body, color = p.ink, modifier = Modifier.weight(1f))
                }
            }
        }
        item {
            Heading("What you can do with it", col)
            Para(f.use)
        }
        f.pro?.let { pro -> item { Callout(pro, p.accent, Modifier.padding(top = 10.dp), title = "When a professional is the right step") } }
        f.debate?.let { deb -> item {
            Heading("Where experts disagree", col)
            Para(deb)
        } }
        item { Heading("Sources", col) }
        items(f.sources.size) { i ->
            val s = f.sources[i]
            Row(
                Modifier.fillMaxWidth().clickable { try { uri.openUri(s.link) } catch (e: Exception) { } }
                    .padding(horizontal = 20.dp, vertical = 9.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text("${i + 1}", style = t.uiStrong, color = col, modifier = Modifier.width(24.dp))
                Column(Modifier.weight(1f)) {
                    Text((if (s.authors.isNotBlank()) s.authors + " " else "") + "(${s.year})", style = t.uiS, color = p.muted)
                    Text(s.title, style = t.bodyS, color = p.ink)
                    Text(s.journal, style = t.uiS.copy(fontStyle = FontStyle.Italic), color = p.muted)
                    Text(s.link.removePrefix("https://").removePrefix("http://"), style = t.tiny, color = p.accent)
                }
            }
        }
        if (f.questions.isNotEmpty()) {
            item { Heading("Test yourself", col) }
            items(f.questions.size) { i -> RevealQuestion(f.questions[i].q, f.questions[i].a) }
        }
        item { StudyBox(f) }
        item { NoteBox(f.id) }
        val lessons = c.lessonsCiting(id)
        if (lessons.isNotEmpty()) {
            item { SectionHeader("In lessons") }
            items(lessons, key = { "l" + it.lesson.id }) { r ->
                LinkRow(r.lesson.title, r.path.title, R.drawable.ic_learn) { app.nav.go(Tab.Learn, Route("path", r.path.id), Route("lesson", r.lesson.id)) }
            }
        }
        val practices = c.practicesCiting(id)
        if (practices.isNotEmpty()) {
            item { SectionHeader("Practices that use it") }
            items(practices, key = { "p" + it.id }) { pc -> LinkRow(pc.title, null, R.drawable.ic_check) { app.open("practice", pc.id) } }
        }
        val related = c.related(f)
        if (related.isNotEmpty()) {
            item { SectionHeader("Related findings") }
            items(related, key = { "r" + it.id }) { r -> FindingRow(r, app.areaName(r.area), { app.finding(r.id) }) }
        }
    }
}

@Composable
private fun RevealQuestion(q: String, a: String) {
    val p = pal
    val t = type
    var open by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp).clip(SmallShape).background(p.surface)
            .then(if (p.dark) Modifier else Modifier.border(1.dp, p.line, SmallShape))
            .clickable { open = !open }.padding(16.dp),
    ) {
        Text(q, style = t.bodyS, color = p.ink)
        Spacer(Modifier.height(8.dp))
        if (open) Text(a, style = t.bodyS, color = p.good)
        else Text("Answer it in your head, then tap to check", style = t.tiny, color = p.faint)
    }
}

@Composable
private fun StudyBox(f: Finding) {
    val app = LocalApp.current
    val d = app.store.data
    val p = pal
    val t = type
    val studied = d.studied[f.id]
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp)) {
        if (studied == null) {
            PrimaryButton("Mark as studied", Modifier.fillMaxWidth()) { app.store.markStudied(f) }
            Spacer(Modifier.height(8.dp))
            Text("Its ${f.questions.size} questions will come back tomorrow, then at growing intervals.", style = t.uiS, color = p.faint, modifier = Modifier.padding(horizontal = 4.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(p.good.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                    Ico(R.drawable.ic_check, p.good, 16.dp)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Studied on ${longDate(studied)}", style = t.uiStrong, color = p.ink)
                    Text("${f.questions.size} questions in your review", style = t.uiS, color = p.muted)
                }
                Text("Remove", style = t.uiStrong, color = p.muted, modifier = Modifier.clip(PillShape).clickable { app.store.unmarkStudied(f) }.padding(8.dp))
            }
        }
    }
}

@Composable
private fun NoteBox(id: String) {
    val app = LocalApp.current
    val p = pal
    val t = type
    var text by remember(id) { mutableStateOf(app.store.data.notes[id] ?: "") }
    LaunchedEffect(text) {
        delay(700)
        if ((app.store.data.notes[id] ?: "") != text) app.store.setNote(id, text)
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)) {
            Ico(R.drawable.ic_note, p.muted, 17.dp)
            Spacer(Modifier.width(8.dp))
            Eyebrow("Your note", p.muted)
        }
        Box(
            Modifier.fillMaxWidth().heightIn(min = 84.dp).clip(SmallShape).background(p.surface)
                .border(1.dp, p.line, SmallShape).padding(14.dp),
        ) {
            if (text.isEmpty()) Text("What would you tell a friend about this?", style = t.bodyS, color = p.faint)
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                textStyle = t.bodyS.copy(color = p.ink),
                cursorBrush = SolidColor(p.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
