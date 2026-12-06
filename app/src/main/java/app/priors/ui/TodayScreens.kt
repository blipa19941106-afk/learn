package app.priors.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.priors.R
import app.priors.model.Card
import app.priors.model.DAY
import app.priors.model.Daily
import app.priors.model.Finding
import app.priors.model.Guess
import app.priors.model.dayStart
import app.priors.model.direction
import app.priors.model.keyFinding
import app.priors.model.keyIndex
import app.priors.model.nextIntervalLabel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)
private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)

fun dateOf(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

fun longDate(ms: Long): String = DATE_FMT.format(dateOf(ms))

fun relDue(ms: Long?): String {
    if (ms == null) return "never"
    val now = System.currentTimeMillis()
    if (ms <= now) return "now"
    val days = ((dayStart(ms) - dayStart(now)) / DAY).toInt()
    return when {
        days <= 0 -> "later today"
        days == 1 -> "tomorrow"
        days < 14 -> "in $days days"
        days < 60 -> "in ${days / 7} weeks"
        else -> "in ${days / 30} months"
    }
}

@Composable
fun TodayScreen() {
    val app = LocalApp.current
    val c = app.content
    val d = app.store.data
    val p = pal
    val t = type
    val today = remember { LocalDate.now() }
    val daily = remember(d.daily, d.guesses.size) { Daily.pick(c, d, today) }
    LaunchedEffect(daily?.id) {
        val f = daily
        if (f != null && app.store.data.daily[today.toString()] == null) app.store.setDaily(today, f.id)
    }
    val due = app.store.dueKeys(c).size
    val next = Daily.nextLesson(c, d)
    val principle = c.principleOfDay(today)
    val revised = c.revisedOfDay(today)
    RootList {
        item { ScreenHeader("Today", eyebrow = DAY_FMT.format(today)) }
        if (daily != null) item {
            GuessCard(daily, "Guess first", onRead = { app.finding(daily.id) }, onNext = { app.open("guess") })
        }
        item { ReviewPanel(due, d.cards.size, app.store.nextDue()) { app.open("review") } }
        if (next != null) item {
            val pathDone = next.path.lessons.count { it.id in d.lessons }
            Panel(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), onClick = { app.nav.go(Tab.Learn, Route("path", next.path.id), Route("lesson", next.lesson.id)) }) {
                PathArt(next.path, Modifier.fillMaxWidth().height(92.dp).clip(SmallShape))
                Spacer(Modifier.height(14.dp))
                Eyebrow(if (pathDone == 0) "Start a path" else "Continue", areaColor(next.path.area, p.dark))
                Spacer(Modifier.height(6.dp))
                Text(next.lesson.title, style = t.titleM, color = p.ink)
                Spacer(Modifier.height(4.dp))
                Text("${next.path.title} · lesson ${next.index + 1} of ${next.path.lessons.size} · ${next.lesson.minutes} min", style = t.uiS, color = p.muted)
                Spacer(Modifier.height(12.dp))
                Bar(pathDone / next.path.lessons.size.toFloat(), areaColor(next.path.area, p.dark))
            }
        }
        if (principle != null) item {
            val f = c.byId[principle.finding]
            val col = areaColor(f?.area ?: "evidence", p.dark)
            Panel(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), onClick = { app.finding(principle.finding) }) {
                Eyebrow("Principle of the day", col)
                Spacer(Modifier.height(10.dp))
                Text("“" + principle.text + "”", style = t.claim.copy(fontSize = 21.sp, lineHeight = 30.sp), color = p.ink)
                if (f != null) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GradeBars(f.grade, gradeColor(f.grade))
                        Spacer(Modifier.width(8.dp))
                        Text(f.title, style = t.uiS, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (revised != null) item {
            val col = areaColor("revised", p.dark)
            Panel(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), onClick = { app.finding(revised.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow("Once believed", col, Modifier.weight(1f))
                    revised.verdict?.let { VerdictTag(it) }
                }
                Spacer(Modifier.height(8.dp))
                Text(revised.title, style = t.titleM, color = p.ink)
                Spacer(Modifier.height(6.dp))
                Text(revised.claim, style = t.bodyS, color = p.muted, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${d.studied.size} of ${c.findings.size} findings studied · ${d.lessons.size} lessons done", style = t.uiS, color = p.faint)
                Spacer(Modifier.height(4.dp))
                Text("How the evidence is graded", style = t.uiStrong, color = p.accent,
                    modifier = Modifier.clip(PillShape).clickable { app.nav.go(Tab.You, Route("about")) }.padding(horizontal = 10.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun ReviewPanel(due: Int, cards: Int, nextDue: Long?, onStart: () -> Unit) {
    val p = pal
    val t = type
    Panel(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Ico(R.drawable.ic_review, p.accent, 18.dp)
            Spacer(Modifier.width(8.dp))
            Eyebrow("Review", p.accent)
        }
        Spacer(Modifier.height(10.dp))
        when {
            due > 0 -> {
                Text(if (due == 1) "1 question is due" else "$due questions are due", style = t.titleM, color = p.ink)
                Spacer(Modifier.height(6.dp))
                Text("Recall each answer before you reveal it. The effort of retrieving is what makes it stick.", style = t.bodyS, color = p.muted)
                Spacer(Modifier.height(14.dp))
                PrimaryButton("Start review", onClick = onStart)
            }
            cards > 0 -> {
                Text("Nothing is due", style = t.titleM, color = p.ink)
                Spacer(Modifier.height(6.dp))
                Text("$cards questions are scheduled. The next one comes back ${relDue(nextDue)}.", style = t.bodyS, color = p.muted)
            }
            else -> {
                Text("Your review queue is empty", style = t.titleM, color = p.ink)
                Spacer(Modifier.height(6.dp))
                Text("Finish a lesson or mark a finding as studied. Its questions come back after a day, then three, then about a week, spacing out as long as you recall them.", style = t.bodyS, color = p.muted)
            }
        }
    }
}

/** 0 not answered, 1 the right answer, 2 the reader's wrong choice, 3 another option after answering. */
@Composable
fun OptionButton(index: Int, text: String, state: Int, onClick: () -> Unit) {
    val p = pal
    val t = type
    val border = when (state) { 1 -> p.good; 2 -> p.warn; else -> p.line }
    val bg = when (state) { 1 -> p.good.copy(alpha = 0.10f); 2 -> p.warn.copy(alpha = 0.10f); else -> Color.Transparent }
    Row(
        Modifier.fillMaxWidth().clip(SmallShape).background(bg).border(1.dp, border, SmallShape)
            .clickable(enabled = state == 0, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val dotBg = when (state) { 1 -> p.good; 2 -> p.warn; else -> p.surface2 }
        Box(Modifier.size(26.dp).clip(CircleShape).background(dotBg), contentAlignment = Alignment.Center) {
            Text(('A' + index).toString(), style = t.tiny, color = if (state == 1 || state == 2) Color.White else p.muted)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = t.ui, color = if (state == 3) p.faint else p.ink, modifier = Modifier.weight(1f))
        if (state == 1) Ico(R.drawable.ic_check, p.good, 18.dp)
    }
}

fun verdictOf(g: Guess): String = when {
    g.chosen == g.answer -> "Right."
    g.direction() == 1 -> "Your guess was too large."
    g.direction() == -1 -> "Your guess was too small."
    else -> "Not this time."
}

@Composable
fun GuessCard(f: Finding, eyebrow: String, onRead: (() -> Unit)?, onNext: (() -> Unit)?) {
    val app = LocalApp.current
    val p = pal
    val t = type
    val pr = f.predict ?: return
    val g = app.store.data.guesses[f.id]
    Panel(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Ico(R.drawable.ic_spark, p.accent, 18.dp)
            Spacer(Modifier.width(8.dp))
            Eyebrow(eyebrow, p.accent, Modifier.weight(1f))
            AreaTag(f.area, app.areaName(f.area))
        }
        Spacer(Modifier.height(12.dp))
        Text(pr.q, style = t.titleM, color = p.ink)
        Spacer(Modifier.height(14.dp))
        pr.options.forEachIndexed { i, o ->
            val state = when {
                g == null -> 0
                i == pr.answer -> 1
                i == g.chosen -> 2
                else -> 3
            }
            OptionButton(i, o, state) { if (g == null) app.store.guess(f, i) }
            Spacer(Modifier.height(8.dp))
        }
        if (g == null) {
            Text("Commit to an answer before you see the evidence. Even a wrong guess makes the answer easier to remember.", style = t.uiS, color = p.muted)
        } else {
            Spacer(Modifier.height(4.dp))
            Text(verdictOf(g), style = t.uiStrong, color = if (g.chosen == g.answer) p.good else p.warn)
            Spacer(Modifier.height(4.dp))
            Text(pr.explain, style = t.bodyS, color = p.ink)
            if (onRead != null || onNext != null) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (onRead != null) PrimaryButton("Read the finding", onClick = onRead)
                    if (onNext != null) SecondaryButton("Another", onClick = onNext)
                }
            }
        }
    }
}

@Composable
fun GuessScreen() {
    val app = LocalApp.current
    val c = app.content
    val pool = remember { c.predictable.filter { it.id !in app.store.data.guesses }.shuffled() }
    var idx by remember { mutableIntStateOf(0) }
    SubScreen("Guess first") {
        if (pool.isEmpty()) {
            item { EmptyNote("You have answered every guess-first question in this version. Your record is under You.") }
        } else {
            val f = pool[idx.coerceAtMost(pool.size - 1)]
            item {
                GuessCard(
                    f, "Question ${idx + 1} of ${pool.size}",
                    onRead = { app.finding(f.id) },
                    onNext = if (idx < pool.size - 1) ({ idx += 1 }) else null,
                )
            }
        }
        item { CalibrationPanel(onClick = { app.nav.go(Tab.You, Route("calibration")) }) }
    }
}

@Composable
fun CalibrationPanel(onClick: (() -> Unit)?) {
    val app = LocalApp.current
    val p = pal
    val t = type
    val gs = app.store.data.guesses.values.toList()
    val ordered = gs.filter { it.ordered }
    val over = ordered.count { it.direction() == 1 }
    val right = ordered.count { it.direction() == 0 }
    val under = ordered.count { it.direction() == -1 }
    val exact = gs.count { it.chosen == it.answer }
    Panel(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), onClick = onClick) {
        Eyebrow("Your priors", p.accent)
        Spacer(Modifier.height(8.dp))
        if (gs.isEmpty()) {
            Text("No guesses yet", style = t.titleM, color = p.ink)
            Spacer(Modifier.height(6.dp))
            Text("Answer a few guess-first questions and this panel shows whether you tend to expect effects that are larger or smaller than the studies find.", style = t.bodyS, color = p.muted)
        } else {
            Text("$exact of ${gs.size} guesses right", style = t.titleM, color = p.ink)
            Spacer(Modifier.height(14.dp))
            val maxN = maxOf(1, over, right, under)
            LeanBar("Expected too much", over, maxN, p.warn)
            LeanBar("About right", right, maxN, p.good)
            LeanBar("Expected too little", under, maxN, p.accent)
            Spacer(Modifier.height(10.dp))
            val lean = when {
                ordered.size < 4 -> "A few more guesses on size questions and a pattern will show."
                over > under * 1.5 && over >= 2 -> "You tend to expect larger effects than the studies find, which is the commoner error."
                under > over * 1.5 && under >= 2 -> "You tend to expect smaller effects than the studies find."
                else -> "No consistent lean so far: your misses fall on both sides."
            }
            Text(lean, style = t.bodyS, color = p.muted)
        }
    }
}

@Composable
private fun LeanBar(label: String, n: Int, maxN: Int, color: Color) {
    val p = pal
    val t = type
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = t.uiS, color = p.ink, modifier = Modifier.width(138.dp))
        Box(Modifier.weight(1f)) { Bar(n / maxN.toFloat(), color, height = 10.dp) }
        Text("$n", style = t.uiStrong, color = p.ink, modifier = Modifier.width(34.dp).padding(start = 10.dp))
    }
}

@Composable
fun CalibrationScreen() {
    val app = LocalApp.current
    val c = app.content
    val p = pal
    val t = type
    val gs = app.store.data.guesses.entries.sortedByDescending { it.value.t }
    SubScreen("Your guesses") {
        item { CalibrationPanel(onClick = null) }
        if (gs.isEmpty()) item { EmptyNote("Nothing here yet.") }
        items(gs, key = { it.key }) { (id, g) ->
            val f = c.byId[id]
            val pr = f?.predict
            if (f != null && pr != null) {
                Column(Modifier.fillMaxWidth().clickable { app.finding(id) }.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Text(pr.q, style = t.bodyS, color = p.ink)
                    Spacer(Modifier.height(4.dp))
                    val ok = g.chosen == g.answer
                    Text(
                        (if (ok) "Right: " else "You said ${pr.options.getOrElse(g.chosen) { "?" }}; answer: ") + pr.options.getOrElse(g.answer) { "?" },
                        style = t.uiS, color = if (ok) p.good else p.warn,
                    )
                }
                Divider(Modifier.padding(horizontal = 20.dp))
            }
        }
    }
}

@Composable
fun ReviewScreen() {
    val app = LocalApp.current
    val c = app.content
    val p = pal
    val t = type
    val queue = remember { mutableStateListOf<String>().apply { addAll(app.store.dueKeys(c)) } }
    val total = remember { queue.size }
    val requeued = remember { mutableSetOf<String>() }
    var shown by remember { mutableStateOf(false) }
    var done by remember { mutableIntStateOf(0) }
    SubScreen("Review", immersive = true) {
        if (queue.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(24.dp)) {
                    Text(if (total == 0) "Nothing is due" else "Session complete", style = t.title, color = p.ink)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (total == 0) "Questions come back when they are due. The next one is due ${relDue(app.store.nextDue())}."
                        else "You went through $total ${if (total == 1) "question" else "questions"}. The next one is due ${relDue(app.store.nextDue())}.",
                        style = t.body, color = p.muted,
                    )
                    Spacer(Modifier.height(20.dp))
                    PrimaryButton("Done") { app.nav.back() }
                }
            }
        } else {
            val key = queue.first()
            val f = c.byId[keyFinding(key)]
            val qa = f?.questions?.getOrNull(keyIndex(key))
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text("${minOf(done + 1, total)} of $total", style = t.uiS, color = p.muted)
                    Spacer(Modifier.height(8.dp))
                    Bar(done / maxOf(1, total).toFloat(), p.accent)
                }
            }
            if (f != null && qa != null) {
                item {
                    Panel(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GradeBars(f.grade, gradeColor(f.grade))
                            Spacer(Modifier.width(8.dp))
                            Text(f.title, style = t.uiS, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(qa.q, style = t.titleM, color = p.ink)
                        if (shown) {
                            Spacer(Modifier.height(16.dp))
                            Divider()
                            Spacer(Modifier.height(16.dp))
                            Text(qa.a, style = t.body, color = p.ink)
                        }
                    }
                }
                item {
                    if (!shown) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                            PrimaryButton("Show answer", Modifier.fillMaxWidth()) { shown = true }
                            Spacer(Modifier.height(10.dp))
                            Text("Say or think your answer first.", style = t.uiS, color = p.faint, modifier = Modifier.align(Alignment.CenterHorizontally))
                        }
                    } else {
                        val card = app.store.data.cards[key] ?: Card()
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(Triple(0, "Forgot", p.warn), Triple(1, "Partly", p.muted), Triple(2, "Recalled", p.good)).forEach { (r, label, col) ->
                                Column(
                                    Modifier.weight(1f).clip(SmallShape).border(1.dp, col.copy(alpha = 0.6f), SmallShape)
                                        .clickable {
                                            app.store.grade(key, r)
                                            queue.removeAt(0)
                                            if (r == 0 && key !in requeued) {
                                                requeued.add(key)
                                                queue.add(key)
                                            }
                                            done += 1
                                            shown = false
                                        }
                                        .padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(label, style = t.uiStrong, color = col)
                                    Text(nextIntervalLabel(card, r), style = t.tiny, color = p.faint)
                                }
                            }
                        }
                    }
                }
                item {
                    Text("Open the finding", style = t.uiStrong, color = p.accent,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp).clip(PillShape).clickable { app.finding(f.id) }.padding(6.dp))
                }
            } else {
                item {
                    LaunchedEffect(key) { queue.removeAt(0) }
                }
            }
        }
    }
}
