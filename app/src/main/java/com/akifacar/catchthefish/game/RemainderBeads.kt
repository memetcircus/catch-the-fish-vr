package com.akifacar.catchthefish.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val DIVS = (2..10).toList()
private const val RX0 = -0.30f       // first bead
private const val RDX = 0.058f       // bead spacing
private fun rowY(k: Int) = 1.93f - k * 0.077f
private fun beadAt(k: Int, b: Int) = bv(RX0 + b * RDX, rowY(k), 0.03f)

/** Chapter 12, problem 12.4: a remainder abacus. Row d shows n mod d as beads; every row must show one bead. */
@Composable
fun RemainderStage(onMenu: (() -> Unit)? = null) {
    var n by remember { mutableStateOf(2) }
    var moves by remember { mutableStateOf(0) }

    val greenM = remember { pbr(0.25f, 0.62f, 0.32f, 0.4f) }
    val redM = remember { pbr(0.85f, 0.30f, 0.25f, 0.4f) }
    val railM = remember { pbr(0.30f, 0.22f, 0.15f, 0.7f) }
    val green = remember { DIVS.map { d -> List(d - 1) { bBall(0.022f, greenM) } } }
    val red = remember { DIVS.map { d -> List(d - 1) { bBall(0.022f, redM) } } }
    val rails = remember { DIVS.mapIndexed { k, d -> bBox((d - 1) * RDX, 0.008f, 0.008f, railM, 0f).apply { bPut(bv(RX0 + (d - 2) * RDX / 2, rowY(k), 0.012f)) } } }
    val tags = remember { DIVS.indices.map { k -> bLabel(-0.41f, rowY(k)) } }
    val bigN = remember { bLabel(0.31f, 1.82f) }
    val nMinus = remember { bLabel(0.31f, 1.68f) }

    fun draw(v: Int) {
        DIVS.forEachIndexed { k, d ->
            val r = v % d
            green[k].forEachIndexed { b, e -> e.bPut(if (r == 1 && b == 0) beadAt(k, b) else HIDE) }
            red[k].forEachIndexed { b, e -> e.bPut(if (r != 1 && b < r) beadAt(k, b) else HIDE) }
        }
    }
    fun set(x: Int) { n = x.coerceIn(2, 6000); moves++; draw(n); Sfx.snap() }
    LaunchedEffect(Unit) { draw(n) }
    Autoplay { mode ->
        if (mode == "solve") {
            repeat(25) { set(n + 100); delay(120) }; delay(800)
            set(n + 10); delay(800)
            repeat(9) { set(n + 1); delay(350) }
        }
    }

    val ok = DIVS.all { n % it == 1 }
    val solved = ok && n == 2521
    val good = DIVS.count { n % it == 1 }
    DIVS.forEachIndexed { k, d -> tags[k].Pill("/ $d", 92, 50, 24, if (n % d == 1) Color(0xE02F7A3E) else Color(0xE01B2A44)) }
    bigN.Pill("n = $n", 300, 90, 44)
    nMinus.Pill("$good of 9 rows show 1", 300, 56, 24, Color(0xE07A5A2E))

    Puzzle(
        "12.4", "Remainder one", "Find the smallest number above 1 that leaves remainder 1 when divided by each of 2, 3, ..., 10.",
        "Number Properties", "Each row shows what is left after dividing n into groups. Make every row show a single bead: then n - 1 splits evenly every time.",
        status = when {
            solved -> "2521 = 2520 + 1. 2520 is the smallest number all of 2 to 10 divide."
            ok -> "$n works, but is it the smallest? Try lower."
            else -> "Move n until every row shows exactly one bead."
        },
        solved = solved, tries = moves, hint = if (moves >= 8 && !solved) "n - 1 must be a multiple of the least common multiple of 2..10." else null,
        onReset = { n = 2; moves = 0; draw(2) }, onMenu = onMenu,
        scene = green.flatten() + red.flatten() + rails + tags + listOf(bigN, nMinus), benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("-100") { set(n - 100) }; Btn("-10") { set(n - 10) }; Btn("-1") { set(n - 1) }
            Btn("+1") { set(n + 1) }; Btn("+10") { set(n + 10) }; Btn("+100") { set(n + 100) }; Btn("+500") { set(n + 500) }
        }
    }
}
