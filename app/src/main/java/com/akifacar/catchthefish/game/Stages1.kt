package com.akifacar.catchthefish.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Chapter 3, problem 3.4: the "think of a number" trick, explained with a variable. */
@Composable
fun VariableStage(onMenu: (() -> Unit)? = null) {
    var n by remember { mutableStateOf(5) }
    val seen = remember { mutableStateListOf(5) }
    var done by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(0) }
    fun set(v: Int) { n = v.coerceIn(1, 20); if (n !in seen) seen.add(n) }
    val step1 = n + 20; val step2 = step1 * 3; val step3 = step2 + 300; val step4 = step3 / 3
    Puzzle(
        "3.4", "Think of a number",
        "Pick a number. Add 20. Times 3. Add 300. Divide by 3. Compare with your number. Always 120. Why?",
        "Use a Variable", "Try a few numbers first. When the result never changes, let n stand for any number.",
        status = if (done) "Yes! n cancels: (3n + 360) / 3 = n + 120, so the gap is always 120." else if (seen.size < 3) "Try 3 different numbers (${seen.size}/3)" else "Why is it always 120?",
        solved = done, tries = seen.size + wrong, hint = if (wrong >= 1) "Write your number as n and follow the steps with n." else null,
        onReset = { n = 5; seen.clear(); seen.add(5); done = false; wrong = 0 }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("-") { set(n - 1) }; T("Your number: $n", 40, KINK, true); Btn("+") { set(n + 1) }
        }
        Gap(14)
        T("$n  +20  =  $step1", 34); T("$step1  x3  =  $step2", 34); T("$step2  +300  =  $step3", 34); T("$step3  /3  =  $step4", 34)
        T("$step4 - $n  =  ${step4 - n}", 40, KGREEN, true)
        Gap(16)
        if (seen.size >= 3 && !done) {
            T("Why does it never change?", 32, KINK, true)
            Gap(8)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Btn("Lucky coincidence") { wrong++ }
                Btn("n cancels out", KGREEN) { done = true }
                Btn("Only small numbers") { wrong++ }
            }
        }
    }
}

/** Chapter 4, problem 4.4: find the speed where both trips cover the same distance. */
@Composable
fun SpeedEquationStage(onMenu: (() -> Unit)? = null) {
    var v by remember { mutableStateOf(40) }
    var moves by remember { mutableStateOf(0) }
    fun set(x: Int) { v = x.coerceIn(30, 70); moves++ }
    val d1 = 5.0 * v
    val d2 = (v + 2) * 4.8
    val diff = d2 - d1
    val solved = kotlin.math.abs(diff) < 1e-6
    Puzzle(
        "4.4", "York to Starwood",
        "Ali drives for 5 hours at constant speed. At 2 km/h faster he arrives 12 minutes (0.2 h) earlier. How far is it?",
        "Solve an Equation", "Both trips are the same road. Slide the speed until the two distances match.",
        status = if (solved) "Match! 5 x $v = ${v + 2} x 4.8 = ${d1.toInt()} km." else if (diff > 0) "The faster trip would be longer. Try a higher speed." else "The faster trip would be shorter. Try a lower speed.",
        solved = solved, tries = moves, hint = if (moves >= 6 && !solved) "Write 5v = (v + 2) x 4.8 and solve for v." else null,
        onReset = { v = 40; moves = 0 }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("-5") { set(v - 5) }; Btn("-1") { set(v - 1) }
            T("Speed: $v km/h", 40, KINK, true)
            Btn("+1") { set(v + 1) }; Btn("+5") { set(v + 5) }
        }
        Gap(24)
        T("Trip 1:  5 h  x  $v  =  ${"%.1f".format(d1)} km", 36)
        T("Trip 2:  4.8 h  x  ${v + 2}  =  ${"%.1f".format(d2)} km", 36)
        Gap(12)
        T("Difference: ${"%.1f".format(diff)} km", 40, if (solved) KGREEN else KRED, true)
    }
}

