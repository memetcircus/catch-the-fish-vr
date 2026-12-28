package com.akifacar.catchthefish.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// ---- Chapter 11: Indirect Reasoning, problem 11.4 -------------------------------------------

private val SQ_SIDES = listOf(listOf(0, 4, 1), listOf(1, 5, 2), listOf(2, 6, 3), listOf(3, 7, 0))
private val SQ_CELL = listOf(0 to 0, 0 to 2, 2 to 2, 2 to 0, 0 to 1, 1 to 2, 2 to 1, 1 to 0) // row, col of each slot
private val SQ_CORNERS = listOf(0, 1, 2, 3)

/** Chapter 11, problem 11.4: chips 1..8 on a square, every side sums to 13. Chip 7 cannot sit in a corner. */
@Composable
fun SquareChipsStage(onMenu: (() -> Unit)? = null) {
    val slot = remember { mutableStateListOf(0, 0, 0, 0, 0, 0, 0, 0) }  // chip number or 0
    var held by remember { mutableStateOf(0) }
    var tries by remember { mutableStateOf(0) }
    val sums = SQ_SIDES.map { s -> if (s.all { slot[it] > 0 }) s.sumOf { slot[it] } else null }
    val full = slot.all { it > 0 }
    val solved = full && sums.all { it == 13 }
    val sevenInCorner = SQ_CORNERS.any { slot[it] == 7 }
    fun place(i: Int) {
        if (solved) return
        if (slot[i] > 0) { held = slot[i]; slot[i] = 0; return }
        if (held > 0) { slot[i] = held; held = 0; tries++ }
    }
    Puzzle(
        "11.4", "Chip seven", "Place chips 1 to 8 on the square so every side adds up to 13. Explain why 7 can never be in a corner.",
        "Indirect Reasoning", "Assume the opposite: put 7 in a corner and see what the sides force.",
        status = when {
            solved -> "Solved! Chip 7 sits in the middle of a side. In a corner it never works."
            sevenInCorner -> "7 in a corner: both its sides need two chips adding to 6: 1+5 or 2+4. Can that work?"
            held > 0 -> "Holding chip $held. Tap a slot."
            else -> "Pick a chip, tap a slot. Every side must be 13."
        },
        solved = solved, tries = tries, hint = if (tries >= 14 && !solved) "The corners must add up to 16." else null,
        onReset = { for (i in 0..7) slot[i] = 0; held = 0; tries = 0 }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..8).forEach { c -> Btn("$c", if (held == c) KBLUE else if (c in slot) Color(0xFFB8B2A5) else KBROWN, enabled = c !in slot) { held = c } }
        }
        Gap(10)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (0..2).forEach { r ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (0..2).forEach { c ->
                        val idx = SQ_CELL.indexOf(r to c)
                        if (idx < 0) Btn("", Color(0x00000000), enabled = false) {}
                        else {
                            val corner = idx < 4
                            Btn(if (slot[idx] > 0) "${slot[idx]}" else if (corner) "o" else "-", if (slot[idx] > 0) KGREEN else if (corner) Color(0xFF3F6E9C) else KBROWN) { place(idx) }
                        }
                    }
                }
            }
        }
        Gap(6)
        T("Sides: " + sums.joinToString("   ") { it?.toString() ?: "?" } + "   (need 13)", 30, KINK, true)
    }
}

// ---- Chapter 12: Number Properties, problem 12.4 --------------------------------------------

