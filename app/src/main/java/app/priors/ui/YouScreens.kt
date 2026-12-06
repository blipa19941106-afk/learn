package app.priors.ui

import android.Manifest
import android.app.TimePickerDialog
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.priors.R
import app.priors.Reminder
import app.priors.model.UserStore
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun YouScreen() {
    val app = LocalApp.current
    val c = app.content
    val d = app.store.data
    val p = pal
    val t = type
    val due = app.store.dueKeys(c).size
    RootList {
        item { ScreenHeader("You") }
        item {
            Panel(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Eyebrow("Progress", p.accent)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${d.studied.size}", style = t.number, color = p.ink)
                    Spacer(Modifier.width(8.dp))
                    Text("of ${c.findings.size} findings studied", style = t.ui, color = p.muted, modifier = Modifier.padding(bottom = 8.dp))
                }
                Spacer(Modifier.height(8.dp))
                Bar(d.studied.size / maxOf(1, c.findings.size).toFloat(), p.accent)
                Spacer(Modifier.height(14.dp))
                val lessonsTotal = c.paths.sumOf { it.lessons.size }
                StatRow("Lessons completed", "${d.lessons.size} of $lessonsTotal")
                StatRow("Questions in review", "${d.cards.size}")
                StatRow("Due now", "$due")
                StatRow("Findings opened", "${d.seen.size}")
                if (due > 0) {
                    Spacer(Modifier.height(10.dp))
                    PrimaryButton("Review $due due", Modifier.fillMaxWidth()) { app.nav.go(Tab.Today, Route("review")) }
                }
            }
        }
        item { CalibrationPanel(onClick = { app.open("calibration") }) }
        item {
            Panel(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), padding = 0.dp) {
                LinkRow("Saved findings", "${d.saved.size}", R.drawable.ic_bookmark) { app.nav.go(Tab.Explore, Route("collection", "saved")) }
                Divider(Modifier.padding(start = 55.dp))
                LinkRow("Studied findings", "${d.studied.size}", R.drawable.ic_check) { app.nav.go(Tab.Explore, Route("collection", "studied")) }
                Divider(Modifier.padding(start = 55.dp))
                LinkRow("Your notes", "${d.notes.size}", R.drawable.ic_note) { app.open("notes") }
                Divider(Modifier.padding(start = 55.dp))
                LinkRow("Practices you are trying", "${d.trying.size}", R.drawable.ic_today) { app.nav.go(Tab.Explore, Route("practices")) }
                Divider(Modifier.padding(start = 55.dp))
                LinkRow("History", null, R.drawable.ic_review) { app.open("history") }
            }
        }
        item {
            Panel(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), padding = 0.dp) {
                LinkRow("Settings and backup", null, R.drawable.ic_settings) { app.open("settings") }
                Divider(Modifier.padding(start = 55.dp))
                LinkRow("Method, grades and limits", null, R.drawable.ic_explore) { app.open("about") }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    val p = pal
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = type.ui, color = p.muted, modifier = Modifier.weight(1f))
        Text(value, style = type.uiStrong, color = p.ink)
    }
}

private val HIST_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH)

