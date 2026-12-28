package com.akifacar.catchthefish.content

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.akifacar.catchthefish.game.ChipsTriangleStage
import com.akifacar.catchthefish.game.GardenRowsStage
import com.akifacar.catchthefish.game.*

private sealed interface Screen {
    data object Menu : Screen
    data object Intro : Screen
    data class Problems(val chapter: Int) : Screen
    data class Game(val id: String) : Screen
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
                debugScreen.startsWith("game") -> Screen.Game(debugScreen.drop(4).ifEmpty { "2.1" })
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
        is Screen.Problems -> ProblemsStage(s.chapter, onBack = { screen = Screen.Menu }, onPlay = { p -> screen = Screen.Game(p.id) }, onVideo = { screen = Screen.Video(s.chapter) }, initialIndex = if (debugScreen.startsWith("ch")) debugSel else 0)
        is Screen.Video -> VideoStage(s.chapter, onBack = { screen = Screen.Problems(s.chapter) })
        is Screen.Game -> {
            val back = { screen = Screen.Problems(s.id.substringBefore('.').toIntOrNull() ?: 2) }
            when (s.id) {
                "5.1" -> GardenRowsStage(onMenu = back)
                "6.3" -> RiverCrossingStage(onMenu = back)
                "3.4" -> VariableStage(back)
                "4.4" -> SpeedEquationStage(back)
                "7.3" -> SquaresListStage(back)
                "8.4" -> TriangularStage(back)
                "9.3" -> HandshakeStage(back)
                "10.7" -> JugsStage(back)
                "11.4" -> SquareChipsStage(back)
                "12.4" -> RemainderStage(back)
                "13.1" -> CarpetStage(back)
                "14.5" -> BackwardsStage(back)
                "15.2" -> PairingStage(back)
                "16.4" -> CouplesStage(back)
                "17.2" -> LinesRegionsStage(back)
                "18.1" -> CubeNetsStage(back)
                "19.1" -> UnitChainStage(back)
                "20.2" -> CoordinatesStage(back)
                "21.1" -> CollectorStage(back)
                "22.4" -> SprinklerStage(back)
                "23.1" -> FamilySimStage(back)
                else -> ChipsTriangleStage(onMenu = back)
            }
        }
    }
}

private fun debugProp(context: android.content.Context, name: String): String {
    val debuggable = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    if (!debuggable) return ""
    return try { Runtime.getRuntime().exec(arrayOf("getprop", name)).inputStream.bufferedReader().readText().trim() } catch (_: Throwable) { "" }
}
