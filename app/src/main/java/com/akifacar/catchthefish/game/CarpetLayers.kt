package com.akifacar.catchthefish.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private const val COLS = 10
private const val ROWS = 7
private const val CS = 0.056f
private const val X0 = -0.44f
private const val Y0 = 1.90f
private fun cellAt(i: Int, layer: Int) = bv(X0 + (i % COLS) * CS + CS / 2, Y0 - (i / COLS) * CS, 0.006f + layer * 0.012f)

/** Chapter 13, problem 13.1: three carpets (100 m2) on a 70 m2 floor, 16 m2 doubled. Find the triple area. */
@Composable
fun CarpetStage(onMenu: (() -> Unit)? = null) {
    var x3 by remember { mutableStateOf(0) }
    var moves by remember { mutableStateOf(0) }
    val x2 = 16
    val x1 = 70 - x2 - x3
    val total = x1 + 2 * x2 + 3 * x3
    val solved = total == 100

    val mats = remember { listOf(pbr(0.55f, 0.75f, 0.35f, 0.8f), pbr(0.25f, 0.50f, 0.85f, 0.8f), pbr(0.85f, 0.30f, 0.25f, 0.8f)) }
    val tiles = remember { List(3) { layer -> List(COLS * ROWS) { bBox(CS - 0.006f - layer * 0.004f, CS - 0.006f - layer * 0.004f, 0.01f, mats[layer], 0.002f) } } }
    val table = remember { bLabel(0.30f, 1.62f) }

    /** Cells 0 until x3 get three layers, the next 16 get two, the rest one. */
    fun draw(t: Int) {
        for (i in 0 until COLS * ROWS) {
            val n = if (i < t) 3 else if (i < t + x2) 2 else 1
            for (layer in 0..2) tiles[layer][i].bPut(if (layer < n) cellAt(i, layer) else HIDE)
        }
    }
    fun set(v: Int) { val nv = v.coerceIn(0, 27); if (nv == x3) { Sfx.wrong(); return }; x3 = nv; moves++; draw(nv); Sfx.snap() }
    LaunchedEffect(Unit) { draw(0) }
    Autoplay { mode -> if (mode == "solve") { repeat(10) { set(x3 + 1); delay(450) }; delay(1200); repeat(3) { set(x3 - 1); delay(700) } } }

    table.Panel(300, 420) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(Color(0xF0F6F1E6)).padding(18.dp)) {
            T("Floor: 70 m2", 26, KBROWN, true)
            T("1 layer:  $x1", 28, Color(0xFF4E7A2A), true)
            T("2 layers: $x2", 28, Color(0xFF2E5FA8), true)
            T("3 layers: $x3", 28, Color(0xFFB03A2E), true)
            Gap(10)
            T("Carpet used:", 26, KBROWN, true)
            T("$x1 + 2x$x2 + 3x$x3", 28, KINK)
            T("= $total m2", 34, if (solved) KGREEN else KRED, true)
            T("Need 100 m2", 24, Color(0xFF666666))
        }
    }

    Puzzle(
        "13.1", "Carpets", "Three carpets total 100 m2 cover a 70 m2 room. 16 m2 is covered twice. How much is covered three times?",
        "Equivalent Problem", "Count the same carpet two ways: by layers on each square, and by total area. Each red square uses three squares of carpet.",
        status = if (solved) "Yes! $x1 + 2 x 16 + 3 x $x3 = 100. Three layers cover $x3 m2." else if (total > 100) "Too much carpet: $total m2. Take some triple squares away." else "Add triple squares until the carpet used reaches 100 m2.",
        solved = solved, tries = moves, hint = if (moves >= 6 && !solved) "Every triple square adds 2 m2 of carpet compared with a single one." else null,
        onReset = { x3 = 0; moves = 0; draw(0) }, onMenu = onMenu,
        scene = tiles.flatten() + listOf(table), benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("- triple", enabled = x3 > 0) { set(x3 - 1) }
            T("3 layers: $x3 m2", 34, KINK, true)
            Btn("+ triple", enabled = x3 < 27) { set(x3 + 1) }
        }
    }
}
