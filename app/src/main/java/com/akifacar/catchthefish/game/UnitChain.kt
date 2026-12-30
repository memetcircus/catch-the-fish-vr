package com.akifacar.catchthefish.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A fraction card: [top] over [bottom]; [value] is what multiplying by it does. */
private data class UnitCard(val top: String, val topUnit: String, val bottom: String, val bottomUnit: String, val value: Double)

private val START = UnitCard("16", "mi", "1", "gal", 16.0)
private val FACTORS = listOf(
    UnitCard("1.6", "km", "1", "mi", 1.6), UnitCard("1", "mi", "1.6", "km", 1 / 1.6),
    UnitCard("0.22", "gal", "1", "L", 0.22), UnitCard("1", "L", "0.22", "gal", 1 / 0.22),
)
private const val CHAIN_Y = 1.50f
private fun trayPos(i: Int) = bv(-0.33f + i * 0.22f, 1.80f, 0.02f)
private fun chainPos(k: Int) = bv(-0.38f + k * 0.17f, CHAIN_Y, 0.02f)   // k = 0 is the start card

/** Which unit labels cancel: for each card in [cards], (top cancelled, bottom cancelled). */
private fun cancelled(cards: List<UnitCard>): List<Pair<Boolean, Boolean>> {
    val top = BooleanArray(cards.size); val bot = BooleanArray(cards.size)
    cards.flatMap { listOf(it.topUnit, it.bottomUnit) }.distinct().forEach { u ->
        val ups = cards.indices.filter { cards[it].topUnit == u }
        val downs = cards.indices.filter { cards[it].bottomUnit == u }
        repeat(minOf(ups.size, downs.size)) { top[ups[it]] = true; bot[downs[it]] = true }
    }
    return cards.indices.map { top[it] to bot[it] }
}

/** Chapter 19, problem 19.1: line up conversion cards until miles per gallon turn into kilometers per liter. */
@Composable
fun UnitChainStage(onMenu: (() -> Unit)? = null) {
    val used = remember { mutableStateListOf<Int>() }   // factor indices, in chain order
    val tries = remember { mutableStateListOf(0) }
    val scope = rememberCoroutineScope()

    val cardM = remember { pbr(0.96f, 0.93f, 0.86f, 0.8f) }
    val startM = remember { pbr(0.55f, 0.40f, 0.24f, 0.7f) }
    val railM = remember { pbr(0.35f, 0.25f, 0.16f, 0.6f) }
    val rail = remember { bBox(0.86f, 0.012f, 0.012f, railM, 0.004f).apply { bPut(bv(0f, CHAIN_Y - 0.115f, 0.01f)) } }
    fun card(m: com.pico.spatial.core.ecs.resource.Material) =
        Entity().apply { addChild(bBox(0.15f, 0.20f, 0.02f, m, 0.01f).apply { bPut(Vector3(0f, 0f, -0.012f)) }) }
    val start = remember { card(startM).apply { bPut(chainPos(0)) } }
    val tiles = remember { FACTORS.indices.map { i -> card(cardM).apply { bPut(trayPos(i)) } } }
    val trayTag = remember { bLabel(0f, 1.955f) }
    val result = remember { bLabel(0f, 1.29f) }

    val chain = listOf(START) + used.map { FACTORS[it] }
    val marks = cancelled(chain)
    var value = 1.0; chain.forEach { value *= it.value }
    val tops = chain.indices.filter { !marks[it].first }.map { chain[it].topUnit }
    val bottoms = chain.indices.filter { !marks[it].second }.map { chain[it].bottomUnit }
    val solved = tops == listOf("km") && bottoms == listOf("L")

    fun sync() {
        tiles.forEachIndexed { i, e ->
            val k = used.indexOf(i)
            scope.launch { tweenTo(e, if (k >= 0) chainPos(k + 1) else trayPos(i), 420) }
        }
    }
    fun tap(i: Int) {
        if (solved) return
        if (i in used) used.remove(i) else if (used.size < 4) used.add(i) else return
        tries[0]++; Sfx.snap(); sync()
    }
    LaunchedEffect(Unit) { tiles.forEachIndexed { i, e -> e.bPut(trayPos(i)) } }
    Autoplay { mode ->
        when (mode) {
            "solve" -> { tap(1); delay(1200); tap(1); delay(900); tap(0); delay(1200); tap(2) }
            "wrong" -> { tap(1); delay(900); tap(3) }
        }
    }

    @Composable
    fun Face(c: UnitCard, mark: Pair<Boolean, Boolean>, dark: Boolean, onTap: (() -> Unit)?) {
        val ink = if (dark) Color.White else KINK
        @Composable
        fun Part(num: String, unit: String, cut: Boolean) = Box(contentAlignment = Alignment.Center) {
            T("$num $unit", 26, if (cut) Color(0xFF9A9384) else ink, true)
            if (cut) Box(Modifier.width(96.dp).height(4.dp).background(Color(0xFFD03B30)))
        }
        val base = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
        Column(
            (if (onTap != null) base.clickable { onTap() } else base),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Part(c.top, c.topUnit, mark.first)
            Box(Modifier.width(110.dp).height(3.dp).background(ink))
            Part(c.bottom, c.bottomUnit, mark.second)
        }
    }

    start.Panel(150, 200) { Face(START, marks[0], true, null) }
    tiles.forEachIndexed { i, e ->
        val k = used.indexOf(i)
        e.Panel(150, 200) { Face(FACTORS[i], if (k >= 0) marks[k + 1] else (false to false), false) { tap(i) } }
    }
    trayTag.Pill("Conversion cards (tap to use)", 380, 46, 22)
    val unitsNow = "${tops.ifEmpty { listOf("1") }.joinToString(" x ")} / ${bottoms.ifEmpty { listOf("1") }.joinToString(" x ")}"
    result.Pill("= ${"%.3f".format(value)} $unitsNow", 460, 64, 28, if (solved) Color(0xE02F7A3E) else Color(0xE01B2A44))

    Puzzle(
        "19.1", "Gallons and miles", "A car does 16 miles per gallon. How many kilometers per liter is that? (1 mile = 1.6 km, 1 liter = 0.22 gallon)",
        "Dimensional Analysis", "Multiply by cards so the unwanted units cancel top against bottom.",
        status = if (solved) "16 x 1.6 x 0.22 = ${"%.3f".format(value)} km per liter." else "Put cards in the train until only km over L is left.",
        solved = solved, tries = tries[0], hint = if (tries[0] >= 4 && !solved) "Cancel mi first (mi on the bottom), then gal (gal on top)." else null,
        onReset = { used.clear(); tries[0] = 0; sync() }, onMenu = onMenu,
        scene = listOf(rail, start) + tiles + listOf(trayTag, result), benchHeight = 150,
    ) {
        T("Tap a card in the train to take it back.", 26, KINK, true)
    }
}
