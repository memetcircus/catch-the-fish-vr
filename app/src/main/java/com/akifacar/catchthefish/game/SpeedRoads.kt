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
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val KM = 0.0024f          // metres of board per km
private const val X0 = -0.42f           // where both roads start
private val ROAD_Y = listOf(1.80f, 1.52f)
private val HOURS = listOf(5f, 4.8f)

/** Chapter 4, problem 4.4: two trips on the same road, drawn as hour blocks; find the speed where they end together. */
@Composable
fun SpeedEquationStage(onMenu: (() -> Unit)? = null) {
    val scope = rememberCoroutineScope()
    var v by remember { mutableStateOf(40) }
    var moves by remember { mutableStateOf(0) }

    val road = remember { pbr(0.22f, 0.22f, 0.24f, 0.9f) }
    val mats = remember { listOf(listOf(pbr(0.25f, 0.55f, 0.92f, 0.5f), pbr(0.55f, 0.75f, 0.98f, 0.5f)), listOf(pbr(0.96f, 0.60f, 0.22f, 0.5f), pbr(0.99f, 0.80f, 0.50f, 0.5f))) }
    val roads = remember { ROAD_Y.map { y -> bBox(0.88f, 0.075f, 0.006f, road, 0f).apply { bPut(bv(0f, y, 0.003f)) } } }
    // Five hour blocks per trip; the last block of trip 2 is 0.8 of an hour.
    val blocks = remember { List(2) { t -> List(5) { i -> bBox(1f, 0.05f, 0.012f, mats[t][i % 2], 0f) } } }
    val cars = remember { List(2) { t -> bBox(0.04f, 0.028f, 0.03f, pbr(0.85f, 0.2f, 0.2f, 0.4f), 0.006f) } }
    val gapBar = remember { bRod(pbr(0.98f, 0.82f, 0.2f, 0.4f), 0.005f) }
    val finish = remember { bRod(pbr(0.2f, 0.75f, 0.35f, 0.4f), 0.006f) }
    val tripTags = remember { ROAD_Y.map { y -> bLabel(-0.22f, y + 0.08f) } }
    val kmTags = remember { ROAD_Y.map { y -> bLabel(0.33f, y + 0.08f) } }
    val gapTag = remember { bLabel(0f, (ROAD_Y[0] + ROAD_Y[1]) / 2) }
    val widths = remember { Array(2) { FloatArray(5) { 0.001f } } }

    fun end(t: Int, speed: Int) = X0 + HOURS[t] * (speed + 2 * t) * KM
    fun layout(speed: Int, ms: Int) {
        for (t in 0..1) {
            val per = (speed + 2 * t) * KM
            for (i in 0..4) {
                val frac = if (t == 1 && i == 4) 0.8f else 1f
                val w = per * frac - 0.004f
                val c = bv(X0 + i * per + per * frac / 2, ROAD_Y[t], 0.01f)
                val b = blocks[t][i]; val from = Vector3(widths[t][i], 1f, 1f); widths[t][i] = w
                if (ms == 0) { b.bPut(c); b.bScale(w, 1f, 1f) } else scope.launch { launch { tweenTo(b, c, ms) }; tweenScale(b, from, Vector3(w, 1f, 1f), ms) }
            }
            val car = bv(end(t, speed) + 0.024f, ROAD_Y[t], 0.02f)
            if (ms == 0) cars[t].bPut(car) else scope.launch { tweenTo(cars[t], car, ms) }
        }
        val a = end(0, speed); val b = end(1, speed); val my = (ROAD_Y[0] + ROAD_Y[1]) / 2
        if (abs(a - b) < 0.001f) {
            gapBar.bPut(HIDE)
            finish.span(bv(a, ROAD_Y[0] + 0.05f, 0.02f), bv(a, ROAD_Y[1] - 0.05f, 0.02f))
        } else {
            finish.bPut(HIDE)
            gapBar.span(bv(minOf(a, b), my, 0.02f), bv(maxOf(a, b), my, 0.02f))
        }
    }
    fun set(x: Int) { val nv = x.coerceIn(30, 70); if (nv == v) return; v = nv; moves++; Sfx.snap(); layout(v, 420) }
    LaunchedEffect(Unit) { layout(v, 0) }

    val d1 = 5.0 * v
    val d2 = (v + 2) * 4.8
    val diff = d2 - d1
    val solved = abs(diff) < 1e-6
    tripTags[0].Pill("Trip 1: 5 h x $v km/h", 330, 56, 24, Color(0xE01F4E8C))
    tripTags[1].Pill("Trip 2: 4.8 h x ${v + 2} km/h", 330, 56, 24, Color(0xE0A0601A))
    kmTags[0].Pill("${"%.0f".format(d1)} km", 150, 56, 24)
    kmTags[1].Pill("${if (d2 % 1.0 == 0.0) "%.0f".format(d2) else "%.1f".format(d2)} km", 150, 56, 24)
    gapTag.Pill(if (solved) "Same place!" else "gap ${"%.1f".format(abs(diff))} km", 220, 52, 22, if (solved) Color(0xE02E7D46) else Color(0xE0A8452A))

    Autoplay { mode -> if (mode == "solve") for (x in listOf(45, 52, 50, 49, 48)) { set(x); delay(1400) } }

    Puzzle(
        "4.4", "York to Starwood",
        "Ali drives for 5 hours at constant speed. At 2 km/h faster he arrives 12 minutes (0.2 h) earlier. How far is it?",
        "Solve an Equation", "Each block is one hour of driving. Both trips are the same road, so both cars must stop at the same place.",
        status = if (solved) "Match! 5 x $v = ${v + 2} x 4.8 = ${d1.toInt()} km." else if (diff > 0) "Trip 2 goes too far. Try a higher speed." else "Trip 2 falls short. Try a lower speed.",
        solved = solved, tries = moves, hint = if (moves >= 6 && !solved) "Write 5v = (v + 2) x 4.8 and solve for v." else null,
        onReset = { v = 40; moves = 0; layout(40, 420) }, onMenu = onMenu,
        scene = roads + blocks.flatten() + cars + listOf(gapBar, finish) + tripTags + kmTags + listOf(gapTag), benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("-5") { set(v - 5) }; Btn("-1") { set(v - 1) }
            T("Speed: $v km/h", 36, KINK, true)
            Btn("+1") { set(v + 1) }; Btn("+5") { set(v + 5) }
        }
    }
}