/** Chapter 12, problem 12.4: smallest number above 1 leaving remainder 1 for every divisor 2..10. */
@Composable
fun RemainderStage(onMenu: (() -> Unit)? = null) {
    var n by remember { mutableStateOf(2) }
    var moves by remember { mutableStateOf(0) }
    fun set(x: Int) { n = x.coerceIn(2, 6000); moves++ }
    val ok = (2..10).all { n % it == 1 }
    val solved = ok && n == 2521
    Puzzle(
        "12.4", "Remainder one", "Find the smallest number above 1 that leaves remainder 1 when divided by each of 2, 3, ..., 10.",
        "Number Properties", "n - 1 must be divisible by every divisor. Watch the remainders light up.",
        status = when {
            solved -> "2521 = 2520 + 1. 2520 is the smallest number all of 2 to 10 divide."
            ok -> "$n works, but is it the smallest? Try lower."
            else -> "Move the number until every remainder shows 1."
        },
        solved = solved, tries = moves, hint = if (moves >= 8 && !solved) "n - 1 must be a multiple of the least common multiple of 2..10." else null,
        onReset = { n = 2; moves = 0 }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("-100") { set(n - 100) }; Btn("-10") { set(n - 10) }; Btn("-1") { set(n - 1) }
            T("$n", 44, KINK, true)
            Btn("+1") { set(n + 1) }; Btn("+10") { set(n + 10) }; Btn("+100") { set(n + 100) }; Btn("+500") { set(n + 500) }
        }
        Gap(20)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            (2..10).forEach { d ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    T("/$d", 28, KBROWN, true)
                    Btn("${n % d}", if (n % d == 1) KGREEN else KRED) {}
                }
            }
        }
    }
}

// ---- Chapter 13: Equivalent Problem, problem 13.1 -------------------------------------------

/** Chapter 13, problem 13.1: three carpets, layers of cover. Find the area covered three times. */
@Composable
fun CarpetStage(onMenu: (() -> Unit)? = null) {
    var x3 by remember { mutableStateOf(0) }
    var moves by remember { mutableStateOf(0) }
    fun set(v: Int) { x3 = v.coerceIn(0, 27); moves++ }
    val x2 = 16
    val x1 = 70 - x2 - x3
    val total = x1 + 2 * x2 + 3 * x3
    val solved = total == 100
    Puzzle(
        "13.1", "Carpets", "Three carpets total 100 m2 cover a 70 m2 room. 16 m2 is covered twice. How much is covered three times?",
        "Equivalent Problem", "Count the same carpet two ways: by layers, and by total area.",
        status = if (solved) "Yes! $x1 + 2 x 16 + 3 x $x3 = 100. Three layers cover $x3 m2." else "Choose the 3-layer area until the carpet total reaches 100 m2.",
        solved = solved, tries = moves, hint = if (moves >= 6 && !solved) "x1 + x2 + x3 = 70 and x1 + 2 x2 + 3 x3 = 100." else null,
        onReset = { x3 = 0; moves = 0 }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("-1") { set(x3 - 1) }; T("3 layers: $x3 m2", 40, KINK, true); Btn("+1") { set(x3 + 1) }
        }
        Gap(18)
        Canvas(Modifier.size(width = 800.dp, height = 90.dp)) {
            val unit = size.width / 70f
            var x = 0f
            listOf(x1 to Color(0xFF9CCC65), x2 to Color(0xFF2E8BF0), x3 to Color(0xFFE53935)).forEach { (a, c) ->
                if (a > 0) { drawRect(c, Offset(x, 0f), Size(a * unit - 3f, size.height)); x += a * unit }
            }
        }
        T("1 layer: $x1   2 layers: $x2   3 layers: $x3   (room 70 m2)", 28)
        Gap(14)
        T("Carpet total: $x1 + 2 x $x2 + 3 x $x3 = $total m2", 38, if (solved) KGREEN else KRED, true)
        T("It must be 100 m2.", 28)
    }
}

// ---- Chapter 14: Work Backwards, problem 14.5 ----------------------------------------------