@Composable
fun HistoryScreen() {
    val app = LocalApp.current
    val c = app.content
    val p = pal
    val t = type
    val log = app.store.data.log
    val days = remember(log.size) { log.asReversed().groupBy { dateOf(it.t) }.entries.take(60).toList() }
    SubScreen("History") {
        if (days.isEmpty()) item { EmptyNote("Your study history will appear here: findings studied, lessons completed, reviews and guesses.") }
        days.forEach { (day, entries) ->
            item(key = "d$day") { SectionHeader(if (day == LocalDate.now()) "Today" else HIST_FMT.format(day)) }
            val reviews = entries.filter { it.k == "review" }
            if (reviews.isNotEmpty()) item(key = "r$day") {
                val recalled = reviews.count { it.r == 2 }
                Text("Reviewed ${reviews.size} ${if (reviews.size == 1) "question" else "questions"}, recalled $recalled",
                    style = t.ui, color = p.ink, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            val others = entries.filter { it.k != "review" }
            items(others.size) { i ->
                val e = others[i]
                val (verb, title) = when (e.k) {
                    "study" -> "Studied" to (c.byId[e.id]?.title ?: e.id)
                    "lesson" -> "Completed lesson" to (c.lessonById[e.id]?.lesson?.title ?: e.id)
                    "guess" -> (if (e.r == 2) "Guessed right" else "Guessed") to (c.byId[e.id]?.title ?: e.id)
                    "practice" -> "Started trying" to (c.practiceById[e.id]?.title ?: e.id)
                    else -> e.k to e.id
                }
                Row(
                    Modifier.fillMaxWidth().clickable {
                        when (e.k) {
                            "lesson" -> app.nav.go(Tab.Learn, Route("lesson", e.id))
                            "practice" -> app.open("practice", e.id)
                            else -> if (c.byId[e.id] != null) app.finding(e.id)
                        }
                    }.padding(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    Text(verb, style = t.uiS, color = p.faint, modifier = Modifier.width(118.dp))
                    Text(title, style = t.uiS, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun NotesScreen() {
    val app = LocalApp.current
    val c = app.content
    val p = pal
    val t = type
    val notes = app.store.data.notes.entries.filter { c.byId[it.key] != null }.toList()
    SubScreen("Your notes") {
        if (notes.isEmpty()) item { EmptyNote("Notes you write on a finding appear here.") }
        items(notes, key = { it.key }) { (id, text) ->
            val f = c.byId[id]!!
            Column(Modifier.fillMaxWidth().clickable { app.finding(id) }.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(f.title, style = t.titleS, color = p.ink)
                Spacer(Modifier.height(4.dp))
                Text(text, style = t.bodyS, color = p.muted, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
            Divider(Modifier.padding(horizontal = 20.dp))
        }
    }
}

@Composable
fun SettingsScreen() {
    val app = LocalApp.current
    val c = app.content
    val ctx = LocalContext.current
    val p = pal
    val t = type
    val prefs = app.store.data.prefs
    var message by remember { mutableStateOf<String?>(null) }

    fun enableReminder() {
        app.store.setPrefs(app.store.data.prefs.copy(reminder = true))
        Reminder.ensureChannel(ctx)
        Reminder.schedule(ctx, app.store.data.prefs.remHour, app.store.data.prefs.remMin)
        message = "Reminder set for ${"%02d:%02d".format(app.store.data.prefs.remHour, app.store.data.prefs.remMin)} each day."
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) enableReminder() else message = "Notifications are blocked for Priors. Allow them in the phone's settings to get a reminder."
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            message = try {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(app.store.exportText().toByteArray()) }
                "Backup saved."
            } catch (e: Exception) {
                "The backup could not be saved."
            }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            message = try {
                val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                val (data, note) = UserStore.parseBackup(text, app.store.data, c)
                app.store.replace(data)
                if (data.prefs.reminder) Reminder.schedule(ctx, data.prefs.remHour, data.prefs.remMin)
                note
            } catch (e: Exception) {
                "That file could not be read as a Priors or Evidence Ledger backup."
            }
        }
    }

    SubScreen("Settings") {
        item { SectionHeader("Appearance") }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("system" to "Follow phone", "light" to "Light", "dark" to "Dark").forEach { (k, label) ->
                    Chip(label, prefs.theme == k) { app.store.setPrefs(prefs.copy(theme = k)) }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
                Row {
                    Text("Reading text size", style = t.ui, color = p.ink, modifier = Modifier.weight(1f))
                    Text("${(prefs.textScale * 100).roundToInt()}%", style = t.uiStrong, color = p.muted)
                }
                Slider(
                    value = prefs.textScale,
                    onValueChange = { v -> app.store.setPrefs(app.store.data.prefs.copy(textScale = (v * 20).roundToInt() / 20f)) },
                    valueRange = 0.85f..1.35f,
                )
                Text("Findings and lessons are set in Literata, a typeface designed for long reading.", style = t.bodyS, color = p.muted)
            }
        }
        item { SectionHeader("Daily reminder") }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Remind me each day", style = t.ui, color = p.ink)
                    Text("With the day's guess-first question", style = t.uiS, color = p.muted)
                }
                Switch(
                    checked = prefs.reminder,
                    onCheckedChange = { on ->
                        if (on) {
                            if (Build.VERSION.SDK_INT >= 33 && !Reminder.canPost(ctx)) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else enableReminder()
                        } else {
                            app.store.setPrefs(prefs.copy(reminder = false))
                            Reminder.cancel(ctx)
                            message = "Reminder off."
                        }
                    },
                )
            }
        }
        item {
            LinkRow("Time", "%02d:%02d".format(prefs.remHour, prefs.remMin), R.drawable.ic_bell) {
                TimePickerDialog(ctx, { _, h, m ->
                    val next = app.store.data.prefs.copy(remHour = h, remMin = m)
                    app.store.setPrefs(next)
                    if (next.reminder) Reminder.schedule(ctx, h, m)
                    message = "Reminder time set to ${"%02d:%02d".format(h, m)}."
                }, prefs.remHour, prefs.remMin, true).show()
            }
        }
        item { SectionHeader("Your data") }
        item {
            Text(
                "Progress stays on this phone. A backup is a small file you can keep in Drive or send to yourself.",
                style = t.bodyS, color = p.muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
        item { LinkRow("Save a backup", null, R.drawable.ic_share) { exporter.launch("priors-backup-${LocalDate.now()}.json") } }
        item { LinkRow("Restore or import a backup", null, R.drawable.ic_review) { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")) } }
        item {
            Text(
                "Restoring a Priors backup replaces current progress. An Evidence Ledger backup is merged in: its studied entries, saved items and review schedule carry over wherever the finding exists here.",
                style = t.uiS, color = p.faint, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
        }
        message?.let { m -> item { Callout(m, p.accent, Modifier.padding(top = 8.dp)) } }
        item { SectionHeader("About") }
        item { LinkRow("Method, grades and limits", null, R.drawable.ic_explore) { app.open("about") } }
    }
}

@Composable
fun AboutScreen() {
    val app = LocalApp.current
    val c = app.content
    val p = pal
    val t = type
    val lessons = c.paths.sumOf { it.lessons.size }
    SubScreen("Method and limits") {
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Priors", style = t.title, color = p.ink)
                Spacer(Modifier.height(6.dp))
                Text(
                    "A reference and study tool for findings about health, the mind, thinking, behaviour and social life, each graded by the strength of its evidence. It is not therapy, diagnosis or medical advice.",
                    style = t.body, color = p.ink,
                )
            }
        }
        item { SectionHeader("How the evidence is graded") }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                listOf("A", "B", "C", "D").forEach { g ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
                        Box(Modifier.padding(top = 3.dp)) { GradeBars(g, gradeColor(g)) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("$g · ${gradeName(g)}", style = t.uiStrong, color = p.ink)
                            Text(gradeMeaning(g), style = t.uiS, color = p.muted)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Grades follow the strength of the evidence, not the prestige of the institution: meta-analyses and systematic reviews first, then large preregistered replications, large cohorts and trials, then single studies. Every finding states its effect size in plain terms and what it does not show.",
                    style = t.bodyS, color = p.muted,
                )
            }
        }
        item { SectionHeader("What is in this version") }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                StatRow("Findings", "${c.findings.size}")
                StatRow("Sources cited", "${c.sourceCount}")
                StatRow("Review questions", "${c.questionCount}")
                StatRow("Guess-first questions", "${c.predictable.size}")
                StatRow("Paths and lessons", "${c.paths.size} and $lessons")
                StatRow("Principles", "${c.principles.size}")
                StatRow("Practices", "${c.practices.size}")
                StatRow("Concepts", "${c.concepts.size}")
                StatRow("Content checked", c.checked)
            }
        }
        item { SectionHeader("How it was checked") }
        item {
            Para("Every claim and citation was checked by web search against the paper, its abstract, the publisher's page or an official summary before it went in; anything that could not be confirmed was left out. Lessons, principles and practices only restate checked findings.")
        }
        item { SectionHeader("What the design rests on") }
        item {
            Para("Guess-first questions use the prequestion effect: guessing before learning improves memory for the answer. Review questions use retrieval practice and spacing. The relevant findings are in the app, graded like any other.")
        }
        listOf("prequestion-effect", "testing-effect", "spacing-effect").mapNotNull { c.byId[it] }.forEach { f ->
            item(key = "d" + f.id) { FindingRow(f, app.areaName(f.area), { app.finding(f.id) }) }
        }
        item { SectionHeader("Limits") }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                listOf(
                    "Many entries were checked against abstracts and official summaries rather than full texts.",
                    "Grades are editorial judgements made with explicit criteria; reasonable people could grade some entries one step differently.",
                    "Evidence changes. The content is fixed at the date above and does not update itself.",
                    "Effect sizes are averages over study populations; they do not tell you what will happen to you.",
                    "On anything clinical, a qualified professional who knows your situation is the right step.",
                ).forEach { s ->
                    Row(Modifier.padding(vertical = 5.dp)) {
                        Text("•", style = t.body, color = p.accent, modifier = Modifier.width(18.dp))
                        Text(s, style = t.bodyS, color = p.ink)
                    }
                }
            }
        }
        item { SectionHeader("Credits") }
        item {
            Para("Typefaces: Fraunces, Literata and Hanken Grotesk, used under the SIL Open Font License. All research belongs to its authors; follow the source links for the originals.")
        }
    }
}