/** Chapter 7, problem 7.3: squares on a chessboard, counted in a table. */
@Composable
fun SquaresListStage(onMenu: (() -> Unit)? = null) {
    val revealed = remember { mutableStateListOf<Int>() }
    var sel by remember { mutableStateOf(1) }
    fun count(k: Int) = (9 - k) * (9 - k)
    val total = revealed.sumOf { count(it) }
    val solved = revealed.size == 8
    Puzzle(
        "7.3", "Chessboard squares", "How many squares of any size are on an 8x8 chessboard?",
        "Make a List / Table", "Count one size at a time, then add the table up.",
        status = if (solved) "Total: ${revealed.sortedBy { it }.joinToString(" + ") { count(it).toString() }} = $total" else "Tap a size to count its squares (${revealed.size}/8)",
        solved = solved, tries = revealed.size, onReset = { revealed.clear(); sel = 1 }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..8).forEach { k -> Btn("${k}x$k", if (k in revealed) KGREEN else KBROWN) { sel = k; if (k !in revealed) revealed.add(k) } }
        }
        Gap(14)
        Row(horizontalArrangement = Arrangement.spacedBy(30.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(300.dp)) {
                val c = size.width / 8
                for (r in 0 until 8) for (q in 0 until 8) drawRect(if ((r + q) % 2 == 0) Color(0xFFEFE4CC) else Color(0xFF8A6B45), Offset(q * c, r * c), Size(c, c))
                drawRect(Color(0xFFE53935), Offset(0f, 0f), Size(c * sel, c * sel), style = Stroke(6f))
                if (sel < 8) drawRect(Color(0xFF2E8BF0), Offset(c, c), Size(c * sel, c * sel), style = Stroke(6f))
            }
            androidx.compose.foundation.layout.Column {
                T("Size   Places", 30, KBROWN, true)
                (1..8).forEach { k -> T(if (k in revealed) "${k}x$k     ${9 - k} x ${9 - k} = ${count(k)}" else "${k}x$k     ?", 30, if (k == sel) KINK else Color(0xFF555555), k == sel) }
                Gap(6)
                T("Total so far: $total", 34, KGREEN, true)
            }
        }
    }
}

/** Chapter 8, problem 8.4: triangular numbers, found by spotting the pattern. */
@Composable
fun TriangularStage(onMenu: (() -> Unit)? = null) {
    var n by remember { mutableStateOf(1) }
    var moves by remember { mutableStateOf(0) }
    fun set(x: Int) { n = x.coerceIn(1, 30); moves++ }
    val tn = n * (n + 1) / 2
    val solved = n == 30
    Puzzle(
        "8.4", "Triangular numbers", "The 1st triangular number has 1 dot, the 2nd 3, the 3rd 6. How many dots are in the 30th?",
        "Look for a Pattern", "Each new row adds one more dot than the row before. Watch the numbers grow.",
        status = if (solved) "T30 = 30 x 31 / 2 = $tn dots." else "Build triangles step by step. Each one adds n dots. Reach the 30th!",
        solved = solved, tries = moves, hint = if (moves >= 5 && !solved) "Use the +5 button, then check T(n) = n(n+1)/2." else null,
        onReset = { n = 1; moves = 0 }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("-1") { set(n - 1) }; T("n = $n", 40, KINK, true); Btn("+1") { set(n + 1) }; Btn("+5") { set(n + 5) }
        }
        Gap(8)
        Canvas(Modifier.size(width = 560.dp, height = 380.dp)) {
            val r = minOf(size.width / (n + 1), size.height / (n + 1)) / 2.3f
            val gap = r * 2.3f
            for (row in 1..n) for (i in 0 until row) {
                val x = size.width / 2 + (i - (row - 1) / 2f) * gap
                val y = gap / 2 + (row - 1) * gap
                drawCircle(if (row == n) Color(0xFFE53935) else Color(0xFF2E8BF0), r, Offset(x, y))
            }
        }
        T("T($n) = ${if (n > 1) "T(${n - 1}) + $n = " else ""}$tn", 38, KGREEN, true)
    }
}

