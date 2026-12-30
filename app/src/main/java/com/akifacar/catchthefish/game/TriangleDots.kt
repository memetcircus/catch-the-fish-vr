package com.akifacar.catchthefish.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

private const val G = 0.052f
private const val X0 = -0.40f
private const val YT = 1.86f
private const val ROWS = 8

private fun dot(r: Int, c: Int) = bv(X0 + c * G, YT - r * G, 0.02f)

/** Chapter 8, problem 8.4: stack rows of balls into triangles, then double one into a rectangle to find T(30). */
@Composable
fun TriangularStage(onMenu: (() -> Unit)? = null) {
    val scope = rememberCoroutineScope()
    var n by remember { mutableStateOf(0) }
    var doubled by remember { mutableStateOf(false) }
    var solved by remember { mutableStateOf(false) }
    var moves by remember { mutableStateOf(0) }
    var wrong by remember { mutableStateOf(0) }

    val blueM = remember { pbr(0.22f, 0.52f, 0.92f, 0.4f) }
    val newM = remember { pbr(0.90f, 0.25f, 0.22f, 0.4f) }
    val orangeM = remember { pbr(0.97f, 0.62f, 0.22f, 0.4f) }
    val blue = remember { List(ROWS) { r -> List(r + 1) { bBall(0.019f, blueM) } } }
    val fresh = remember { List(ROWS) { r -> List(r + 1) { bBall(0.0195f, newM) } } }   // the newest row is shown in red
    val copy = remember { List(ROWS) { List(ROWS + 1) { bBall(0.019f, orangeM) } } }
    val tagT = remember { bLabel(0.27f, 1.84f) }
    val tagRect = remember { bLabel(0.27f, 1.70f) }

    fun showRow(r: Int, on: Boolean, newest: Boolean) = (0..r).forEach { c ->
        blue[r][c].bPut(if (on && !newest) dot(r, c) else HIDE)
        fresh[r][c].bPut(if (on && newest) dot(r, c) else HIDE)
    }
    fun hideCopy() = copy.flatten().forEach { it.bPut(HIDE) }
    fun setN(x: Int) {
        val k = x.coerceIn(0, ROWS); if (k == n) return
        moves++; doubled = false; hideCopy()
        if (k > n) {
            if (n > 0) showRow(n - 1, true, false)
            val r = k - 1
            (0..r).forEach { c -> val e = fresh[r][c]; val to = dot(r, c); e.bPut(Vector3(to.x, to.y + 0.25f, to.z)); scope.launch { delay(c * 50L); tweenTo(e, to, 380) } }
            blue[r].forEach { it.bPut(HIDE) }
            Sfx.snap()
        } else {
            for (r in k until n) showRow(r, false, false)
            if (k > 0) showRow(k - 1, true, true)
        }
        n = k
    }
    fun double() {
        if (n < 3 || doubled) return
        doubled = true; moves++
        // Row r of the copy has n - r balls in columns r + 1 .. n, so every row becomes n + 1 long.
        for (r in 0 until n) for (c in r + 1..n) {
            val e = copy[r][c]; val to = dot(r, c)
            e.bPut(Vector3(to.x + 0.25f, to.y - 0.12f, to.z + 0.08f))
            scope.launch { delay((r * 60).toLong()); tweenTo(e, to, 600) }
        }
        Sfx.sideOk()
    }
    fun answer(v: Int) { if (v == 465) { solved = true } else { wrong++; Sfx.wrong() } }
    fun reset() { for (r in 0 until ROWS) showRow(r, false, false); hideCopy(); n = 0; doubled = false; solved = false; moves = 0; wrong = 0 }

    Autoplay { mode -> if (mode == "solve") { for (k in 1..6) { setN(k); delay(900) }; double(); delay(2500); answer(930); delay(1200); answer(465) } }

    val tn = n * (n + 1) / 2
    tagT.Pill(if (n == 0) "" else "T($n) = ${if (n > 1) "T(${n - 1}) + $n = " else ""}$tn", 320, 60, 26)
    tagRect.Pill(if (doubled) "$n x ${n + 1} = ${n * (n + 1)}, half is $tn" else "", 320, 60, 24, Color(0xE0A0601A))

    Puzzle(
        "8.4", "Triangular numbers", "The 1st triangular number has 1 dot, the 2nd 3, the 3rd 6. How many dots are in the 30th?",
        "Look for a Pattern", "Each new row has one more ball. Then put a copy of the triangle next to it, upside down.",
        status = when {
            solved -> "T(30) = 30 x 31 / 2 = 465 balls."
            doubled -> "Two triangles make a $n by ${n + 1} rectangle. So how many balls are in T(30)?"
            n == 0 -> "Add the first row of balls."
            else -> "Triangle $n has $tn balls. Add rows, or double the triangle."
        },
        solved = solved, tries = moves + wrong, hint = if (wrong >= 1 && !solved) "T(30) is half of 30 x 31." else if (n >= 5 && !doubled) "Try Double it." else null,
        onReset = { reset() }, onMenu = onMenu,
        scene = blue.flatten() + fresh.flatten() + copy.flatten() + listOf(tagT, tagRect), benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (doubled && !solved) {
                T("T(30) = ?", 32, KINK, true)
                Btn("450") { answer(450) }; Btn("465", KBROWN) { answer(465) }; Btn("930") { answer(930) }
                Btn("Back to rows", KBLUE) { doubled = false; hideCopy() }
            } else {
                Btn("- row", enabled = n > 0) { setN(n - 1) }
                T("Rows: $n", 34, KINK, true)
                Btn("+ row", enabled = n < ROWS) { setN(n + 1) }
                Btn("Double it", KGREEN, enabled = n >= 3 && !solved) { double() }
            }
        }
    }
}
