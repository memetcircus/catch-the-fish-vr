package com.akifacar.catchthefish.game

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val QUAD = listOf(2 to 0, 5 to 2, 3 to 5, 0 to 3)
private val QNAMES = listOf("A", "B", "C", "D")
private const val GS = 0.085f          // grid step (m); the tap panel uses 85 dp per step
private const val GX = -0.12f
private const val GY = 1.60f
private fun gp(x: Int, y: Int, dz: Float = 0.02f) = bv(GX + (x - 3) * GS, GY + (y - 3) * GS, dz)

/** Chapter 20, problem 20.2: peg the four corners on a grid, then read the area off the surrounding box. */
@Composable
fun CoordinatesStage(onMenu: (() -> Unit)? = null) {
    var placed by remember { mutableStateOf(0) }
    var wrong by remember { mutableStateOf(0) }
    var solved by remember { mutableStateOf(false) }
    val first = "Peg A(2,0). Tap the grid."
    var msg by remember { mutableStateOf(first) }
    val scope = rememberCoroutineScope()

    val boardM = remember { pbr(0.95f, 0.94f, 0.90f, 0.9f) }
    val holeM = remember { pbr(0.55f, 0.50f, 0.44f, 0.8f) }
    val axisM = remember { pbr(0.25f, 0.25f, 0.28f, 0.6f) }
    val pegM = remember { pbr(0.12f, 0.17f, 0.27f, 0.4f) }
    val ropeM = remember { pbr(0.85f, 0.22f, 0.20f, 0.4f) }
    val boxM = remember { pbr(0.18f, 0.48f, 0.85f, 0.4f) }
    val badM = remember { pbr(0.90f, 0.30f, 0.20f, 0.4f) }
    val plate = remember { bBox(GS * 6.8f, GS * 6.8f, 0.01f, boardM, 0.006f).apply { bPut(bv(GX, GY, 0.006f)) } }
    val holes = remember { (0..6).flatMap { x -> (0..6).map { y -> bDisc(0.006f, 0.002f, holeM).apply { bPut(gp(x, y, 0.012f)) } } } }
    val axes = remember {
        listOf(bRod(axisM, 0.0025f).apply { span(gp(0, 0, 0.013f), gp(6, 0, 0.013f)) }, bRod(axisM, 0.0025f).apply { span(gp(0, 0, 0.013f), gp(0, 6, 0.013f)) })
    }
    val pegs = remember { QUAD.map { bBall(0.012f, pegM) } }
    val ropes = remember { List(4) { bRod(ropeM, 0.004f) } }
    val box = remember { List(4) { bRod(boxM, 0.0025f) } }
    val bad = remember { bBall(0.012f, badM) }
    val names = remember { QUAD.map { bLabel(0f, 0f, 0.03f).apply { bPut(HIDE) } } }
    val xNums = remember { (0..6).map { x -> bLabel(GX + (x - 3) * GS, GY - 3 * GS - 0.068f, 0.02f) } }
    val yNums = remember { (0..6).map { y -> bLabel(GX - 3 * GS - 0.068f, GY + (y - 3) * GS, 0.02f) } }
    val list = remember { QUAD.indices.map { k -> bLabel(0.33f, 1.86f - k * 0.08f) } }
    val tapper = remember { bLabel(GX, GY, 0.04f) }

    fun draw() {
        pegs.forEachIndexed { k, e -> e.bPut(if (k < placed) gp(QUAD[k].first, QUAD[k].second, 0.024f) else HIDE) }
        names.forEachIndexed { k, e -> e.bPut(if (k < placed) gp(QUAD[k].first, QUAD[k].second, 0.03f).let { Vector3(it.x + 0.03f, it.y + 0.03f, it.z) } else HIDE) }
        ropes.forEachIndexed { k, e ->
            val n = (k + 1) % 4
            if (n < placed && n != 0 || (k == 3 && placed == 4)) e.span(gp(QUAD[k].first, QUAD[k].second, 0.022f), gp(QUAD[n].first, QUAD[n].second, 0.022f)) else e.bPut(HIDE)
        }
        val corners = listOf(0 to 0, 5 to 0, 5 to 5, 0 to 5)
        box.forEachIndexed { k, e ->
            if (placed == 4) { val a = corners[k]; val b = corners[(k + 1) % 4]; e.span(gp(a.first, a.second, 0.018f), gp(b.first, b.second, 0.018f)) } else e.bPut(HIDE)
        }
    }
    fun tapAt(x: Int, y: Int) {
        if (placed >= 4 || solved) return
        if (QUAD[placed] == x to y) {
            placed++; Sfx.snap()
            msg = if (placed < 4) "Good. Now peg ${QNAMES[placed]}(${QUAD[placed].first},${QUAD[placed].second})." else "Drawn. The blue box is 5 by 5. What is the area of ABCD?"
            draw()
        } else {
            wrong++; Sfx.wrong()
            msg = "That is ($x,$y). ${QNAMES[placed]} is at (${QUAD[placed].first},${QUAD[placed].second}): x across, y up."
            scope.launch { bad.bPut(gp(x, y, 0.024f)); delay(700); bad.bPut(HIDE) }
        }
    }
    fun answer(a: Int) { if (a == 13) { solved = true; Sfx.sideOk() } else { wrong++; Sfx.wrong(); msg = "Not $a. Box 25 minus the four corner triangles." } }
    fun reset() { placed = 0; wrong = 0; solved = false; msg = first; draw() }
    LaunchedEffect(Unit) { draw() }
    Autoplay { mode ->
        if (mode == "solve") { tapAt(1, 1); delay(900); QUAD.forEach { (x, y) -> tapAt(x, y); delay(800) }; delay(800); answer(13) }
    }

    tapper.Panel(595, 595) {
        Box(Modifier.fillMaxSize().pointerInput(Unit) {
            detectTapGestures { o ->
                val cell = size.width / 7f
                val x = (o.x / cell).toInt().coerceIn(0, 6); val y = 6 - (o.y / cell).toInt().coerceIn(0, 6)
                tapAt(x, y)
            }
        })
    }
    names.forEachIndexed { k, e -> e.Pill(QNAMES[k], 40, 40, 22, Color(0xE0A8452A)) }
    xNums.forEachIndexed { x, e -> e.Pill("$x", 44, 44, 24, Color(0x00000000), KINK) }
    yNums.forEachIndexed { y, e -> e.Pill("$y", 44, 44, 24, Color(0x00000000), KINK) }
    list.forEachIndexed { k, e ->
        val (x, y) = QUAD[k]
        e.Pill("${QNAMES[k]}($x,$y)", 170, 52, 24, if (k < placed) Color(0xE02F7A3E) else if (k == placed) Color(0xE02E6FC0) else Color(0xE01B2A44))
    }

    Puzzle(
        "20.2", "Quadrilateral ABCD", "Find the area of ABCD with A(2,0), B(5,2), C(3,5), D(0,3).",
        "Use Coordinates", "Put the points on a grid. Then count: a square around it, minus the corner triangles.",
        status = if (solved) "Area = 5 x 5 box (25) minus four corner triangles (3 each) = 13." else msg,
        solved = solved, tries = placed + wrong, hint = if (placed == 4 && wrong >= 1) "Each corner triangle has legs 2 and 3, so area 3." else null,
        onReset = { reset() }, onMenu = onMenu,
        scene = listOf(plate) + holes + axes + box + ropes + pegs + listOf(bad) + names + xNums + yNums + list + listOf(tapper), benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (placed == 4 && !solved) { T("Area of ABCD:", 28, KINK, true); listOf(12, 13, 14).forEach { a -> Btn("$a") { answer(a) } } }
            else T(if (solved) "13 square units" else "Pegged ${placed} of 4", 28, KINK, true)
        }
    }
}