/** Chapter 14, problem 14.5: undo three machines starting from the 8 dollars Cem has left. */
@Composable
fun BackwardsStage(onMenu: (() -> Unit)? = null) {
    var step by remember { mutableStateOf(0) }
    var wrong by remember { mutableStateOf(0) }
    val values = listOf(8, 12, 20, 36)   // money after machine 3, 2, 1, before machine 1
    val solved = step == 3
    val cur = values[step]
    val correct = 2 * (cur - 2)
    val options = listOf(correct + 4, correct, cur * 2, cur + 2).distinct().sorted()
    Puzzle(
        "14.5", "Pocket money", "Cem plays three machines. On each he spends half his cash minus 2 dollars. He ends with 8. How much did he start with?",
        "Work Backwards", "Start from the end. Undo each machine: he had x, spent x/2 - 2, now has x/2 + 2.",
        status = if (solved) "Cem started with 36 dollars." else "Before machine ${3 - step}, how much did Cem have, if he ended with $cur?",
        solved = solved, tries = step + wrong, hint = if (wrong >= 2) "After a machine he has x/2 + 2. So x = 2 x (money - 2)." else null,
        onReset = { step = 0; wrong = 0 }, onMenu = onMenu,
    ) {
        T("Money after machine ${3 - step}: $cur dollars", 38, KINK, true)
        Gap(10)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            values.forEachIndexed { i, v -> Btn(if (i <= step) "$v" else "?", if (i <= step) KGREEN else Color(0xFFB8B2A5)) {} }
        }
        Gap(20)
        if (!solved) {
            T("Undo the machine. Before it, he had:", 32)
            Gap(10)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                options.forEach { o -> Btn("$o") { if (o == correct) step++ else wrong++ } }
            }
        }
    }
}

// ---- Chapter 15: Use Cases, problem 15.2 -----------------------------------------------------

private val TEAMS = listOf("Detroit", "Charlotte", "Atlanta", "San Antonio", "El Paso", "Minnesota", "Houston", "Falcon")
private val WRITERS = listOf(
    "Lisa" to setOf("Detroit", "Charlotte", "Atlanta", "San Antonio"),
    "Chris" to setOf("El Paso", "Atlanta", "Minnesota", "Charlotte"),
    "Mike" to setOf("San Antonio", "Minnesota", "Atlanta", "Houston"),
)

/** True when every pairing has exactly one team picked by the writer. */
internal fun writerOk(picks: Set<String>, pairs: List<Pair<String, String>>) = pairs.all { (a, b) -> (a in picks) != (b in picks) }

/** Chapter 15, problem 15.2: pair eight teams so each writer picked exactly one team per game. */
@Composable
fun PairingStage(onMenu: (() -> Unit)? = null) {
    val pairs = remember { mutableStateListOf<Pair<String, String>>() }
    var held by remember { mutableStateOf<String?>(null) }
    var tries by remember { mutableStateOf(0) }
    val solved = pairs.size == 4 && WRITERS.all { writerOk(it.second, pairs.toList()) }
    fun tap(t: String) {
        if (solved) return
        val existing = pairs.firstOrNull { it.first == t || it.second == t }
        if (existing != null) { pairs.remove(existing); return }
        val h = held
        if (h == null) held = t
        else if (h != t) { pairs.add(h to t); held = null; tries++ } else held = null
    }
    Puzzle(
        "15.2", "Basketball pairings", "Each writer picked one winner per game. Falcon Warriors was picked by nobody. Find who plays whom.",
        "Use Cases", "Falcon is picked by nobody. Which team must be its opponent?",
        status = if (solved) "Solved! Atlanta was picked by all three writers, so it plays Falcon." else "Tap two teams to make a game. Tap a paired team to undo.",
        solved = solved, tries = tries, hint = if (tries >= 4 && !solved) "Each writer lists exactly 4 teams: one from every game." else null,
        onReset = { pairs.clear(); held = null; tries = 0 }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TEAMS.take(4).forEach { t -> Btn(t, if (t == held) KBLUE else if (pairs.any { it.first == t || it.second == t }) KGREEN else KBROWN) { tap(t) } }
        }
        Gap(8)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TEAMS.drop(4).forEach { t -> Btn(t, if (t == held) KBLUE else if (pairs.any { it.first == t || it.second == t }) KGREEN else KBROWN) { tap(t) } }
        }
        Gap(12)
        T(if (pairs.isEmpty()) "Games: none yet" else "Games: " + pairs.joinToString("   ") { "${it.first} vs ${it.second}" }, 26, KINK, true)
        Gap(6)
        WRITERS.forEach { (name, picks) ->
            val ok = pairs.isNotEmpty() && writerOk(picks, pairs.toList())
            T("$name: ${picks.joinToString(", ")}  ${if (pairs.size == 4) (if (ok) "OK" else "X") else ""}", 24, if (pairs.size == 4 && !ok) KRED else KINK)
        }
    }
}

