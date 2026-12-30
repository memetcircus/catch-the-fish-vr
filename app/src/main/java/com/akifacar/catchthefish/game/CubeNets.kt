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
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val NETS = listOf(
    listOf(1 to 0, 0 to 1, 1 to 1, 2 to 1, 3 to 1, 1 to 2),
    listOf(0 to 0, 0 to 1, 1 to 1, 2 to 1, 3 to 1, 3 to 0),
    listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1, 2 to 2, 3 to 2),
    listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1, 2 to 1, 3 to 1),
    listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1, 3 to 1, 4 to 1),
    listOf(0 to 1, 1 to 1, 2 to 1, 3 to 1, 4 to 1, 2 to 0),
)

/** Rolls a die over the net cell by cell. The net folds into a cube when every cell gets a different bottom face. */
internal fun foldsToCube(cells: List<Pair<Int, Int>>): Boolean {
    if (cells.size != 6) return false
    val seen = mutableMapOf<Pair<Int, Int>, Int>()
    // orientation: top, bottom, north, south, east, west
    fun go(c: Pair<Int, Int>, o: IntArray) {
        if (c in seen) return
        seen[c] = o[1]
        val t = o[0]; val b = o[1]; val n = o[2]; val s = o[3]; val e = o[4]; val w = o[5]
        val rolls = listOf(
            (1 to 0) to intArrayOf(w, e, n, s, t, b), (-1 to 0) to intArrayOf(e, w, n, s, b, t),
            (0 to -1) to intArrayOf(s, n, t, b, e, w), (0 to 1) to intArrayOf(n, s, b, t, e, w),
        )
        for ((d, no) in rolls) { val nc = (c.first + d.first) to (c.second + d.second); if (nc in cells) go(nc, no) }
    }
    go(cells[0], intArrayOf(0, 1, 2, 3, 4, 5))
    return seen.size == 6 && seen.values.toSet().size == 6
}

private const val CELL = 0.045f
private fun netCenter(i: Int) = bv(-0.31f + (i % 3) * 0.31f, if (i < 3) 1.80f else 1.45f, 0.0f)

/** A hinge: rotating it by 90 degrees folds its face (and everything hanging off it) behind the parent face. */
private class Hinge(val e: Entity, val dx: Int, val dy: Int) {
    fun fold(deg: Float) = when {
        dx == 1 -> e.bRot(0f, deg, 0f)
        dx == -1 -> e.bRot(0f, -deg, 0f)
        dy == 1 -> e.bRot(-deg, 0f, 0f)
        else -> e.bRot(deg, 0f, 0f)
    }
}

