package com.akifacar.catchthefish.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SQ_SIDES = listOf(listOf(0, 4, 1), listOf(1, 5, 2), listOf(2, 6, 3), listOf(3, 7, 0))
private val SQ_CELL = listOf(0 to 0, 0 to 2, 2 to 2, 2 to 0, 0 to 1, 1 to 2, 2 to 1, 1 to 0) // row, col of each slot
private const val GX = -0.17f
private const val GY = 1.60f
private const val CELL = 0.17f

private fun slotAt(i: Int, dz: Float = 0.012f): Vector3 { val (r, c) = SQ_CELL[i]; return bv(GX + (c - 1) * CELL, GY - (r - 1) * CELL, dz) }
private fun trayAt(chip: Int, lift: Boolean = false) = bv(if (chip <= 4) 0.25f else 0.37f, 1.80f - ((chip - 1) % 4) * 0.135f, if (lift) 0.06f else 0.02f)

/** Chapter 11, problem 11.4: chips 1..8 on a square of slots, every side sums to 13. Chip 7 cannot sit in a corner. */
@Composable
fun SquareChipsStage(onMenu: (() -> Unit)? = null) {
    val scope = rememberCoroutineScope()
    val slot = remember { mutableStateListOf(0, 0, 0, 0, 0, 0, 0, 0) }  // chip number or 0
    var held by remember { mutableStateOf(0) }
    var tries by remember { mutableStateOf(0) }
    var proofSeen by remember { mutableStateOf(false) }

    val feltM = remember { pbr(0.10f, 0.14f, 0.20f, 0.95f) }
    val cornerM = remember { pbr(0.16f, 0.30f, 0.50f, 0.9f) }
    val frameM = remember { pbr(0.55f, 0.40f, 0.24f, 0.7f) }
    val chipM = remember { pbr(0.95f, 0.90f, 0.80f, 0.5f) }
    val slots = remember { (0..7).map { i -> bDisc(0.055f, 0.008f, if (i < 4) cornerM else feltM).apply { bPut(slotAt(i, 0.005f)) } } }
    val frame = remember {
        val a = GX - CELL; val b = GX + CELL; val t = GY + CELL; val d = GY - CELL
        listOf(bv(a, t) to bv(b, t), bv(b, t) to bv(b, d), bv(b, d) to bv(a, d), bv(a, d) to bv(a, t)).map { (p, q) -> bRod(frameM, 0.006f).apply { span(p, q) } }
    }
    val faces = remember { (1..8).map { Entity().apply { bPut(Vector3(0f, 0f, 0.012f)) } } }
    val chips = remember { (1..8).map { c -> bDisc(0.045f, 0.014f, chipM).apply { addChild(faces[c - 1]); bPut(trayAt(c)) } } }
    val sideTags = remember { listOf(bLabel(GX, GY + CELL + 0.075f), bLabel(GX + CELL + 0.085f, GY), bLabel(GX, GY - CELL - 0.075f), bLabel(GX - CELL - 0.085f, GY)) }

    fun where(c: Int) = slot.indexOf(c)
    fun home(c: Int) = scope.launch { tweenTo(chips[c - 1], trayAt(c), 300) }
    fun tapChip(c: Int) {
        if (solvedNow(slot)) return
        val at = where(c)
        if (at >= 0) { slot[at] = 0; home(c); held = 0; return }
        if (held == c) { held = 0; home(c); return }
        if (held > 0) home(held)
        held = c; scope.launch { tweenTo(chips[c - 1], trayAt(c, true), 200) }
    }
    fun tapSlot(i: Int) {
        if (held == 0 || solvedNow(slot)) return
        val c = held; held = 0
        if (slot[i] > 0) home(slot[i])
        slot[i] = c; tries++
        scope.launch { tweenTo(chips[c - 1], slotAt(i, 0.02f), 320); pop(chips[c - 1]); Sfx.snap() }
        if (c == 7 && i < 4) proofSeen = true
    }
    fun reset() { for (i in 0..7) slot[i] = 0; held = 0; tries = 0; (1..8).forEach { home(it) } }

    Autoplay { mode ->
        if (mode == "solve") {
            // First the wrong idea (7 in a corner), then a real solution.
            tapChip(7); delay(500); tapSlot(0); delay(2500); tapChip(7); delay(800)
            val sol = listOf(1, 4, 6, 5, 8, 3, 2, 7)
            sol.forEachIndexed { i, c -> tapChip(c); delay(400); tapSlot(i); delay(600) }
        }
    }

    val sums = SQ_SIDES.map { s -> if (s.all { slot[it] > 0 }) s.sumOf { slot[it] } else null }
    val solved = solvedNow(slot)
    val sevenInCorner = (0..3).any { slot[it] == 7 }
    sums.forEachIndexed { k, s -> sideTags[k].Pill(s?.toString() ?: "?", 90, 52, 26, if (s == null) Color(0xA01B2A44) else if (s == 13) Color(0xE02E7D46) else Color(0xE0A8452A)) }
    (1..8).forEach { c ->
        faces[c - 1].Panel(80, 80) {
            Box(Modifier.fillMaxSize().clip(CircleShape).background(if (held == c) Color(0xFFF2A93B) else Color(0x00000000)).clickable { tapChip(c) }, contentAlignment = Alignment.Center) {
                T("$c", 40, KINK, true)
            }
        }
    }
    slots.forEachIndexed { i, e -> e.TapArea(110, 110) { tapSlot(i) } }
    LaunchedEffect(Unit) { slots.forEachIndexed { i, e -> e.bPut(slotAt(i, 0.005f)) } }

    Puzzle(
        "11.4", "Chip seven", "Place chips 1 to 8 on the square so every side adds up to 13. Explain why 7 can never be in a corner.",
        "Indirect Reasoning", "Assume the opposite: put 7 in a corner (a blue slot) and see what its two sides force.",
        status = when {
            solved -> "Solved! Chip 7 sits in the middle of a side. In a corner it never works."
            sevenInCorner -> "7 in a corner: both its sides need two chips adding to 6: 1+5 or 2+4. Can that work?"
            held > 0 -> "Holding chip $held. Tap a slot."
            else -> "Tap a chip, then a slot. Every side must be 13."
        },
        solved = solved, tries = tries,
        hint = if (sevenInCorner) "The corners must add up to 16. Now try to fill the corner opposite 7." else if (tries >= 14 && !solved) "The four corners must add up to 16." else null,
        onReset = { reset() }, onMenu = onMenu,
        scene = frame + slots + chips + sideTags, benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            T("Chip:", 30, KINK, true)
            (1..8).forEach { c -> Btn("$c", if (held == c) KBLUE else if (c in slot) KGREEN else KBROWN, enabled = !solved) { tapChip(c) } }
        }
    }
}

private fun solvedNow(slot: List<Int>) = slot.all { it > 0 } && SQ_SIDES.all { s -> s.sumOf { slot[it] } == 13 }
