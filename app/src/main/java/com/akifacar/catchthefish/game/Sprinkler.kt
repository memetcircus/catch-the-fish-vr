package com.akifacar.catchthefish.game

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val SCX = -0.15f
private const val SCY = 1.60f
private const val SR = 0.27f            // 3 m on the lawn
private const val GX0 = 0.17f; private const val GX1 = 0.40f
private const val GY0 = 1.36f; private const val GY1 = 1.80f

/** Area in m2 of the rectangle in a radius-3 circle whose corner sits at [deg] degrees. */
internal fun sprinklerArea(deg: Int): Double { val r = deg * PI / 180; return 36 * cos(r) * sin(r) }

private fun graphPoint(deg: Int, dz: Float = 0.02f) =
    bv(GX0 + (deg - 5) / 80f * (GX1 - GX0), GY0 + (sprinklerArea(deg) / 18.0).toFloat() * (GY1 - GY0), dz)

/** Chapter 22, problem 22.4: a rectangle with its corners on the sprinkler circle. Push it to the extremes to find the largest area. */
@Composable
fun SprinklerStage(onMenu: (() -> Unit)? = null) {
    var deg by remember { mutableStateOf(15) }
    var moves by remember { mutableStateOf(0) }
    val seen = remember { mutableStateListOf(15) }
    val area = sprinklerArea(deg)
    val solved = deg == 45

    val rimM = remember { pbr(0.16f, 0.40f, 0.70f, 0.5f) }
    val waterM = remember { pbr(0.62f, 0.80f, 0.95f, 0.6f) }
    val lawnM = remember { pbr(0.55f, 0.75f, 0.38f, 0.7f) }
    val edgeM = remember { pbr(0.12f, 0.17f, 0.27f, 0.4f) }
    val cornerM = remember { pbr(0.55f, 0.55f, 0.58f, 0.5f) }
    val handM = remember { pbr(0.95f, 0.55f, 0.15f, 0.4f) }
    val headM = remember { pbr(0.85f, 0.22f, 0.20f, 0.4f) }
    val diagM = remember { pbr(0.18f, 0.48f, 0.85f, 0.4f) }
    val axisM = remember { pbr(0.25f, 0.25f, 0.28f, 0.6f) }
    val dotM = remember { pbr(0.18f, 0.48f, 0.85f, 0.4f) }
    val paperM = remember { pbr(0.95f, 0.94f, 0.90f, 0.9f) }

    val rim = remember { bDisc(SR + 0.008f, 0.003f, rimM).apply { bPut(bv(SCX, SCY, 0.003f)) } }
    val water = remember { bDisc(SR, 0.004f, waterM).apply { bPut(bv(SCX, SCY, 0.006f)) } }
    val lawn = remember { bBox(1f, 1f, 0.004f, lawnM, 0f) }
    val edges = remember { List(4) { bRod(edgeM, 0.003f) } }
    val diag = remember { bRod(diagM, 0.002f) }
    val corners = remember { List(4) { k -> bBall(if (k == 0) 0.016f else 0.010f, if (k == 0) handM else cornerM) } }
    val head = remember { bBall(0.012f, headM).apply { bPut(bv(SCX, SCY, 0.02f)) } }
    val paper = remember { bBox(GX1 - GX0 + 0.06f, GY1 - GY0 + 0.08f, 0.006f, paperM, 0.004f).apply { bPut(bv((GX0 + GX1) / 2, (GY0 + GY1) / 2 + 0.01f, 0.004f)) } }
    val axes = remember {
        listOf(bRod(axisM, 0.002f).apply { span(bv(GX0 - 0.01f, GY0, 0.012f), bv(GX1 + 0.01f, GY0, 0.012f)) }, bRod(axisM, 0.002f).apply { span(bv(GX0 - 0.01f, GY0, 0.012f), bv(GX0 - 0.01f, GY1 + 0.02f, 0.012f)) })
    }
    val steps = remember { (5..85 step 5).toList() }
    val dots = remember { steps.map { bBall(0.006f, dotM) } }
    val now = remember { bBall(0.010f, handM) }
    val sizeTag = remember { bLabel(SCX, SCY - SR - 0.035f, 0.03f) }
    val areaTag = remember { bLabel((GX0 + GX1) / 2, 1.91f, 0.03f) }
    val graphTag = remember { bLabel((GX0 + GX1) / 2, GY0 - 0.035f, 0.03f) }
    val tapper = remember { bLabel(SCX, SCY, 0.04f) }

    fun draw() {
        val r = deg * PI / 180
        val dx = (SR * cos(r)).toFloat(); val dy = (SR * sin(r)).toFloat()
        val pts = listOf(bv(SCX + dx, SCY + dy, 0.016f), bv(SCX - dx, SCY + dy, 0.016f), bv(SCX - dx, SCY - dy, 0.016f), bv(SCX + dx, SCY - dy, 0.016f))
        lawn.bPut(bv(SCX, SCY, 0.010f)); lawn.bScale(2 * dx, 2 * dy, 1f)
        edges.forEachIndexed { k, e -> e.span(pts[k], pts[(k + 1) % 4]) }
        diag.span(bv(SCX + dx, SCY + dy, 0.018f), bv(SCX - dx, SCY - dy, 0.018f))
        corners.forEachIndexed { k, e -> e.bPut(bv(pts[k].x, pts[k].y, 0.024f)) }
        dots.forEachIndexed { k, e -> e.bPut(if (steps[k] in seen) graphPoint(steps[k]) else HIDE) }
        now.bPut(graphPoint(deg, 0.024f))
    }
    fun setDeg(v: Int) {
        val nd = (((v / 5f).roundToInt()) * 5).coerceIn(5, 85)
        if (nd == deg || solved) return
        deg = nd; moves++
        if (nd !in seen) seen.add(nd)
        if (nd == 45) Sfx.sideOk() else Sfx.snap()
        draw()
    }
    fun reset() { deg = 15; moves = 0; seen.clear(); seen.add(15); draw() }
    LaunchedEffect(Unit) { draw() }
    Autoplay { mode ->
        if (mode == "solve") listOf(5, 25, 85, 75, 60, 35, 55, 40, 50, 45).forEach { setDeg(it); delay(900) }
    }

    tapper.Panel(600, 600) {
        Box(Modifier.fillMaxSize().pointerInput(Unit) {
            detectTapGestures { o ->
                val dx = o.x - size.width / 2f; val dy = size.height / 2f - o.y
                if (abs(dx) + abs(dy) > size.width * 0.08f) setDeg(Math.toDegrees(atan2(abs(dy), abs(dx)).toDouble()).roundToInt())
            }
        })
    }
    val r = deg * PI / 180
    sizeTag.Pill("${"%.1f".format(6 * cos(r))} m x ${"%.1f".format(6 * sin(r))} m", 240, 46, 22)
    areaTag.Pill("Area ${"%.2f".format(area)} m2", 240, 56, 26, if (solved) Color(0xE02F7A3E) else Color(0xE01B2A44))
    graphTag.Pill("angle 5 to 85", 200, 40, 18, Color(0x00000000), KINK)

    Puzzle(
        "22.4", "Sprinkler", "A sprinkler waters a circle of radius 3 m. A rectangle with its corners on the circle is watered. What is the largest possible area?",
        "Extreme Cases", "Squash the rectangle very flat or very tall: the area almost vanishes. The best shape is in between.",
        status = if (solved) "The square wins: 18 m2 (diagonal 6, sides 6/sqrt 2)." else "Tap the circle edge to move the orange corner. Try the extremes too.",
        solved = solved, tries = moves, hint = if (moves >= 6 && !solved) "Area = 18 x sin(2 x angle). When is sin biggest?" else null,
        onReset = { reset() }, onMenu = onMenu,
        scene = listOf(rim, water, lawn) + edges + listOf(diag) + corners + listOf(head, paper) + axes + dots + listOf(now, sizeTag, areaTag, graphTag, tapper),
        benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("-5") { setDeg(deg - 5) }
            T("Corner at $deg", 30, KINK, true)
            Btn("+5") { setDeg(deg + 5) }
        }
    }
}
