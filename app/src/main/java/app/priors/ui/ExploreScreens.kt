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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.priors.R
import app.priors.model.Area
import app.priors.model.Finding

@Composable
fun ExploreScreen() {
    val app = LocalApp.current
    val c = app.content
    val d = app.store.data
    val p = pal
    val t = type
    var q by rememberSaveable { mutableStateOf("") }
    val results = remember(q) { c.search(q) }
    val focus = LocalFocusManager.current
    RootList {
        item { ScreenHeader("Explore", sub = "${c.findings.size} findings across seven areas, each graded by the strength of its evidence.") }
        item {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(PillShape).background(p.surface)
                    .border(1.dp, p.line, PillShape).padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ico(R.drawable.ic_search, p.muted, 20.dp)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f).padding(vertical = 10.dp)) {
                    if (q.isEmpty()) Text("Search findings, lessons, concepts", style = t.ui, color = p.faint)
                    BasicTextField(
                        value = q,
                        onValueChange = { q = it },
                        singleLine = true,
                        textStyle = t.ui.copy(color = p.ink),
                        cursorBrush = SolidColor(p.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (q.isNotEmpty()) IconAction(R.drawable.ic_close, p.muted) { q = "" } else Spacer(Modifier.size(44.dp))
            }
        }
        if (q.isNotBlank()) {
            if (results.isEmpty) item { EmptyNote("Nothing matches “$q”. Try a single word, an author or a topic such as sleep.") }
            if (results.findings.isNotEmpty()) {
                item { SectionHeader("Findings · ${results.findings.size}") }
                items(results.findings, key = { "f:" + it.id }) { f -> FindingRow(f, app.areaName(f.area), { app.finding(f.id) }) }
            }
            if (results.lessons.isNotEmpty()) {
                item { SectionHeader("Lessons") }
                items(results.lessons, key = { "l:" + it.lesson.id }) { r ->
                    LinkRow(r.lesson.title, r.path.title, R.drawable.ic_learn) { app.nav.go(Tab.Learn, Route("path", r.path.id), Route("lesson", r.lesson.id)) }
                }
            }
            if (results.principles.isNotEmpty()) {
                item { SectionHeader("Principles") }
                items(results.principles, key = { "p:" + it.id }) { pr ->
                    Text("“${pr.text}”", style = t.bodyS, color = p.ink,
                        modifier = Modifier.fillMaxWidth().clickable { app.finding(pr.finding) }.padding(horizontal = 20.dp, vertical = 10.dp))
                }
            }
            if (results.practices.isNotEmpty()) {
                item { SectionHeader("Practices") }
                items(results.practices, key = { "pc:" + it.id }) { pc -> LinkRow(pc.title, null, R.drawable.ic_check) { app.open("practice", pc.id) } }
            }
            if (results.concepts.isNotEmpty()) {
                item { SectionHeader("Concepts") }
                items(results.concepts, key = { "c:" + it.id }) { k -> LinkRow(k.term, null, R.drawable.ic_spark) { app.open("concept", k.id) } }
            }
        } else {
            item { SectionHeader("Areas") }
            val rows = c.areas.chunked(2)
            items(rows.size) { i ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                    rows[i].forEach { a -> AreaTile(a, c.countInArea(a.id), Modifier.weight(1f)) { app.open("area", a.id) } }
                    if (rows[i].size == 1) Spacer(Modifier.weight(1f))
                }
            }
            item { SectionHeader("Collections") }
            item {
                Panel(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), padding = 0.dp) {
                    LinkRow("Where experts disagree", "${c.findings.count { it.grade == "D" || it.debate != null }}", R.drawable.ic_explore) { app.open("collection", "debates") }
                    Divider(Modifier.padding(start = 55.dp))
                    LinkRow("Strongest evidence", "${c.findings.count { it.grade == "A" }}", R.drawable.ic_check) { app.open("collection", "strong") }
                    Divider(Modifier.padding(start = 55.dp))
                    LinkRow("One-sentence principles", "${c.principles.size}", R.drawable.ic_spark) { app.open("principles") }
                    Divider(Modifier.padding(start = 55.dp))
                    LinkRow("Practices worth trying", "${c.practices.size}", R.drawable.ic_today) { app.open("practices") }
                    Divider(Modifier.padding(start = 55.dp))
                    LinkRow("Concepts and methods", "${c.concepts.size}", R.drawable.ic_learn) { app.open("concepts") }
                    Divider(Modifier.padding(start = 55.dp))
                    LinkRow("Saved", "${d.saved.size}", R.drawable.ic_bookmark) { app.open("collection", "saved") }
                    Divider(Modifier.padding(start = 55.dp))
                    LinkRow("All findings", "${c.findings.size}", R.drawable.ic_search) { app.open("collection", "all") }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)) {
                    SecondaryButton("Surprise me", Modifier.fillMaxWidth(), R.drawable.ic_spark) {
                        val pick = c.findings.random()
                        app.finding(pick.id)
                    }
                }
            }
        }
    }
}

