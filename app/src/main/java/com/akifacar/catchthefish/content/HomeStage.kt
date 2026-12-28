package com.akifacar.catchthefish.content

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.akifacar.catchthefish.game.ChipsTriangleStage

private sealed interface Screen {
    data object Menu : Screen
    data object Intro : Screen
    data class Problems(val chapter: Int) : Screen
    data object Game : Screen
    data class Video(val chapter: Int) : Screen
}

/** Tool Wall first. A shelf item opens its problem list; problem 2.1 can start the Chips Triangle stage. */
@Composable
fun HomeStage() {
    val context = LocalContext.current
    // Debug builds only: `setprop debug.ctf.screen intro|ch<N>` and `debug.ctf.sel <index>` open a screen directly.
    val debugScreen = remember { debugProp(context, "debug.ctf.screen") }
    val debugSel = remember { debugProp(context, "debug.ctf.sel").toIntOrNull() ?: 0 }
    var screen by remember {
        mutableStateOf<Screen>(
            when {
                debugScreen == "intro" -> Screen.Intro
                debugScreen.startsWith("video") -> Screen.Video(debugScreen.drop(5).toIntOrNull() ?: 2)
                debugScreen.startsWith("ch") -> debugScreen.drop(2).toIntOrNull()?.let { Screen.Problems(it) } ?: Screen.Menu
                else -> Screen.Menu
            }
        )
    }
    DisposableEffect(Unit) { Ambient.start(); onDispose { Ambient.stop() } }
    when (val s = screen) {
        Screen.Menu -> MenuStage { t -> screen = if (t.chapter == 1) Screen.Intro else Screen.Problems(t.chapter) }
        Screen.Intro -> IntroStage(onBack = { screen = Screen.Menu }, onPractice = { screen = Screen.Problems(1) })
        is Screen.Problems -> ProblemsStage(s.chapter, onBack = { screen = Screen.Menu }, onPlay = { screen = Screen.Game }, onVideo = { screen = Screen.Video(s.chapter) }, initialIndex = if (debugScreen.startsWith("ch")) debugSel else 0)
        is Screen.Video -> VideoStage(s.chapter, onBack = { screen = Screen.Problems(s.chapter) })
        Screen.Game -> ChipsTriangleStage(onMenu = { screen = Screen.Problems(2) })
    }
}

private fun debugProp(context: android.content.Context, name: String): String {
    val debuggable = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    if (!debuggable) return ""
    return try { Runtime.getRuntime().exec(arrayOf("getprop", name)).inputStream.bufferedReader().readText().trim() } catch (_: Throwable) { "" }
}