/** Chapter 18, problem 18.1: pick the nets you think fold into a cube, then fold them all and see. */
@Composable
fun CubeNetsStage(onMenu: (() -> Unit)? = null) {
    val picked = remember { mutableStateListOf<Int>() }
    var checks by remember { mutableStateOf(0) }
    var folded by remember { mutableStateOf(false) }
    var solved by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("Tap every shape you think folds into a cube, then press Fold.") }
    val truth = remember { NETS.map { foldsToCube(it) } }
    val scope = rememberCoroutineScope()

    val faceM = remember { pbr(0.20f, 0.52f, 0.90f, 0.45f) }
    val plainM = remember { pbr(0.93f, 0.91f, 0.86f, 0.9f) }
    val pickM = remember { pbr(0.62f, 0.83f, 0.62f, 0.9f) }
    fun face() = Entity().apply { addChild(bBox(CELL * 0.96f, CELL * 0.96f, 0.004f, faceM, 0.002f).apply { bPut(Vector3.ZERO) }) }

    val hinges = remember { List(NETS.size) { mutableListOf<Hinge>() } }
    val roots = remember {
        NETS.mapIndexed { i, cells ->
            val mx = (cells.minOf { it.first } + cells.maxOf { it.first }) / 2f
            val my = (cells.minOf { it.second } + cells.maxOf { it.second }) / 2f
            val base = cells[0]
            val c = netCenter(i)
            val root = face().apply { bPut(Vector3(c.x + (base.first - mx) * CELL, c.y - (base.second - my) * CELL, c.z + 0.06f)) }
            val seen = mutableSetOf(base); val queue = ArrayDeque(listOf(base to root))
            while (queue.isNotEmpty()) {
                val (cell, parent) = queue.removeFirst()
                for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                    val nb = (cell.first + dx) to (cell.second + dy)
                    if (nb !in cells || nb in seen) continue
                    seen.add(nb)
                    val ux = dx * CELL / 2; val uy = -dy * CELL / 2
                    val hinge = Entity().apply { bPut(Vector3(ux, uy, 0f)) }
                    val child = face().apply { bPut(Vector3(ux, uy, 0f)) }
                    hinge.addChild(child); parent.addChild(hinge)
                    hinges[i].add(Hinge(hinge, dx, dy))
                    queue.addLast(nb to child)
                }
            }
            root
        }
    }
    val plates = remember { NETS.indices.map { i -> bBox(0.28f, 0.17f, 0.006f, plainM, 0.01f).apply { bPut(netCenter(i).let { bv(it.x, it.y, 0.005f) }) } } }
    val pickPlates = remember { NETS.indices.map { bBox(0.28f, 0.17f, 0.008f, pickM, 0.01f) } }
    val taps = remember { NETS.indices.map { i -> netCenter(i).let { bLabel(it.x, it.y, 0.12f) } } }
    val tags = remember { NETS.indices.map { i -> netCenter(i).let { bLabel(it.x, it.y - 0.115f) } } }

    fun foldAll(to: Float) = scope.launch {
        val from = if (to > 0f) 0f else 90f
        for (f in 1..40) { val a = from + (to - from) * f / 40f; hinges.forEach { hs -> hs.forEach { it.fold(a) } }; delay(20) }
    }
    fun toggle(i: Int) {
        if (folded || solved) return
        if (i in picked) picked.remove(i) else picked.add(i)
        pickPlates[i].bPut(if (i in picked) netCenter(i).let { bv(it.x, it.y, 0.007f) } else HIDE)
        Sfx.snap()
    }
    fun check() {
        if (folded) { folded = false; foldAll(0f); msg = "Change your picks, then fold again."; return }
        checks++; folded = true; foldAll(90f)
        val ok = NETS.indices.all { (it in picked) == truth[it] }
        if (ok) { solved = true } else {
            Sfx.wrong()
            msg = if (picked.any { !truth[it] }) "One of your shapes does not close. Unfold and try again." else "You missed a shape that folds. Unfold and try again."
        }
    }
    fun reset() {
        picked.clear(); checks = 0; solved = false; msg = "Tap every shape you think folds into a cube, then press Fold."
        pickPlates.forEach { it.bPut(HIDE) }
        if (folded) { folded = false; foldAll(0f) }
    }
    LaunchedEffect(Unit) { hinges.forEach { hs -> hs.forEach { it.fold(0f) } } }
    Autoplay { mode ->
        if (mode == "solve") { truth.forEachIndexed { i, t -> if (t) { toggle(i); delay(500) } }; delay(500); check() }
        if (mode == "wrong") { toggle(0); toggle(4); delay(500); check() }
    }

    taps.forEachIndexed { i, e -> e.TapArea(280, 170) { toggle(i) } }
    tags.forEachIndexed { i, e ->
        val text = when { folded && truth[i] -> "Cube"; folded -> "Does not close"; i in picked -> "Picked"; else -> "" }
        val bg = when { folded && truth[i] -> Color(0xE02F7A3E); folded -> Color(0xE0A8452A); else -> Color(0xE01B2A44) }
        e.Pill(text, 200, 40, 20, bg)
    }

    Puzzle(
        "18.1", "Folding nets", "Some flat shapes made of six squares can be folded into a cube. Which ones?",
        "Use a Model", "Imagine rolling a cube over the squares. Two squares must never land on the same face.",
        status = if (solved) "Correct! ${truth.count { it }} of the shapes fold into a cube." else msg,
        solved = solved, tries = checks, hint = if (checks >= 2 && !solved) "Four squares in a row plus one on each side (not the same side) always works." else null,
        onReset = { reset() }, onMenu = onMenu,
        scene = plates + pickPlates + roots + taps + tags, benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            T("Picked: ${picked.size}", 28, KINK, true)
            Btn(if (folded) "Unfold" else "Fold", KGREEN, enabled = !solved && (folded || picked.isNotEmpty())) { check() }
        }
    }
}
