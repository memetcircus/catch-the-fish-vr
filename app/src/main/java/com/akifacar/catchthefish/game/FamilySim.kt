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

private const val ROWS = 6
private const val FX = -0.40f          // first child column
private const val FY = 1.86f           // newest family row
private const val HX = 0.03f           // histogram column 0
private const val HBASE = 1.38f
private const val HMAX = 0.40f
private const val MX0 = -0.42f; private const val MX1 = -0.10f; private const val MY = 1.36f
private fun kid(row: Int, c: Int, dz: Float = 0.02f) = bv(FX + c * 0.05f, FY - row * 0.065f, dz)

/** Chapter 23, problem 23.1: simulate many four-child families and watch the share of "more boys than girls" settle. */
@Composable
fun FamilySimStage(onMenu: (() -> Unit)? = null) {
    var families by remember { mutableStateOf(0) }
    var hits by remember { mutableStateOf(0) }
    val byBoys = remember { mutableStateListOf(0, 0, 0, 0, 0) }
    val recent = remember { mutableStateListOf<List<Boolean>>() }
    var rnd by remember { mutableStateOf(kotlin.random.Random(7)) }
    val scope = rememberCoroutineScope()
    val share = if (families == 0) 0.0 else hits.toDouble() / families
    val solved = families >= 500

    val boyM = remember { pbr(0.18f, 0.42f, 0.80f, 0.4f) }
    val girlM = remember { pbr(0.85f, 0.38f, 0.55f, 0.4f) }
    val trayM = remember { pbr(0.95f, 0.94f, 0.90f, 0.9f) }
    val hitM = remember { pbr(0.95f, 0.60f, 0.15f, 0.4f) }
    val colM = remember { pbr(0.45f, 0.52f, 0.62f, 0.5f) }
    val greyM = remember { pbr(0.78f, 0.75f, 0.70f, 0.7f) }
    val redM = remember { pbr(0.85f, 0.22f, 0.20f, 0.4f) }

    val tray = remember { bBox(0.26f, ROWS * 0.065f + 0.02f, 0.008f, trayM, 0.006f).apply { bPut(bv(FX + 0.105f, FY - (ROWS - 1) * 0.0325f, 0.004f)) } }
    val boys = remember { List(ROWS * 4) { bBall(0.016f, boyM) } }
    val girls = remember { List(ROWS * 4) { bBall(0.016f, girlM) } }
    val marks = remember { List(ROWS) { bDisc(0.009f, 0.004f, hitM) } }
    val cols = remember { List(5) { b -> bBox(0.06f, 1f, 0.03f, if (b >= 3) hitM else colM, 0f) } }
    val colBase = remember { bBox(0.46f, 0.008f, 0.03f, greyM, 0.002f).apply { bPut(bv(HX + 0.18f, HBASE - 0.004f, 0.016f)) } }
    val colNames = remember { (0..4).map { b -> bLabel(HX + b * 0.09f, HBASE - 0.03f, 0.03f) } }
    val colCounts = remember { List(5) { bLabel(0f, 0f, 0.04f).apply { bPut(HIDE) } } }
    val meter = remember { bRod(greyM, 0.008f).apply { span(bv(MX0, MY, 0.012f), bv(MX1, MY, 0.012f)) } }
    val fill = remember { bRod(boyM, 0.010f) }
    val tick = remember { bBox(0.004f, 0.04f, 0.01f, redM, 0.001f).apply { bPut(bv(MX0 + (MX1 - MX0) * 5f / 16f, MY, 0.022f)) } }
    val shareTag = remember { bLabel((MX0 + MX1) / 2, MY - 0.05f, 0.03f) }
    val tickTag = remember { bLabel(MX0 + (MX1 - MX0) * 5f / 16f, MY + 0.04f, 0.03f) }
    val countTag = remember { bLabel(HX + 0.18f, 1.91f, 0.03f) }

    fun draw(dropNewest: Boolean) {
        for (row in 0 until ROWS) {
            val fam = recent.getOrNull(row)
            for (c in 0..3) {
                val k = row * 4 + c
                val isBoy = fam?.get(c)
                val b = boys[k]; val g = girls[k]
                val target = kid(row, c)
                val show = if (isBoy == true) b else if (isBoy == false) g else null
                // every move goes through tweenTo so its per-entity ticket stops any older drop still running
                listOf(b, g).filter { it !== show }.forEach { e -> scope.launch { tweenTo(e, HIDE, 16) } }
                if (show != null) {
                    if (dropNewest && row == 0) scope.launch {
                        tweenTo(show, Vector3(target.x, target.y + 0.12f, target.z), 16); delay(c * 70L); tweenTo(show, target, 320)
                    } else scope.launch { tweenTo(show, target, 16) }
                }
            }
            marks[row].bPut(if (fam != null && fam.count { it } > 2) kid(row, 4, 0.02f) else HIDE)
        }
        val top = maxOf(1, byBoys.max())
        cols.forEachIndexed { b, e ->
            val h = (byBoys[b].toFloat() / top * HMAX).coerceAtLeast(0.002f)
            e.bPut(bv(HX + b * 0.09f, HBASE + h / 2, 0.02f)); e.bScale(1f, h, 1f)
            colCounts[b].bPut(if (byBoys[b] > 0) bv(HX + b * 0.09f, HBASE + h + 0.025f, 0.04f) else HIDE)
        }
        val s = if (families == 0) 0f else hits.toFloat() / families
        if (s > 0f) fill.span(bv(MX0, MY, 0.016f), bv(MX0 + (MX1 - MX0) * s, MY, 0.016f)) else fill.bPut(HIDE)
    }
    fun run(n: Int) {
        repeat(n) {
            val kids = List(4) { rnd.nextBoolean() }
            families++
            val nb = kids.count { it }
            byBoys[nb] = byBoys[nb] + 1
            if (nb > 2) hits++
            recent.add(0, kids); if (recent.size > ROWS) recent.removeAt(recent.size - 1)
        }
        if (families >= 500 && families - n < 500) Sfx.sideOk() else Sfx.snap()
        draw(true)
    }
    fun reset() {
        families = 0; hits = 0; for (b in 0..4) byBoys[b] = 0; recent.clear(); rnd = kotlin.random.Random(7); draw(false)
    }
    LaunchedEffect(Unit) { draw(false) }
    Autoplay { mode ->
        if (mode == "solve") { repeat(4) { run(1); delay(900) }; run(10); delay(1200); run(100); delay(1200); run(1000) }
    }

    colNames.forEachIndexed { b, e -> e.Pill("$b boys", 84, 34, 18, Color(0xE0F4EFE3), KINK) }
    colCounts.forEachIndexed { b, e -> e.Pill("${byBoys[b]}", 90, 36, 18, Color(0xC01B2A44)) }
    shareTag.Pill("More boys: ${"%.1f".format(share * 100)} %", 280, 52, 24, if (solved) Color(0xE02F7A3E) else Color(0xE01B2A44))
    tickTag.Pill("5/16", 70, 32, 16, Color(0xC0A8452A))
    countTag.Pill("Families: $families   More boys: $hits", 380, 50, 22)

    Puzzle(
        "23.1", "Four children", "A family has four children. What is the probability of more boys than girls?",
        "Do a Simulation", "Let the computer have thousands of families. The more you run, the steadier the share gets.",
        status = if (solved) "About ${"%.0f".format(share * 100)}% (exact: 5/16 = 31%). The book rounds to roughly 1/3." else "Run families. Need 500 for a steady answer ($families so far).",
        solved = solved, tries = families, hint = if (families in 1..99) "Press Run 100 and Run 1000." else null,
        onReset = { reset() }, onMenu = onMenu,
        scene = listOf(tray) + boys + girls + marks + cols + listOf(colBase) + colNames + colCounts + listOf(meter, fill, tick, shareTag, tickTag, countTag),
        benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("Run 1") { run(1) }; Btn("Run 10") { run(10) }; Btn("Run 100") { run(100) }; Btn("Run 1000", KGREEN) { run(1000) }
        }
    }
}
