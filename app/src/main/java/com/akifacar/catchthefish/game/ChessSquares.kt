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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TS = 0.065f     // tile size
private const val BX = -0.45f     // left edge of the chessboard
private const val BY = 1.89f      // top edge

/** Chapter 7, problem 7.3: a frame of each size sweeps the chessboard while a table fills in. */
@Composable
fun SquaresListStage(onMenu: (() -> Unit)? = null) {
    val scope = rememberCoroutineScope()
    val revealed = remember { mutableStateListOf<Int>() }
    var sel by remember { mutableStateOf(0) }
    var counting by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    fun count(k: Int) = (9 - k) * (9 - k)

    val light = remember { pbr(0.94f, 0.89f, 0.78f, 0.6f) }
    val dark = remember { pbr(0.42f, 0.28f, 0.16f, 0.6f) }
    val red = remember { pbr(0.90f, 0.22f, 0.20f, 0.4f) }
    val tiles = remember {
        List(64) { i -> val q = i % 8; val r = i / 8
            bBox(TS - 0.002f, TS - 0.002f, 0.01f, if ((q + r) % 2 == 0) light else dark, 0.001f).apply { bPut(bv(BX + q * TS + TS / 2, BY - r * TS - TS / 2, 0.005f)) } }
    }
    val bars = remember { List(4) { bBox(1f, 1f, 0.014f, red, 0f) } }
    val counter = remember { bLabel(BX + 4 * TS, BY + 0.045f) }
    val table = remember { bLabel(0.27f, 1.60f) }

    fun frame(k: Int, q: Int, r: Int) {
        val s = k * TS; val l = BX + q * TS; val t = BY - r * TS; val w = 0.008f
        bars[0].bPut(bv(l + s / 2, t, 0.016f)); bars[0].bScale(s + w, w, 1f)
        bars[1].bPut(bv(l + s / 2, t - s, 0.016f)); bars[1].bScale(s + w, w, 1f)
        bars[2].bPut(bv(l, t - s / 2, 0.016f)); bars[2].bScale(w, s + w, 1f)
        bars[3].bPut(bv(l + s, t - s / 2, 0.016f)); bars[3].bScale(w, s + w, 1f)
    }
    fun sweep(k: Int) {
        if (busy || k in revealed) { if (!busy) { sel = k; frame(k, 0, 0) }; return }
        busy = true; sel = k; counting = 0
        scope.launch {
            val c = count(k); val step = maxOf(35L, 2400L / c)
            for (r in 0..8 - k) for (q in 0..8 - k) { frame(k, q, r); counting++; Sfx.snap(); delay(step) }
            revealed.add(k); Sfx.sideOk()
            busy = false
        }
    }
    LaunchedEffect(Unit) { frame(1, 0, 0) }
    Autoplay { mode -> if (mode == "solve") for (k in listOf(1, 2, 8, 3, 4, 5, 6, 7)) { sweep(k); delay(300); while (busy) delay(50); delay(400) } }

    val total = revealed.sumOf { count(it) }
    val solved = revealed.size == 8
    counter.Pill(if (sel == 0) "" else "${sel}x$sel squares: ${if (sel in revealed && !busy) count(sel) else counting}", 340, 56, 26)
    table.Panel(320, 560) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(Color(0xF0F6F1E6)).padding(18.dp)) {
            T("Size   Places", 28, KBROWN, true)
            (1..8).forEach { k -> T(if (k in revealed) "${k}x$k    ${9 - k} x ${9 - k} = ${count(k)}" else "${k}x$k    ?", 27, if (k == sel) KINK else Color(0xFF555555), k == sel) }
            Gap(8)
            T("Total: $total", 32, KGREEN, true)
        }
    }

    Puzzle(
        "7.3", "Chessboard squares", "How many squares of any size are on an 8x8 chessboard?",
        "Make a List / Table", "Pick a size. The red frame visits every place it fits. Write each count in the table, then add the table up.",
        status = if (solved) "Total: ${(1..8).joinToString(" + ") { count(it).toString() }} = $total" else if (busy) "Counting ${sel}x$sel squares..." else "Pick a square size to count (${revealed.size}/8)",
        solved = solved, tries = revealed.size, hint = if (revealed.size >= 3 && !solved) "The counts are square numbers: 64, 49, 36 ..." else null,
        onReset = { if (!busy) { revealed.clear(); sel = 0; frame(1, 0, 0) } }, onMenu = onMenu,
        scene = tiles + bars + listOf(counter, table), benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..8).forEach { k -> Btn("${k}x$k", if (k in revealed) KGREEN else if (k == sel) KBLUE else KBROWN, enabled = !busy) { sweep(k) } }
        }
    }
}
