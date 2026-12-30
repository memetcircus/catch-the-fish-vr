package com.akifacar.catchthefish.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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

private val CAP = listOf(8, 5, 3)
private val JX = listOf(-0.27f, 0.03f, 0.29f)
private val JW = listOf(0.17f, 0.15f, 0.13f)
private const val U = 0.062f      // metres per gallon
private const val BASE = 1.30f

/** Chapter 10, problem 10.7: pour water between 8, 5 and 3 gallon jugs until two of them hold 4. */
@Composable
fun JugsStage(onMenu: (() -> Unit)? = null) {
    val scope = rememberCoroutineScope()
    val water = remember { mutableStateListOf(8, 0, 0) }
    var from by remember { mutableStateOf(-1) }
    var moves by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    val solved = water[0] == 4 && water[1] == 4

    val glassM = remember { pbr(0.86f, 0.92f, 0.95f, 0.15f) }
    val pickedM = remember { pbr(0.99f, 0.85f, 0.55f, 0.3f) }
    val waterM = remember { pbr(0.18f, 0.50f, 0.92f, 0.15f) }
    val tickM = remember { pbr(0.25f, 0.30f, 0.38f, 0.6f) }
    val glass = remember { CAP.indices.map { i -> bBox(JW[i], CAP[i] * U, 0.01f, glassM, 0.004f).apply { bPut(bv(JX[i], BASE + CAP[i] * U / 2, 0.006f)) } } }
    val picked = remember { CAP.indices.map { i -> bBox(JW[i] + 0.016f, CAP[i] * U + 0.016f, 0.006f, pickedM, 0.006f) } }
    val fill = remember { CAP.indices.map { i -> bBox(JW[i] - 0.016f, 1f, 0.02f, waterM, 0f) } }
    val ticks = remember { CAP.indices.flatMap { i -> (1 until CAP[i]).map { g -> bBox(0.03f, 0.004f, 0.024f, tickM, 0f).apply { bPut(bv(JX[i] - JW[i] / 2 + 0.02f, BASE + g * U, 0.02f)) } } } }
    val tags = remember { CAP.indices.map { i -> bLabel(JX[i], BASE + CAP[i] * U + 0.045f) } }
    val taps = remember { CAP.indices.map { i -> bLabel(JX[i], BASE + CAP[i] * U / 2, 0.04f) } }
    val levels = remember { FloatArray(3) }

    fun level(i: Int, gal: Int, ms: Int) {
        val h = maxOf(gal * U, 0.00001f); val c = bv(JX[i], BASE + h / 2 + 0.004f, 0.02f)
        if (ms == 0) { fill[i].bPut(c); fill[i].bScale(1f, h, 1f) } else scope.launch { launch { tweenTo(fill[i], c, ms) }; tweenScale(fill[i], Vector3(1f, levels[i], 1f), Vector3(1f, h, 1f), ms) }
        levels[i] = h
    }
    fun mark(i: Int) = picked.forEachIndexed { k, e -> e.bPut(if (k == i) bv(JX[k], BASE + CAP[k] * U / 2, 0.001f) else HIDE) }
    fun pour(a: Int, b: Int) {
        if (busy || solved || a == b) return
        val amt = minOf(water[a], CAP[b] - water[b])
        if (amt <= 0) { Sfx.wrong(); return }
        busy = true; moves++
        water[a] = water[a] - amt; water[b] = water[b] + amt
        level(a, water[a], 550); level(b, water[b], 550); Sfx.snap()
        scope.launch { delay(600); busy = false }
    }
    fun tap(i: Int) {
        if (busy || solved) return
        if (from < 0) { if (water[i] > 0) { from = i; mark(i) } else Sfx.wrong(); return }
        val a = from; from = -1; mark(-1)
        pour(a, i)
    }
    fun reset() { water[0] = 8; water[1] = 0; water[2] = 0; from = -1; mark(-1); moves = 0; CAP.indices.forEach { level(it, water[it], 400) } }
    LaunchedEffect(Unit) { CAP.indices.forEach { level(it, water[it], 0) } }
    Autoplay { mode ->
        if (mode == "solve") for ((a, b) in listOf(0 to 1, 1 to 2, 2 to 0, 1 to 2, 0 to 1, 1 to 2, 2 to 0)) {
            tap(a); delay(500); tap(b); delay(900)
        }
    }

    CAP.indices.forEach { i ->
        tags[i].Pill("${water[i]} / ${CAP[i]} gal", 190, 56, 24, if (from == i) Color(0xE0B07A1E) else Color(0xE01B2A44))
        taps[i].TapArea((JW[i] * 1000).toInt(), (CAP[i] * U * 1000).toInt()) { tap(i) }
    }

    Puzzle(
        "10.7", "Three jugs", "An 8-gallon jug is full. The 5 and 3 gallon jugs are empty. Pour, without spilling, until two jugs hold 4 gallons.",
        "Use Logic", "A pour stops when the first jug is empty or the second is full. Tap a jug, then the jug to pour into.",
        status = if (solved) "Done in $moves pours: 4 and 4!" else if (from >= 0) "Pour the ${CAP[from]}-gallon jug into which jug?" else "Tap a jug to pour from, then the jug to pour into.",
        solved = solved, tries = moves, hint = if (moves >= 8 && !solved) "Fill the 5 from the 8, then fill the 3 from the 5." else null,
        onReset = { if (!busy) reset() }, onMenu = onMenu,
        scene = picked + glass + ticks + fill + tags + taps, benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            for (a in 0..2) for (b in 0..2) if (a != b) Btn("${CAP[a]} > ${CAP[b]}", KBROWN, enabled = !busy && !solved) { from = -1; mark(-1); pour(a, b) }
        }
    }
}