@Composable
private fun AreaTile(a: Area, count: Int, modifier: Modifier, onClick: () -> Unit) {
    val p = pal
    val t = type
    val col = areaColor(a.id, p.dark)
    Column(
        modifier.padding(4.dp).heightIn(min = 132.dp).clip(CardShape).background(p.surface)
            .then(if (p.dark) Modifier else Modifier.border(1.dp, p.line, CardShape))
            .clickable(onClick = onClick).padding(16.dp),
    ) {
        Box(Modifier.size(26.dp).clip(CircleShape).background(col.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(col))
        }
        Spacer(Modifier.height(10.dp))
        Text(a.name, style = t.titleS, color = p.ink)
        Spacer(Modifier.height(3.dp))
        Text(a.blurb, style = t.uiS, color = p.muted, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(6.dp))
        Text("$count findings", style = t.tiny, color = col)
    }
}

@Composable
private fun GradeFilter(selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("all" to "All", "A" to "Strong", "B" to "Moderate", "C" to "Limited", "D" to "Contested").forEach { (k, label) ->
            Chip(label, selected == k, if (k == "all") pal.accent else gradeColor(k)) { onSelect(k) }
        }
    }
}

@Composable
fun AreaScreen(id: String) {
    val app = LocalApp.current
    val c = app.content
    val p = pal
    val t = type
    val area = c.areaById[id]
    if (area == null) { Missing(); return }
    var grade by rememberSaveable { mutableStateOf("all") }
    val all = c.inArea(id)
    val shown = all.filter { grade == "all" || it.grade == grade }
    val groups = shown.groupBy { if (it.area == id) it.sub else "Revised or debunked" }
    val order = area.subs + groups.keys.filter { it !in area.subs }
    SubScreen(area.name) {
        item {
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 6.dp)) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(areaColor(id, p.dark)))
                Spacer(Modifier.height(10.dp))
                Text(area.name, style = t.title, color = p.ink)
                Spacer(Modifier.height(4.dp))
                Text(area.blurb + ". ${all.size} findings.", style = t.bodyS, color = p.muted)
            }
        }
        item { GradeFilter(grade) { grade = it } }
        if (shown.isEmpty()) item { EmptyNote("No findings with this grade here.") }
        order.forEach { sub ->
            val list = groups[sub] ?: return@forEach
            item(key = "h$sub") { SectionHeader(sub) }
            items(list, key = { it.id }) { f -> FindingRow(f, app.areaName(f.area), { app.finding(f.id) }) }
        }
    }
}

@Composable
fun CollectionScreen(kind: String) {
    val app = LocalApp.current
    val c = app.content
    val d = app.store.data
    var grade by rememberSaveable { mutableStateOf("all") }
    val (title, intro, list) = when (kind) {
        "debates" -> Triple("Where experts disagree", "Findings graded contested, or where qualified researchers read the same evidence differently. Each shows both positions.", c.findings.filter { it.grade == "D" || it.debate != null })
        "strong" -> Triple("Strongest evidence", "Findings supported by meta-analyses, large preregistered replications or large trials that agree.", c.findings.filter { it.grade == "A" })
        "saved" -> Triple("Saved", "Findings you saved, newest first.", d.saved.entries.sortedByDescending { it.value }.mapNotNull { c.byId[it.key] })
        "studied" -> Triple("Studied", "Findings whose questions are in your review.", d.studied.entries.sortedByDescending { it.value }.mapNotNull { c.byId[it.key] })
        else -> Triple("All findings", "Every finding, grouped by area.", c.areas.flatMap { a -> c.findings.filter { it.area == a.id } })
    }
    val shown = list.filter { grade == "all" || it.grade == grade }
    SubScreen(title) {
        item { Text(intro, style = type.bodyS, color = pal.muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) }
        if (kind == "all" || kind == "debates") item { GradeFilter(grade) { grade = it } }
        if (shown.isEmpty()) item { EmptyNote(if (kind == "saved") "Nothing saved yet. Use the bookmark on any finding." else "Nothing here yet.") }
        items(shown, key = { it.id }) { f: Finding -> FindingRow(f, app.areaName(f.area), { app.finding(f.id) }) }
    }
}

