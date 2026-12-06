package com.busly.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { BuslyTheme { App() } }
    }
}

@Composable fun App() {
    val c = LocalContext.current
    var screen by remember { mutableStateOf("splash") }
    LaunchedEffect(Unit) {
        if (Store.get(c, "first") == "") Store.put(c, "first", System.currentTimeMillis().toString())
        delay(1200)
        screen = if (Store.get(c, "done") == "1") "home" else "reason"
    }
    BackHandler(enabled = screen == "analytics" || screen == "setup" && Store.get(c, "done") == "1") { screen = "home" }

    when (screen) {
        "splash" -> Splash()
        "reason" -> ReasonScreen { screen = "perms" }
        "perms" -> PermScreen { screen = if (Store.get(c, "done") == "1") "home" else "whatsapp" }
        "whatsapp" -> WhatsAppScreen { screen = "setup" }
        "setup" -> SetupScreen { Store.put(c, "done", "1"); screen = "home" }
        "analytics" -> AnalyticsScreen { screen = "home" }
        else -> HomeRouter(onNew = { screen = "setup" }, onAnalytics = { screen = "analytics" }, onFix = { screen = "perms" })
    }
}

/** If a session is running/scheduled, show the timer screen. Otherwise the normal Home. */
@Composable fun HomeRouter(onNew: () -> Unit, onAnalytics: () -> Unit, onFix: () -> Unit) {
    val c = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1000); tick++ } }
    val cur = remember(tick) { Store.current(c) }
    if (cur != null) RunningScreen(cur, System.currentTimeMillis(), onAnalytics) { tick++ }
    else HomeScreen(onNew, onAnalytics, onFix)
}
