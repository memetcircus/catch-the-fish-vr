package com.akifacar.catchthefish.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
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

private val PEOPLE = listOf("H1", "H2", "H3", "W1", "W2", "W3")  // wife i+3 belongs to husband i

/** True when no wife in [group] is with a man unless her own husband is there too. */
internal fun couplesSafe(group: List<Int>): Boolean = group.filter { it >= 3 }.all { w ->
    val husbandHere = (w - 3) in group
    husbandHere || group.none { it < 3 }
}

private const val BOAT_Y = 1.40f
private fun boatX(side: Int) = if (side == 0) -0.13f else 0.13f
private fun bankPos(i: Int, side: Int): Vector3 {
    val couple = i % 3; val wife = i >= 3
    val x = if (side == 0) (if (wife) -0.33f else -0.42f) else (if (wife) 0.33f else 0.42f)
    return bv(x, 1.84f - couple * 0.15f, 0.035f)
}

/** Chapter 16, problem 16.4: three couples cross a lake in a two-seat boat. A docked boat counts as part of its bank. */
@Composable
fun CouplesStage(onMenu: (() -> Unit)? = null) {
    val loc = remember { mutableStateListOf(0, 0, 0, 0, 0, 0) }   // 0 left, 1 right, 2 in boat
    val order = remember { mutableStateListOf<Int>() }            // boat seats, in boarding order
    var boat by remember { mutableStateOf(0) }
    var trips by remember { mutableStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var resets by remember { mutableStateOf(0) }
    val start = "Tap people to board, then row. Never leave a wife with another man."
    var msg by remember { mutableStateOf(start) }
    val scope = rememberCoroutineScope()

    val waterM = remember { pbr(0.22f, 0.45f, 0.70f, 0.25f) }
    val grassM = remember { pbr(0.42f, 0.58f, 0.32f, 0.9f) }
    val woodM = remember { pbr(0.45f, 0.30f, 0.18f, 0.7f) }
    val manM = remember { pbr(0.25f, 0.43f, 0.62f, 0.5f) }
    val womanM = remember { pbr(0.78f, 0.34f, 0.48f, 0.5f) }
    val water = remember { bBox(0.52f, 0.70f, 0.006f, waterM, 0f).apply { bPut(bv(0f, 1.60f, 0.003f)) } }
    val banks = remember { listOf(-1f, 1f).map { s -> bBox(0.20f, 0.70f, 0.02f, grassM, 0.004f).apply { bPut(bv(s * 0.365f, 1.60f, 0.01f)) } } }
    val hull = remember { bBox(0.22f, 0.05f, 0.03f, woodM, 0.01f).apply { bPut(bv(boatX(0), BOAT_Y - 0.05f, 0.02f)) } }
    val people = remember {
        PEOPLE.indices.map { i ->
            Entity().apply {
                addChild(bBall(0.022f, if (i < 3) manM else womanM).apply { bPut(Vector3(0f, 0.042f, 0.01f)) })
                bPut(bankPos(i, 0))
            }
        }
    }
    val tripTag = remember { bLabel(0f, 1.90f) }

    fun posOf(i: Int): Vector3 =
        if (loc[i] == 2) bv(boatX(boat) + (if (order.indexOf(i) == 0) -0.05f else 0.05f), BOAT_Y, 0.04f) else bankPos(i, loc[i])
    fun sync() {
        scope.launch { tweenTo(hull, bv(boatX(boat), BOAT_Y - 0.05f, 0.02f), 600) }
        people.forEachIndexed { i, e -> val p = posOf(i); scope.launch { tweenTo(e, p, if (loc[i] == 2) 600 else 300) } }
    }
    val solved = loc.all { it == 1 }
    fun tap(i: Int) {
        if (failed || solved) return
        when {
            loc[i] == 2 -> { loc[i] = boat; order.remove(i); Sfx.snap() }
            loc[i] == boat -> if (order.size < 2) { loc[i] = 2; order.add(i); Sfx.snap() } else msg = "The boat holds only two."
            else -> msg = "The boat is on the other side."
        }
        sync()
    }
    fun row() {
        if (failed || solved) return
        if (order.isEmpty()) { msg = "Someone has to row."; return }
        val crew = order.toList()
        val from = loc.indices.filter { loc[it] == boat }
        boat = 1 - boat; trips++
        val to = loc.indices.filter { loc[it] == boat } + crew
        sync()
        if (!couplesSafe(crew) || !couplesSafe(from) || !couplesSafe(to)) { failed = true; resets++; msg = "A husband got jealous!" }
        else { msg = "Crossed. Tap the riders to step out."; Sfx.sideOk() }
    }
    fun reset() {
        for (i in 0..5) loc[i] = 0
        order.clear(); boat = 0; trips = 0; failed = false; msg = start
        sync()
    }
    LaunchedEffect(Unit) { people.forEachIndexed { i, e -> e.bPut(bankPos(i, 0)) } }
    Autoplay { mode ->
        if (mode == "solve") {
            listOf(listOf(3, 4), listOf(3), listOf(3, 5), listOf(3), listOf(1, 2), listOf(1, 4), listOf(0, 1), listOf(5), listOf(3, 4), listOf(2), listOf(2, 5))
                .forEach { crew -> crew.forEach { tap(it); delay(250) }; row(); delay(900); crew.forEach { tap(it); delay(250) } }
        }
    }

    people.forEachIndexed { i, e ->
        e.Panel(70, 34) {
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(if (i < 3) Color(0xF03F6E9C) else Color(0xF0C2557A)).clickable { tap(i) },
                contentAlignment = Alignment.Center,
            ) { T(PEOPLE[i], 20, Color.White, true) }
        }
    }
    tripTag.Pill("Trips: $trips", 180, 50, 24)

    Puzzle(
        "16.4", "Loch Ness", "Three couples cross a lake in a boat for two. No wife may be with another man unless her husband is there too.",
        "Identify Subgoals", "Break the trip into small goals: get one couple safe, then bring someone back.",
        status = if (solved) "All across in $trips trips${if (trips == 11) ". That is the minimum!" else ". Can you do it in 11?"}" else msg,
        solved = solved, failed = failed, tries = trips, hint = if (resets >= 2) "Send two wives first, then bring one back." else null,
        onReset = { reset() }, onMenu = onMenu,
        scene = listOf(water) + banks + listOf(hull) + people + listOf(tripTag), benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            T("Boat: ${order.joinToString(" + ") { PEOPLE[it] }.ifEmpty { "empty" }}", 26, KINK, true)
            Btn(if (boat == 0) "Row >>" else "<< Row", KGREEN, enabled = !failed && !solved) { row() }
        }
    }
}
