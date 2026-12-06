package app.priors

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.priors.model.Content
import app.priors.model.UserStore
import app.priors.ui.AppState
import app.priors.ui.CiSeed
import app.priors.ui.LocalApp
import app.priors.ui.Navigator
import app.priors.ui.PriorsApp
import app.priors.ui.PriorsTheme
import app.priors.ui.isDark
import app.priors.ui.pal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val pendingRoute = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = UserStore(applicationContext)
        pendingRoute.value = intent?.getStringExtra("route")
        val seed = intent?.getBooleanExtra("ci_seed", false) == true
        setContent {
            val prefs = store.data.prefs
            val dark = isDark(prefs.theme)
            LaunchedEffect(dark) { applyBars(dark) }
            var content by remember { mutableStateOf<Content?>(null) }
            LaunchedEffect(Unit) {
                content = withContext(Dispatchers.IO) { Content.load(applicationContext) }
            }
            PriorsTheme(dark, prefs.textScale) {
                val c = content
                if (c == null) {
                    Box(Modifier.fillMaxSize().background(pal.bg))
                } else {
                    val app = remember(c) { AppState(c, store, Navigator()) }
                    LaunchedEffect(app) {
                        if (seed) CiSeed.apply(app)
                        PrincipleWidget.refresh(applicationContext)
                        val pr = store.data.prefs
                        if (pr.reminder && Reminder.canPost(applicationContext)) Reminder.schedule(applicationContext, pr.remHour, pr.remMin)
                    }
                    val route = pendingRoute.value
                    LaunchedEffect(route) {
                        if (route != null) {
                            app.nav.open(route)
                            pendingRoute.value = null
                        }
                    }
                    CompositionLocalProvider(LocalApp provides app) { PriorsApp(app) }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("route")?.let { pendingRoute.value = it }
    }

    private fun applyBars(dark: Boolean) {
        val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