/** Chapter 9, problem 9.3: handshakes, solved by starting with small groups. */
@Composable
fun HandshakeStage(onMenu: (() -> Unit)? = null) {
    var p by remember { mutableStateOf(2) }
    var moves by remember { mutableStateOf(0) }
    fun set(x: Int) { p = x.coerceIn(2, 21); moves++ }
    val h = p * (p - 1) / 2
    val solved = p == 21
    Puzzle(
        "9.3", "Handshakes", "21 people shake hands once with every other person. How many handshakes?",
        "Solve a Simpler Problem", "Start with 2, 3, 4 people. Count the lines. Spot the pattern, then go to 21.",
        status = if (solved) "21 people: 21 x 20 / 2 = $h handshakes." else "Add people one at a time and watch how the lines grow.",
        solved = solved, tries = moves, hint = if (moves >= 6 && !solved) "Each new person shakes hands with everyone already there." else null,
        onReset = { p = 2; moves = 0 }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("-1") { set(p - 1) }; T("$p people", 40, KINK, true); Btn("+1") { set(p + 1) }; Btn("+5") { set(p + 5) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(30.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(400.dp)) {
                val c = Offset(size.width / 2, size.height / 2); val rad = size.width / 2 - 20f
                val pts = (0 until p).map { Offset(c.x + rad * cos(2 * PI * it / p - PI / 2).toFloat(), c.y + rad * sin(2 * PI * it / p - PI / 2).toFloat()) }
                for (i in 0 until p) for (j in i + 1 until p) drawLine(Color(0x88E53935), pts[i], pts[j], 2f)
                pts.forEach { drawCircle(Color(0xFF1B2A44), if (p > 12) 6f else 12f, it) }
            }
            androidx.compose.foundation.layout.Column {
                T("Handshakes: $h", 40, KGREEN, true)
                Gap(8)
                (2..minOf(p, 7)).forEach { q -> T("$q people: ${q * (q - 1) / 2}", 30) }
            }
        }
    }
}

/** Chapter 10, problem 10.7: pour water between 8, 5 and 3 gallon jugs until two jugs hold 4. */
@Composable
fun JugsStage(onMenu: (() -> Unit)? = null) {
    val cap = listOf(8, 5, 3)
    val water = remember { mutableStateListOf(8, 0, 0) }
    var from by remember { mutableStateOf(-1) }
    var moves by remember { mutableStateOf(0) }
    val solved = water[0] == 4 && water[1] == 4
    fun tap(i: Int) {
        if (solved) return
        if (from < 0) { if (water[i] > 0) from = i; return }
        if (from != i) {
            val amt = minOf(water[from], cap[i] - water[i])
            if (amt > 0) { water[from] = water[from] - amt; water[i] = water[i] + amt; moves++ }
        }
        from = -1
    }
    Puzzle(
        "10.7", "Three jugs", "An 8-gallon jug is full. The 5 and 3 gallon jugs are empty. Pour, without spilling, until two jugs hold 4 gallons.",
        "Use Logic", "Each pour stops when the source is empty or the target is full. Plan the pours.",
        status = if (solved) "Done in $moves pours: 4 and 4!" else if (from >= 0) "Pour the ${cap[from]}-gallon jug into which jug?" else "Tap a jug to pour from, then tap the jug to pour into.",
        solved = solved, tries = moves, hint = if (moves >= 8 && !solved) "Fill the 5 from the 8, then fill the 3 from the 5." else null,
        onReset = { water[0] = 8; water[1] = 0; water[2] = 0; from = -1; moves = 0 }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(60.dp), verticalAlignment = Alignment.Bottom) {
            cap.indices.forEach { i ->
                androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(width = 180.dp, height = 380.dp)) {
                        val h = size.height * cap[i] / 8f
                        val top = size.height - h
                        drawRect(Color(0xFF2E8BF0), Offset(20f, size.height - size.height * water[i] / 8f), Size(size.width - 40f, size.height * water[i] / 8f))
                        drawRect(if (from == i) Color(0xFFF2A93B) else Color(0xFF1B2A44), Offset(20f, top), Size(size.width - 40f, h), style = Stroke(8f))
                    }
                    Btn("${water[i]} / ${cap[i]}", if (from == i) KBLUE else KBROWN) { tap(i) }
                }
            }
        }
    }
}
