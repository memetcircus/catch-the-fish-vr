package com.akifacar.catchthefish.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val MAXL = 7
private const val SQX = -0.17f
private const val SQY = 1.62f
private const val SQH = 0.27f      // half side of the white plane
/**
 * Line k is a x + b y = c in plane coordinates (metres from the plane centre). Picked by a search so that
 * all 21 crossings lie inside the plane, at least 2 cm apart, and no line passes near a crossing of two others.
 */
private val LINES = listOf(
    Triple(0.9987f, -0.0505f, 0.0242f),
    Triple(0.2771f, 0.9608f, -0.0009f),
    Triple(-0.8680f, 0.4965f, -0.0703f),
    Triple(0.5572f, 0.8304f, -0.0349f),
    Triple(-0.5624f, 0.8269f, 0.0034f),
    Triple(0.9387f, 0.3448f, 0.0920f),
    Triple(-0.1913f, 0.9815f, 0.1047f),
)

/** End points of line [i], clipped to the plane. */
private fun lineEnds(i: Int): Pair<Vector3, Vector3> {
    val (a, b, c) = LINES[i]
    val px = c * a; val py = c * b; val vx = -b; val vy = a
    var lo = -10f; var hi = 10f
    fun clip(p: Float, v: Float) {
        if (abs(v) < 1e-5f) return
        val t1 = (-SQH - p) / v; val t2 = (SQH - p) / v
        lo = maxOf(lo, minOf(t1, t2)); hi = minOf(hi, maxOf(t1, t2))
    }
    clip(px, vx); clip(py, vy)
    return bv(SQX + px + lo * vx, SQY + py + lo * vy, 0.02f) to bv(SQX + px + hi * vx, SQY + py + hi * vy, 0.02f)
}

/** Crossing point of lines [i] and [j]. */
private fun crossing(i: Int, j: Int): Vector3 {
    val (a, b, c) = LINES[i]; val (d, e, f) = LINES[j]
    val det = a * e - b * d
    return bv(SQX + (c * e - b * f) / det, SQY + (a * f - c * d) / det, 0.026f)
}

private fun regions(k: Int) = 1 + k * (k + 1) / 2

/** Chapter 17, problem 17.2: lay lines on a plane one at a time, count regions, then predict 15 lines. */
@Composable
fun LinesRegionsStage(onMenu: (() -> Unit)? = null) {
    var n by remember { mutableStateOf(0) }
    var maxSeen by remember { mutableStateOf(0) }
    var solved by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    val paperM = remember { pbr(0.96f, 0.95f, 0.92f, 0.9f) }
    val redM = remember { pbr(0.85f, 0.22f, 0.20f, 0.4f) }
    val dotM = remember { pbr(0.12f, 0.17f, 0.27f, 0.4f) }
    val plane = remember { bBox(SQH * 2, SQH * 2, 0.01f, paperM, 0.004f).apply { bPut(bv(SQX, SQY, 0.008f)) } }
    val lines = remember { List(MAXL) { bRod(redM, 0.0035f) } }
    val pairs = remember { (0 until MAXL).flatMap { j -> (0 until j).map { i -> i to j } } }
    val dots = remember { pairs.map { bBall(0.007f, dotM) } }
    val rows = remember { (0..MAXL).map { k -> bLabel(0.31f, 1.93f - k * 0.072f) } }
    val big = remember { bLabel(0.31f, 1.30f) }

    fun draw(animateLast: Boolean) {
        lines.forEachIndexed { i, e ->
            if (i < n) {
                val (a, b) = lineEnds(i)
                if (animateLast && i == n - 1) scope.launch {
                    val mid = lerp(a, b, 0.5f)
                    for (f in 1..18) { e.span(lerp(mid, a, f / 18f), lerp(mid, b, f / 18f)); delay(16) }
                } else e.span(a, b)
            } else e.bPut(HIDE)
        }
        pairs.forEachIndexed { p, (i, j) -> dots[p].bPut(if (j < n) crossing(i, j) else HIDE) }
    }
    fun set(x: Int) {
        val up = x > n
        n = x.coerceIn(0, MAXL); maxSeen = maxOf(maxSeen, n); draw(up); Sfx.snap()
    }
    fun guess(v: Int) { if (v == 121) solved = true else { wrong++; Sfx.wrong() } }
    LaunchedEffect(Unit) { draw(false) }
    Autoplay { mode ->
        if (mode == "solve") { repeat(5) { set(n + 1); delay(900) }; delay(600); guess(121) }
    }

    (0..MAXL).forEach { k ->
        val text = if (k <= maxSeen) "$k lines: ${regions(k)}${if (k > 0) "  (+$k)" else ""}" else ""
        rows[k].Pill(text, 260, 54, 22, if (k == n) Color(0xE02E6FC0) else Color(0xE01B2A44))
    }
    big.Pill("Regions: ${regions(n)}", 260, 70, 30, Color(0xE02F7A3E))

    Puzzle(
        "17.2", "Lines and regions", "At most how many regions do n lines split a plane into? Find the formula, then use it for n = 15.",
        "Look for a Formula", "Add one line at a time. How many new regions does each new line make?",
        status = if (solved) "R(n) = 1 + n(n+1)/2, so R(15) = 1 + 120 = 121." else if (maxSeen < 5) "Add lines and watch the regions (try up to 5)." else "Now predict: how many regions do 15 lines make?",
        solved = solved, tries = maxSeen + wrong, hint = if (wrong >= 1) "Line k adds k new regions. Add 1 + 1 + 2 + 3 + ... + 15." else null,
        onReset = { n = 0; maxSeen = 0; solved = false; wrong = 0; draw(false) }, onMenu = onMenu,
        scene = listOf(plane) + lines + dots + rows + listOf(big), benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("-1", enabled = !solved) { set(n - 1) }; T("$n lines", 30, KINK, true); Btn("+1", enabled = !solved) { set(n + 1) }
            if (maxSeen >= 5 && !solved) {
                Gap(0); T("   15 lines:", 28, KINK, true)
                listOf(120, 121, 136).forEach { v -> Btn("$v") { guess(v) } }
            }
        }
    }
}
