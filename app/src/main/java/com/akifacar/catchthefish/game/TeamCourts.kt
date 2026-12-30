package com.akifacar.catchthefish.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val TEAMS = listOf("Detroit", "Charlotte", "Atlanta", "San Antonio", "El Paso", "Minnesota", "Houston", "Falcon")
private val WRITERS = listOf(
    "Lisa" to setOf("Detroit", "Charlotte", "Atlanta", "San Antonio"),
    "Chris" to setOf("El Paso", "Atlanta", "Minnesota", "Charlotte"),
    "Mike" to setOf("San Antonio", "Minnesota", "Atlanta", "Houston"),
)

/** True when every game has exactly one team picked by the writer. */
internal fun writerOk(picks: Set<String>, pairs: List<Pair<String, String>>) = pairs.all { (a, b) -> (a in picks) != (b in picks) }

private fun courtY(k: Int) = 1.88f - k * 0.125f
private fun homePos(t: Int) = bv(if (t % 2 == 0) -0.36f else -0.14f, courtY(t / 2), 0.02f)
private fun seatPos(s: Int) = bv(if (s % 2 == 0) 0.115f else 0.345f, courtY(s / 2), 0.02f)

/** Chapter 15, problem 15.2: drop the eight teams onto four courts so each writer picked one team per game. */
@Composable
fun PairingStage(onMenu: (() -> Unit)? = null) {
    val seat = remember { mutableStateListOf(-1, -1, -1, -1, -1, -1, -1, -1) }   // -1 at home, else seat 0..7
    var tries by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    val courtM = remember { pbr(0.36f, 0.55f, 0.36f, 0.8f) }
    val lineM = remember { pbr(0.95f, 0.95f, 0.92f, 0.6f) }
    val jerseyM = remember { pbr(0.30f, 0.22f, 0.15f, 0.6f) }
    val courts = remember { (0..3).map { k -> bBox(0.47f, 0.10f, 0.008f, courtM, 0.004f).apply { bPut(bv(0.23f, courtY(k), 0.004f)) } } }
    val midLines = remember { (0..3).map { k -> bBox(0.006f, 0.10f, 0.010f, lineM, 0f).apply { bPut(bv(0.23f, courtY(k), 0.005f)) } } }
    val tokens = remember {
        TEAMS.indices.map { t ->
            Entity().apply {
                addChild(bBox(0.2f, 0.05f, 0.012f, jerseyM).apply { bPut(Vector3(0f, 0f, -0.012f)) })
                bPut(homePos(t))
            }
        }
    }
    val writerTags = remember { WRITERS.indices.map { w -> bLabel(0f, 1.405f - w * 0.065f) } }

    fun pairs(): List<Pair<String, String>> = (0..3).mapNotNull { k ->
        val a = seat.indexOf(2 * k); val b = seat.indexOf(2 * k + 1)
        if (a >= 0 && b >= 0) TEAMS[a] to TEAMS[b] else null
    }
    val full = pairs()
    val solved = full.size == 4 && WRITERS.all { writerOk(it.second, full) }
    fun tap(t: Int) {
        if (solved) return
        if (seat[t] >= 0) { seat[t] = -1; scope.launch { tweenTo(tokens[t], homePos(t)) }; Sfx.snap(); return }
        val s = (0..7).firstOrNull { it !in seat } ?: return
        seat[t] = s; Sfx.snap()
        scope.launch { tweenTo(tokens[t], seatPos(s)) }
        if (s % 2 == 1) {
            tries++
            val p = TEAMS[seat.indexOf(s - 1)] to TEAMS[t]
            if (WRITERS.any { !writerOk(it.second, listOf(p)) }) Sfx.wrong() else Sfx.sideOk()
        }
    }
    LaunchedEffect(Unit) { tokens.forEachIndexed { t, e -> e.bPut(homePos(t)) } }
    Autoplay { mode ->
        if (mode == "solve") listOf("Atlanta", "Falcon", "Charlotte", "Houston", "Detroit", "Minnesota", "San Antonio", "El Paso")
            .forEach { tap(TEAMS.indexOf(it)); delay(700) }
    }

    tokens.forEachIndexed { t, e ->
        val held = seat[t] >= 0
        e.Panel(200, 50) {
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(if (held) Color(0xF02E6FC0) else Color(0xF07A5A2E)).clickable { tap(t) },
                contentAlignment = Alignment.Center,
            ) { T(TEAMS[t], 22, Color.White, true) }
        }
    }
    WRITERS.forEachIndexed { w, (name, picks) ->
        val mark = when { full.isEmpty() -> ""; writerOk(picks, full) -> "   OK"; else -> "   X" }
        val bg = when { full.isEmpty() -> Color(0xE01B2A44); writerOk(picks, full) -> Color(0xE02F7A3E); else -> Color(0xE0A8452A) }
        writerTags[w].Pill("$name picked: ${picks.joinToString(", ")}$mark", 900, 54, 21, bg)
    }

    Puzzle(
        "15.2", "Basketball pairings", "Each writer picked one winner per game. Falcon Warriors was picked by nobody. Find who plays whom.",
        "Use Cases", "Falcon is picked by nobody. Which team must be its opponent?",
        status = when {
            solved -> "Solved! Atlanta was picked by all three writers, so it plays Falcon."
            full.size == 4 -> "Some writer has two picks in one game, or none. Move a team back."
            else -> "Tap a team to send it to the next open court. Tap it again to bring it back."
        },
        solved = solved, tries = tries, hint = if (tries >= 6 && !solved) "Each writer lists exactly 4 teams: one from every game." else null,
        onReset = { for (t in 0..7) { seat[t] = -1; tokens[t].bPut(homePos(t)) }; tries = 0 }, onMenu = onMenu,
        scene = courts + midLines + tokens + writerTags, benchHeight = 150,
    ) {
        T(if (full.isEmpty()) "Games: none yet" else full.joinToString("    ") { "${it.first} vs ${it.second}" }, 24, KINK, true)
    }
}
