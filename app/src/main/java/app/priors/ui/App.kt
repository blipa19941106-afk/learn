package app.priors.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.priors.R
import app.priors.model.Card
import app.priors.model.Content
import app.priors.model.DAY
import app.priors.model.Guess
import app.priors.model.UserStore
import app.priors.model.cardKey

data class Route(val name: String, val arg: String = "")

enum class Tab(val root: String, val label: String, @DrawableRes val icon: Int) {
    Today("today", "Today", R.drawable.ic_today),
    Learn("learn", "Learn", R.drawable.ic_learn),
    Explore("explore", "Explore", R.drawable.ic_explore),
    You("you", "You", R.drawable.ic_you),
}

data class Entry(val tab: Tab, val depth: Int, val route: Route) {
    val key: String get() = "${tab.name}/$depth/${route.name}:${route.arg}"
}

/** One back stack per tab, so switching tabs keeps your place in each. */
class Navigator {
    var tab by mutableStateOf(Tab.Today)
        private set
    var stacks by mutableStateOf(Tab.entries.associateWith { listOf(Route(it.root)) })
        private set
    var forward by mutableStateOf(true)
        private set
    var tabSwitch by mutableStateOf(false)
        private set

    val stack: List<Route> get() = stacks[tab] ?: listOf(Route(tab.root))
    val current: Route get() = stack.last()
    val entry: Entry get() = Entry(tab, stack.size, current)
    val canBack: Boolean get() = stack.size > 1 || tab != Tab.Today

    fun push(r: Route) {
        if (r == current) return
        forward = true
        tabSwitch = false
        stacks = stacks + (tab to (stack + r))
    }

    fun replace(r: Route) {
        forward = true
        tabSwitch = false
        stacks = stacks + (tab to (stack.dropLast(1) + r))
    }

    fun back(): Boolean {
        if (stack.size > 1) {
            forward = false
            tabSwitch = false
            stacks = stacks + (tab to stack.dropLast(1))
            return true
        }
        if (tab != Tab.Today) {
            tabSwitch = true
            tab = Tab.Today
            return true
        }
        return false
    }

    fun select(t: Tab) {
        tabSwitch = true
        if (t == tab) stacks = stacks + (t to listOf(Route(t.root))) else tab = t
    }

    fun go(t: Tab, vararg routes: Route) {
        tabSwitch = true
        stacks = stacks + (t to (listOf(Route(t.root)) + routes))
        tab = t
    }

    /** Opens a route given as text, as used by the widget, notifications and CI ("finding:coffee"). */
    fun open(spec: String) {
        val name = spec.substringBefore(':')
        val arg = spec.substringAfter(':', "")
        when (name) {
            "today" -> go(Tab.Today)
            "learn" -> go(Tab.Learn)
            "explore" -> go(Tab.Explore)
            "you" -> go(Tab.You)
            "path", "lesson" -> go(Tab.Learn, Route(name, arg))
            "review", "guess" -> go(Tab.Today, Route(name, arg))
            "calibration", "history", "notes", "settings", "about" -> go(Tab.You, Route(name, arg))
            "finding", "area", "collection", "concept", "concepts", "practice", "practices", "principles" -> go(Tab.Explore, Route(name, arg))
            else -> go(Tab.Today)
        }
    }
}

class AppState(val content: Content, val store: UserStore, val nav: Navigator) {
    fun open(name: String, arg: String = "") = nav.push(Route(name, arg))
    fun finding(id: String) = nav.push(Route("finding", id))
    fun areaName(id: String): String = content.areaById[id]?.name ?: id
}

val LocalApp = staticCompositionLocalOf<AppState> { error("AppState not provided") }

@Composable
fun PriorsApp(app: AppState) {
    val p = pal
    val nav = app.nav
    val holder = rememberSaveableStateHolder()
    BackHandler(enabled = nav.canBack) { nav.back() }
    val immersive = nav.current.name in setOf("lesson", "review")
    val due = app.store.dueKeys(app.content).size
    Column(Modifier.fillMaxSize().background(p.bg)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = nav.entry,
                transitionSpec = {
                    if (nav.tabSwitch) {
                        fadeIn(tween(220, delayMillis = 40)) togetherWith fadeOut(tween(120))
                    } else if (nav.forward) {
                        (slideInHorizontally(tween(300)) { it / 5 } + fadeIn(tween(300))) togetherWith
                            (slideOutHorizontally(tween(300)) { -it / 12 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(tween(300)) { -it / 5 } + fadeIn(tween(300))) togetherWith
                            (slideOutHorizontally(tween(300)) { it / 12 } + fadeOut(tween(180)))
                    }
                },
                label = "screen",
                contentKey = { it.key },
            ) { e ->
                holder.SaveableStateProvider(e.key) {
                    Box(Modifier.fillMaxSize().background(p.bg)) { Screen(e.route) }
                }
            }
        }
        if (!immersive) BottomBar(nav, due)
    }
}