@Composable
fun PracticesScreen() {
    val app = LocalApp.current
    val c = app.content
    val d = app.store.data
    val p = pal
    val t = type
    SubScreen("Practices worth trying") {
        item {
            Text(
                "Things you can do, each tied to the findings behind it and graded by them. They are suggestions for a healthy adult, not treatment.",
                style = t.bodyS, color = p.muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
        }
        c.areas.forEach { a ->
            val list = c.practices.filter { it.area == a.id }
            if (list.isNotEmpty()) {
                item(key = "h" + a.id) { SectionHeader(a.name) }
                items(list, key = { it.id }) { pc ->
                    Row(
                        Modifier.fillMaxWidth().clickable { app.open("practice", pc.id) }.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(Modifier.padding(top = 6.dp).size(10.dp).clip(CircleShape).background(areaColor(a.id, p.dark)))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(pc.title, style = t.titleS, color = p.ink)
                            Spacer(Modifier.height(3.dp))
                            Text(pc.why, style = t.uiS, color = p.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (pc.id in d.trying) {
                                Spacer(Modifier.height(5.dp))
                                Text("You are trying this", style = t.tiny, color = p.good)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PracticeScreen(id: String) {
    val app = LocalApp.current
    val c = app.content
    val d = app.store.data
    val p = pal
    val t = type
    val pc = c.practiceById[id]
    if (pc == null) { Missing(); return }
    val col = areaColor(pc.area, p.dark)
    val evidence = pc.findings.mapNotNull { c.byId[it] }
    SubScreen("Practice") {
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                AreaTag(pc.area, app.areaName(pc.area))
                Spacer(Modifier.height(10.dp))
                Text(pc.title, style = t.title, color = p.ink)
                Spacer(Modifier.height(12.dp))
                Text(inline(pc.why), style = t.body, color = p.ink)
            }
        }
        item { SectionHeader("How") }
        items(pc.how.size) { i ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 7.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(col.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", style = t.uiStrong, color = col)
                }
                Spacer(Modifier.width(12.dp))
                Text(inline(pc.how[i]), style = t.body, color = p.ink, modifier = Modifier.weight(1f))
            }
        }
        pc.caution?.let { item { Callout(it, p.warn, Modifier.padding(top = 8.dp), title = "Caution") } }
        item {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                if (id in d.trying) SecondaryButton("Stop tracking this", Modifier.fillMaxWidth(), R.drawable.ic_check) { app.store.toggleTrying(id) }
                else PrimaryButton("I am trying this", Modifier.fillMaxWidth(), color = col, onColor = if (p.dark) p.bg else Color.White) { app.store.toggleTrying(id) }
            }
        }
        if (evidence.isNotEmpty()) {
            item { SectionHeader("The evidence behind it") }
            items(evidence, key = { it.id }) { f -> FindingRow(f, app.areaName(f.area), { app.finding(f.id) }) }
        }
    }
}

@Composable
fun PrinciplesScreen() {
    val app = LocalApp.current
    val c = app.content
    val p = pal
    val t = type
    SubScreen("Principles") {
        item {
            Text("One sentence each, the shortest true summary of a finding. Tap one to see the evidence and its grade.",
                style = t.bodyS, color = p.muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        }
        items(c.principles, key = { it.id }) { pr ->
            val f = c.byId[pr.finding]
            val col = areaColor(f?.area ?: "evidence", p.dark)
            Panel(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), onClick = { app.finding(pr.finding) }) {
                Text("“${pr.text}”", style = t.claim, color = p.ink)
                if (f != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(col))
                        Spacer(Modifier.width(8.dp))
                        Text(f.title, style = t.uiS, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        GradeBars(f.grade, gradeColor(f.grade))
                    }
                }
            }
        }
    }
}

@Composable
fun ConceptsScreen() {
    val app = LocalApp.current
    val c = app.content
    val p = pal
    val t = type
    SubScreen("Concepts and methods") {
        item {
            Text("The ideas you need to read a study: what the numbers mean and where they mislead.",
                style = t.bodyS, color = p.muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        }
        items(c.concepts, key = { it.id }) { k ->
            Column(Modifier.fillMaxWidth().clickable { app.open("concept", k.id) }.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(k.term, style = t.titleS, color = p.ink)
                Spacer(Modifier.height(3.dp))
                Text(k.short, style = t.uiS, color = p.muted)
            }
            Divider(Modifier.padding(horizontal = 20.dp))
        }
    }
}

@Composable
fun ConceptScreen(id: String) {
    val app = LocalApp.current
    val c = app.content
    val p = pal
    val t = type
    val k = c.conceptById[id]
    if (k == null) { Missing(); return }
    val related = k.findings.mapNotNull { c.byId[it] }
    SubScreen("Concept") {
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Eyebrow("Concept", p.accent)
                Spacer(Modifier.height(8.dp))
                Text(k.term, style = t.title, color = p.ink)
                Spacer(Modifier.height(12.dp))
                Text(inline(k.short), style = t.claim, color = p.ink)
            }
        }
        val paras = k.body.split("\n\n").filter { it.isNotBlank() }
        items(paras.size) { i -> Para(paras[i]) }
        k.example?.let { ex -> item { Callout(ex, p.accent, Modifier.padding(top = 6.dp), title = "Example") } }
        if (related.isNotEmpty()) {
            item { SectionHeader("Findings that show it") }
            items(related, key = { it.id }) { f -> FindingRow(f, app.areaName(f.area), { app.finding(f.id) }) }
        }
    }
}