// ---- Chapter 16: Identify Subgoals, problem 16.4 --------------------------------------------

private val PEOPLE = listOf("H1", "H2", "H3", "W1", "W2", "W3")  // wife i+3 belongs to husband i
internal fun couplesSafe(group: List<Int>): Boolean = group.filter { it >= 3 }.all { w ->
    val husbandHere = (w - 3) in group
    husbandHere || group.none { it < 3 }
}

/** Chapter 16, problem 16.4: three couples cross a lake, boat holds two, no wife left with another man. */
@Composable
fun CouplesStage(onMenu: (() -> Unit)? = null) {
    val loc = remember { mutableStateListOf(0, 0, 0, 0, 0, 0) }   // 0 left, 1 right, 2 in boat
    var boat by remember { mutableStateOf(0) }
    var trips by remember { mutableStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("Board two people, then row. Never leave a wife with another man.") }
    var resets by remember { mutableStateOf(0) }
    val solved = loc.all { it == 1 }
    fun check(): Boolean {
        val groups = listOf(loc.indices.filter { loc[it] == 2 }, loc.indices.filter { loc[it] == 0 }, loc.indices.filter { loc[it] == 1 })
        return groups.all { couplesSafe(it) }
    }
    fun tap(i: Int) {
        if (failed || solved) return
        when {
            loc[i] == 2 -> { loc[i] = boat; if (!check()) { failed = true; resets++; msg = "A husband got jealous!" } }
            loc[i] == boat -> if (loc.count { it == 2 } < 2) loc[i] = 2 else msg = "The boat holds only two."
            else -> msg = "The boat is on the other side."
        }
    }
    fun row() {
        if (failed || solved) return
        if (loc.none { it == 2 }) { msg = "Someone has to row."; return }
        boat = 1 - boat; trips++
        if (!check()) { failed = true; resets++; msg = "A husband got jealous!" } else msg = "Crossed. Trips: $trips."
    }
    Puzzle(
        "16.4", "Loch Ness", "Three couples cross a lake in a boat for two. No wife may be with another man unless her husband is there too.",
        "Identify Subgoals", "Break the trip into small goals: get one couple safe, then bring someone back.",
        status = if (solved) "All across in $trips trips${if (trips == 11) ". That is the minimum!" else ". Can you do it in 11?"}" else msg,
        solved = solved, failed = failed, tries = trips, hint = if (resets >= 2) "Send two wives first, then bring one back." else null,
        onReset = { for (i in 0..5) loc[i] = 0; boat = 0; trips = 0; failed = false; msg = "Board two people, then row. Never leave a wife with another man." }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
            listOf(0, 2, 1).forEach { place ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    T(if (place == 0) "Left bank" else if (place == 1) "Right bank" else "Boat (${if (boat == 0) "left" else "right"})", 28, KBROWN, true)
                    (0..5).filter { loc[it] == place }.forEach { i -> Btn(PEOPLE[i], if (i < 3) Color(0xFF3F6E9C) else Color(0xFFC2557A)) { tap(i) } }
                }
            }
        }
        Gap(14)
        Btn(if (boat == 0) "Row >>" else "<< Row", KGREEN) { row() }
    }
}