@Composable
private fun Screen(r: Route) {
    when (r.name) {
        "today" -> TodayScreen()
        "learn" -> LearnScreen()
        "explore" -> ExploreScreen()
        "you" -> YouScreen()
        "finding" -> FindingScreen(r.arg)
        "path" -> PathScreen(r.arg)
        "lesson" -> LessonScreen(r.arg)
        "area" -> AreaScreen(r.arg)
        "collection" -> CollectionScreen(r.arg)
        "practices" -> PracticesScreen()
        "practice" -> PracticeScreen(r.arg)
        "principles" -> PrinciplesScreen()
        "concepts" -> ConceptsScreen()
        "concept" -> ConceptScreen(r.arg)
        "review" -> ReviewScreen()
        "guess" -> GuessScreen()
        "calibration" -> CalibrationScreen()
        "history" -> HistoryScreen()
        "notes" -> NotesScreen()
        "settings" -> SettingsScreen()
        "about" -> AboutScreen()
        else -> TodayScreen()
    }
}

@Composable
private fun BottomBar(nav: Navigator, due: Int) {
    val p = pal
    val t = type
    Column(Modifier.fillMaxWidth().background(p.bg)) {
        Divider()
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(66.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Tab.entries.forEach { tab ->
                val sel = tab == nav.tab
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable { nav.select(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.clip(PillShape).background(if (sel) p.accent.copy(alpha = if (p.dark) 0.22f else 0.12f) else Color.Transparent)
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                        ) { Ico(tab.icon, if (sel) p.accent else p.muted, 23.dp) }
                        if (tab == Tab.Today && due > 0) {
                            Box(
                                Modifier.align(Alignment.TopEnd).offset(x = (-10).dp, y = (-2).dp).size(16.dp).clip(CircleShape).background(p.bad),
                                contentAlignment = Alignment.Center,
                            ) { Text(if (due > 9) "9+" else "$due", style = t.tiny.copy(fontSize = 9.sp), color = Color.White) }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(tab.label, style = t.tiny, color = if (sel) p.ink else p.muted)
                }
            }
        }
    }
}

@Composable
fun ScreenHeader(title: String, eyebrow: String? = null, sub: String? = null) {
    val p = pal
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 10.dp)) {
        if (eyebrow != null) {
            Eyebrow(eyebrow, p.accent)
            Spacer(Modifier.height(6.dp))
        }
        Text(title, style = type.display, color = p.ink)
        if (sub != null) Text(sub, style = type.bodyS, color = p.muted, modifier = Modifier.padding(top = 8.dp))
    }
}

/** A tab's root screen: scrolls under the status bar, ends above the bottom bar. */
@Composable
fun RootList(content: LazyListScope.() -> Unit) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        Modifier.fillMaxSize(),
        state = rememberLazyListState(),
        contentPadding = PaddingValues(top = top + 14.dp, bottom = 28.dp),
        content = content,
    )
}

/** A pushed screen with a back bar. Immersive screens also pad for the navigation bar. */
@Composable
fun SubScreen(
    title: String,
    immersive: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val app = LocalApp.current
    val bottom = if (immersive) WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp
    Column(Modifier.fillMaxSize()) {
        TopBar(title, onBack = { app.nav.back() }, actions = actions)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = rememberLazyListState(),
            contentPadding = PaddingValues(bottom = bottom + 36.dp),
            content = content,
        )
    }
}

@Composable
fun Missing() {
    SubScreen("Not found") {
        item { EmptyNote("This item is not in this version of the app.") }
    }
}

/** Sample progress for CI screenshots only (enabled with the ci_seed intent extra on an empty profile). */
object CiSeed {
    fun apply(app: AppState) {
        val c = app.content
        if (app.store.data.studied.isNotEmpty()) return
        val now = System.currentTimeMillis()
        app.store.update { d ->
            val studied = mutableMapOf<String, Long>()
            val cards = mutableMapOf<String, Card>()
            c.findings.take(16).forEachIndexed { i, f ->
                studied[f.id] = now - i * DAY
                f.questions.indices.forEach { q ->
                    cards[cardKey(f.id, q)] = Card(ivl = 1, reps = 1, due = if (i < 4) now - 60_000L else now + (i + 1) * DAY, last = now - DAY)
                }
            }
            val guesses = c.predictable.take(9).mapIndexed { i, f ->
                val pr = f.predict!!
                val chosen = when (i % 3) {
                    0 -> pr.answer
                    1 -> (pr.answer + 1).coerceAtMost(pr.options.size - 1)
                    else -> (pr.answer - 1).coerceAtLeast(0)
                }
                f.id to Guess(chosen, pr.answer, pr.ordered, pr.options.size, now - i * 3_600_000L)
            }.toMap()
            val lessons = c.paths.firstOrNull()?.lessons?.take(2)?.associate { it.id to now } ?: emptyMap()
            d.copy(
                studied = studied,
                cards = cards,
                guesses = guesses,
                lessons = lessons,
                lastLesson = lessons.keys.lastOrNull(),
                saved = c.findings.drop(20).take(3).associate { it.id to now },
                notes = c.findings.getOrNull(1)?.let { mapOf(it.id to "Check the absolute numbers before quoting this.") } ?: emptyMap(),
            )
        }
    }
}
