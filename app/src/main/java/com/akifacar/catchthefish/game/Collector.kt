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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val CU = 0.09f            // metres per map unit; the tap strip uses 90 dp per unit
private const val CX = -0.36f           // x of map unit 0
private const val PIPE_Y = 1.47f
private fun cp(x: Float, y: Float, dz: Float = 0.02f) = bv(CX + x * CU, PIPE_Y + y * CU, dz)
private const val AX = 1f; private const val AY = 2f
private const val YX = 7f; private const val YY = 1f

internal fun pipeLength(k: Float) = sqrt((k - AX) * (k - AX) + AY * AY) + sqrt((YX - k) * (YX - k) + YY * YY)

/** Chapter 21, problem 21.1: slide the collector K along the pipeline. A mirror image of well A shows the shortest pipe. */
@Composable
fun CollectorStage(onMenu: (() -> Unit)? = null) {
    var k by remember { mutableStateOf(0f) }
    var moves by remember { mutableStateOf(0) }
    var best by remember { mutableStateOf(pipeLength(0f)) }
    val scope = rememberCoroutineScope()
    val total = pipeLength(k)
    val solved = abs(k - 5f) < 0.01f
    val mirror = moves >= 6 || solved

    val groundM = remember { pbr(0.80f, 0.74f, 0.58f, 0.9f) }
    val pipeM = remember { pbr(0.48f, 0.35f, 0.18f, 0.5f) }
    val wellM = remember { pbr(0.12f, 0.17f, 0.27f, 0.4f) }
    val ghostM = remember { pbr(0.55f, 0.62f, 0.75f, 0.7f) }
    val redM = remember { pbr(0.85f, 0.22f, 0.20f, 0.4f) }
    val blueM = remember { pbr(0.18f, 0.48f, 0.85f, 0.4f) }
    val kM = remember { pbr(0.95f, 0.66f, 0.23f, 0.4f) }
    val tickM = remember { pbr(0.35f, 0.27f, 0.15f, 0.7f) }

    val ground = remember { bBox(CU * 8.8f, CU * 5.0f, 0.008f, groundM, 0.004f).apply { bPut(cp(4f, 0f, 0.004f)) } }
    val pipe = remember { bRod(pipeM, 0.008f).apply { span(cp(-0.2f, 0f, 0.014f), cp(8.2f, 0f, 0.014f)) } }
    val ticks = remember { (0..8).map { x -> bBox(0.004f, 0.026f, 0.004f, tickM, 0.001f).apply { bPut(cp(x.toFloat(), 0f, 0.022f)) } } }
    val tickNums = remember { (0..8).map { x -> bLabel(CX + x * CU, PIPE_Y - 0.035f) } }
    val wellA = remember { bBox(0.03f, 0.05f, 0.03f, wellM, 0.004f).apply { bPut(cp(AX, AY, 0.03f)) } }
    val wellY = remember { bBox(0.03f, 0.05f, 0.03f, wellM, 0.004f).apply { bPut(cp(YX, YY, 0.03f)) } }
    val ghost = remember { bBox(0.03f, 0.05f, 0.03f, ghostM, 0.004f) }
    val pipeAK = remember { bRod(redM, 0.005f) }
    val pipeKY = remember { bRod(redM, 0.005f) }
    val ghostLine = remember { bRod(blueM, 0.0025f) }
    val ghostAK = remember { bRod(ghostM, 0.0025f) }
    val kBall = remember { bBall(0.018f, kM).apply { bPut(cp(0f, 0f, 0.03f)) } }
    val nameA = remember { bLabel(CX + AX * CU - 0.05f, PIPE_Y + AY * CU + 0.03f, 0.03f) }
    val nameY = remember { bLabel(CX + YX * CU + 0.05f, PIPE_Y + YY * CU + 0.03f, 0.03f) }
    val nameG = remember { bLabel(0f, 0f, 0.03f).apply { bPut(HIDE) } }
    val nameK = remember { bLabel(0f, 0f, 0.04f) }
    val totalTag = remember { bLabel(0.26f, 1.90f, 0.03f) }
    val bestTag = remember { bLabel(0.26f, 1.83f, 0.03f) }
    val tapper = remember { bLabel(CX + 4 * CU, PIPE_Y, 0.04f) }

    fun draw() {
        pipeAK.span(cp(AX, AY, 0.024f), cp(k, 0f, 0.024f))
        pipeKY.span(cp(k, 0f, 0.024f), cp(YX, YY, 0.024f))
        nameK.bPut(cp(k, 0.45f, 0.04f))
        if (moves >= 6 || abs(k - 5f) < 0.01f) {
            ghost.bPut(cp(AX, -AY, 0.03f)); nameG.bPut(cp(AX - 0.55f, -AY, 0.03f))
            ghostLine.span(cp(AX, -AY, 0.018f), cp(YX, YY, 0.018f))
            ghostAK.span(cp(AX, -AY, 0.02f), cp(k, 0f, 0.02f))
        } else { ghost.bPut(HIDE); nameG.bPut(HIDE); ghostLine.bPut(HIDE); ghostAK.bPut(HIDE) }
    }
    fun moveTo(v: Float) {
        val nk = ((v * 2).roundToInt() / 2f).coerceIn(0f, 8f)
        if (nk == k || solved) return
        k = nk; moves++
        best = minOf(best, pipeLength(nk))
        if (abs(nk - 5f) < 0.01f) Sfx.sideOk() else Sfx.snap()
        scope.launch { tweenTo(kBall, cp(nk, 0f, 0.03f)) }
        draw()
    }
    fun reset() { k = 0f; moves = 0; best = pipeLength(0f); kBall.bPut(cp(0f, 0f, 0.03f)); draw() }
    LaunchedEffect(Unit) { draw() }
    Autoplay { mode ->
        if (mode == "solve") listOf(2f, 3.5f, 6f, 4.5f, 7f, 3f, 5f).forEach { moveTo(it); delay(1100) }
    }

    tapper.Panel(760, 110) {
        Box(Modifier.fillMaxSize().pointerInput(Unit) {
            detectTapGestures { o -> moveTo((o.x / size.width * 760f - 20f) / 90f) }
        })
    }
    tickNums.forEachIndexed { x, e -> e.Pill("$x", 44, 44, 24, Color(0x00000000), KINK) }
    nameA.Pill("A", 44, 44, 24)
    nameY.Pill("Y", 44, 44, 24)
    nameG.Pill(if (mirror) "A'" else "", 50, 44, 22, Color(0xC06A7FA6))
    nameK.Pill("K", 44, 44, 24, Color(0xE0C77A16))
    totalTag.Pill("A-K-Y  ${"%.2f".format(total)}", 260, 56, 26, if (solved) Color(0xE02F7A3E) else Color(0xE01B2A44))
    bestTag.Pill("best so far  ${"%.2f".format(best)}", 260, 46, 20, Color(0xC0384A66))

    Puzzle(
        "21.1", "Oil wells", "Wells A and Y connect to a collector K on a straight pipeline. Where should K be so the two pipes are as short as possible?",
        "Use Symmetry", "Mirror well A across the pipeline. The straight line to Y shows where K belongs.",
        status = if (solved) "K at 5: total ${"%.2f".format(total)}. It lies on the straight line from the mirror of A to Y." else "Tap the pipeline to move K. Watch the total pipe length.",
        solved = solved, tries = moves, hint = if (moves >= 6 && !solved) "A' is A mirrored below the pipe. Where does the blue line A'Y cross it?" else null,
        onReset = { reset() }, onMenu = onMenu,
        scene = listOf(ground, pipe) + ticks + tickNums + listOf(wellA, wellY, ghost, ghostLine, ghostAK, pipeAK, pipeKY, kBall, nameA, nameY, nameG, nameK, totalTag, bestTag, tapper),
        benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("-0.5") { moveTo(k - 0.5f) }
            T("K at ${"%.1f".format(k)}", 30, KINK, true)
            Btn("+0.5") { moveTo(k + 0.5f) }
        }
    }
}
