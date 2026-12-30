package com.akifacar.catchthefish.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val MAXP = 8
private const val CX = -0.14f
private const val CY = 1.58f
private const val RAD = 0.29f

private fun seat(i: Int, p: Int): Vector3 {
    val a = 2 * PI * i / p + PI / 2
    return bv(CX + RAD * cos(a).toFloat(), CY + RAD * sin(a).toFloat(), 0.03f)
}
private fun oldIdx(i: Int, j: Int) = j * (j - 1) / 2 + i

/** Chapter 9, problem 9.3: people on a ring; each newcomer shakes hands with everyone already there. */
@Composable
fun HandshakeStage(onMenu: (() -> Unit)? = null) {
    val scope = rememberCoroutineScope()
    var p by remember { mutableStateOf(2) }
    var busy by remember { mutableStateOf(false) }
    var solved by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }
    var moves by remember { mutableStateOf(0) }
    var wrong by remember { mutableStateOf(0) }

    val headM = remember { pbr(0.95f, 0.78f, 0.60f, 0.6f) }
    val newHeadM = remember { pbr(0.90f, 0.30f, 0.25f, 0.5f) }
    val people = remember { List(MAXP) { bBall(0.03f, headM) } }
    val newcomer = remember { bBall(0.032f, newHeadM) }
    val oldRods = remember { List(21) { bRod(pbr(0.20f, 0.30f, 0.50f, 0.6f), 0.0035f) } }
    val newRods = remember { List(MAXP - 1) { bRod(pbr(0.90f, 0.30f, 0.25f, 0.5f), 0.0045f) } }
    val table = remember { bLabel(0.33f, 1.60f) }

    /** Place everything for [k] people with no animation; the last person and their lines are red. */
    fun draw(k: Int) {
        people.forEachIndexed { i, e -> e.bPut(if (i < k - 1) seat(i, k) else HIDE) }
        newcomer.bPut(seat(k - 1, k))
        oldRods.forEach { it.bPut(HIDE) }; newRods.forEach { it.bPut(HIDE) }
        for (j in 1 until k - 1) for (i in 0 until j) oldRods[oldIdx(i, j)].span(seat(i, k), seat(j, k))
        for (i in 0 until k - 1) newRods[i].span(seat(k - 1, k), seat(i, k))
    }
    fun add() {
        if (busy || p >= MAXP) return
        busy = true; moves++; asking = false
        scope.launch {
            val k = p + 1
            // Everyone shuffles round to make room, then the newcomer's hands reach out one by one.
            draw(p); newRods.forEach { it.bPut(HIDE) }
            for (i in 0 until p) people[i].bPut(seat(i, p))
            people[p - 1].bPut(seat(p - 1, p))
            newcomer.bPut(Vector3(seat(k - 1, k).x, seat(k - 1, k).y + 0.25f, BZ + 0.03f))
            oldRods.forEach { it.bPut(HIDE) }
            (0 until p).forEach { i -> scope.launch { tweenTo(people[i], seat(i, k), 400) } }
            tweenTo(newcomer, seat(k - 1, k), 400)
            p = k
            for (j in 1 until k - 1) for (i in 0 until j) oldRods[oldIdx(i, j)].span(seat(i, k), seat(j, k))
            for (i in 0 until k - 1) {
                val a = seat(k - 1, k); val b = seat(i, k)
                for (f in 1..8) { newRods[i].span(a, lerp(a, b, f / 8f)); delay(20) }
                Sfx.snap(); delay(120)
            }
            busy = false
        }
    }
    fun remove() { if (busy || p <= 2) return; p--; moves++; asking = false; draw(p) }
    fun answer(v: Int) { if (v == 210) solved = true else { wrong++; Sfx.wrong() } }
    LaunchedEffect(Unit) { draw(2) }
    Autoplay { mode -> if (mode == "solve") { repeat(5) { add(); delay(300); while (busy) delay(50); delay(500) }; asking = true; delay(1500); answer(420); delay(1200); answer(210) } }

    val h = p * (p - 1) / 2
    table.Panel(300, 500) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(Color(0xF0F6F1E6)).padding(18.dp)) {
            T("People  Handshakes", 26, KBROWN, true)
            (2..p).forEach { q -> T("$q         ${q * (q - 1) / 2}${if (q > 2) "   (+${q - 1})" else ""}", 28, if (q == p) KINK else Color(0xFF555555), q == p) }
        }
    }

    Puzzle(
        "9.3", "Handshakes", "21 people shake hands once with every other person. How many handshakes?",
        "Solve a Simpler Problem", "Start with 2 people. Each newcomer (red) shakes hands with everyone already there. Watch the table, then jump to 21.",
        status = when {
            solved -> "21 people: 21 x 20 / 2 = 210 handshakes."
            asking -> "The newcomer adds one less than the group size. So 21 people make how many?"
            busy -> "The newcomer shakes ${p - 1} hands..."
            else -> "$p people: $h handshakes. Add another person."
        },
        solved = solved, tries = moves + wrong, hint = if (wrong >= 1 && !solved) "Each of 21 people shakes 20 hands, and every handshake is counted twice." else null,
        onReset = { if (!busy) { p = 2; draw(2); solved = false; asking = false; moves = 0; wrong = 0 } }, onMenu = onMenu,
        scene = people + listOf(newcomer) + oldRods + newRods + listOf(table), benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (asking && !solved) {
                T("21 people?", 32, KINK, true)
                Btn("231") { answer(231) }; Btn("210") { answer(210) }; Btn("420") { answer(420) }
                Btn("Back", KBLUE) { asking = false }
            } else {
                Btn("- person", enabled = !busy && p > 2) { remove() }
                T("$p people", 34, KINK, true)
                Btn("+ person", enabled = !busy && p < MAXP) { add() }
                Btn("Jump to 21", KGREEN, enabled = !busy && p >= 5 && !solved) { asking = true }
            }
        }
    }
}
