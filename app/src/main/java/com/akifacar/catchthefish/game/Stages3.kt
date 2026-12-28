package com.akifacar.catchthefish.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// ---- Chapter 17: Look for a Formula, problem 17.2 -------------------------------------------

/** Chapter 17, problem 17.2: regions made by n lines. Draw, count, then predict n = 15. */
@Composable
fun LinesRegionsStage(onMenu: (() -> Unit)? = null) {
    var n by remember { mutableStateOf(0) }
    var maxSeen by remember { mutableStateOf(0) }
    var solved by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(0) }
    fun set(x: Int) { n = x.coerceIn(0, 7); maxSeen = maxOf(maxSeen, n) }
    fun regions(k: Int) = 1 + k * (k + 1) / 2
    Puzzle(
        "17.2", "Lines and regions", "At most how many regions do n lines split a plane into? Find the formula, then use it for n = 15.",
        "Look for a Formula", "Add one line at a time. How many new regions does each new line make?",
        status = if (solved) "R(n) = 1 + n(n+1)/2, so R(15) = 1 + 120 = 121." else if (maxSeen < 5) "Add lines and record the regions (try up to 5)." else "Now predict: how many regions do 15 lines make?",
        solved = solved, tries = maxSeen + wrong, hint = if (wrong >= 1) "Line k adds k new regions. Add 1 + 1 + 2 + 3 + ... + 15." else null,
        onReset = { n = 0; maxSeen = 0; solved = false; wrong = 0 }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("-1") { set(n - 1) }; T("$n lines", 40, KINK, true); Btn("+1") { set(n + 1) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(30.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(330.dp)) {
                drawRect(Color(0xFFFFFFFF), Offset.Zero, size)
                for (i in 0 until n) {
                    val a = (15 + i * 150.0 / maxOf(n, 1)) * PI / 180
                    val off = ((i * 37) % 11 - 5) * 0.045f * size.width
                    val c = Offset(size.width / 2 + off, size.height / 2 - off * 0.7f)
                    val d = Offset(cos(a).toFloat(), -sin(a).toFloat()) * size.width
                    drawLine(Color(0xFFE53935), c - d, c + d, 5f)
                }
                drawRect(Color(0xFF1B2A44), Offset.Zero, size, style = Stroke(4f))
            }
            Column {
                T("Regions: ${regions(n)}", 40, KGREEN, true)
                Gap(6)
                (0..n).forEach { k -> T("$k lines: ${regions(k)}${if (k > 0) "  (+$k)" else ""}", 26) }
            }
        }
        if (maxSeen >= 5 && !solved) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                T("15 lines:", 30, KINK, true)
                listOf(120, 121, 136).forEach { v -> Btn("$v") { if (v == 121) solved = true else wrong++ } }
            }
        }
    }
}

// ---- Chapter 18: Use a Model, problem 18.1 --------------------------------------------------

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

/** Chapter 18, problem 18.1: which flat shapes fold into a cube? */
@Composable
fun CubeNetsStage(onMenu: (() -> Unit)? = null) {
    val picked = remember { mutableStateListOf<Int>() }
    var checks by remember { mutableStateOf(0) }
    var solved by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("Tap every shape that folds into a cube, then press Check.") }
    val truth = remember { NETS.map { foldsToCube(it) } }
    Puzzle(
        "18.1", "Folding nets", "Some flat shapes made of six squares can be folded into a cube. Which ones?",
        "Use a Model", "Imagine rolling a cube over the squares. Two squares must never land on the same face.",
        status = if (solved) "Correct! ${truth.count { it }} of the shapes fold into a cube." else msg,
        solved = solved, tries = checks, hint = if (checks >= 2) "Four squares in a row plus one on each side (not the same side) always works." else null,
        onReset = { picked.clear(); checks = 0; solved = false; msg = "Tap every shape that folds into a cube, then press Check." }, onMenu = onMenu,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            (0..1).forEach { r ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    (0..2).forEach { c ->
                        val i = r * 3 + c
                        Box(
                            Modifier.size(280.dp, 190.dp).clip(RoundedCornerShape(18.dp))
                                .background(if (i in picked) Color(0xFFBFE3C0) else Color(0xFFFFFFFF))
                                .clickable { if (!solved) { if (i in picked) picked.remove(i) else picked.add(i) } },
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(Modifier.size(260.dp, 170.dp)) {
                                val cell = 44f
                                val minX = NETS[i].minOf { it.first }; val minY = NETS[i].minOf { it.second }
                                val maxX = NETS[i].maxOf { it.first }; val maxY = NETS[i].maxOf { it.second }
                                val ox = (size.width - (maxX - minX + 1) * cell) / 2; val oy = (size.height - (maxY - minY + 1) * cell) / 2
                                NETS[i].forEach { (x, y) ->
                                    val p = Offset(ox + (x - minX) * cell, oy + (y - minY) * cell)
                                    drawRect(Color(0xFF2E8BF0), p, Size(cell - 2, cell - 2))
                                }
                            }
                        }
                    }
                }
            }
        }
        Gap(12)
        Btn("Check", KGREEN) {
            checks++
            val ok = NETS.indices.all { (it in picked) == truth[it] }
            if (ok) solved = true else msg = "Not quite. ${if (picked.any { !truth[it] }) "One of your shapes does not fold." else "You missed a shape that folds."}"
        }
    }
}

// ---- Chapter 19: Dimensional Analysis, problem 19.1 -----------------------------------------

private data class UnitTile(val label: String, val value: Double, val num: String, val den: String)
private val UNIT_TILES = listOf(
    UnitTile("x 1.6 km/mi", 1.6, "km", "mi"), UnitTile("x 0.625 mi/km", 1 / 1.6, "mi", "km"),
    UnitTile("x 0.22 gal/L", 0.22, "gal", "L"), UnitTile("x 4.545 L/gal", 1 / 0.22, "L", "gal"),
)

/** Chapter 19, problem 19.1: chain conversion factors until miles per gallon become km per liter. */
@Composable
fun UnitChainStage(onMenu: (() -> Unit)? = null) {
    val used = remember { mutableStateListOf<Int>() }
    var value = 16.0; val num = mutableListOf("mi"); val den = mutableListOf("gal")
    used.forEach { i ->
        val t = UNIT_TILES[i]; value *= t.value; num.add(t.num); den.add(t.den)
        val common = num.filter { it in den }.distinct()
        common.forEach { u -> num.remove(u); den.remove(u) }
    }
    val solved = num == listOf("km") && den == listOf("L")
    Puzzle(
        "19.1", "Gallons and miles", "A car does 16 miles per gallon. How many kilometers per liter is that? (1 mile = 1.6 km, 1 liter = 0.22 gallon)",
        "Dimensional Analysis", "Multiply by factors so the unwanted units cancel top against bottom.",
        status = if (solved) "km/L: 16 x 1.6 x 0.22 = ${"%.3f".format(value)}" else "Pick factors so the units become km / L.",
        solved = solved, tries = used.size, hint = if (used.size >= 3 && !solved) "Cancel mi first, then gal." else null,
        onReset = { used.clear() }, onMenu = onMenu,
    ) {
        T("16 mi/gal", 36, KBROWN, true)
        Gap(6)
        T("Now: ${"%.3f".format(value)}  ${num.ifEmpty { listOf("1") }.joinToString("*")} / ${den.ifEmpty { listOf("1") }.joinToString("*")}", 40, if (solved) KGREEN else KINK, true)
        Gap(14)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UNIT_TILES.forEachIndexed { i, t -> Btn(t.label, enabled = !solved && used.size < 4) { used.add(i) } }
        }
        Gap(10)
        Btn("Undo", Color(0xFF3F6E9C), enabled = used.isNotEmpty() && !solved) { used.removeAt(used.size - 1) }
    }
}

// ---- Chapter 20: Use Coordinates, problem 20.2 ----------------------------------------------

private val QUAD = listOf(2 to 0, 5 to 2, 3 to 5, 0 to 3)
private val QNAMES = listOf("A", "B", "C", "D")

/** Chapter 20, problem 20.2: plot four points on a grid, then find the area of the quadrilateral. */
@Composable
fun CoordinatesStage(onMenu: (() -> Unit)? = null) {
    var placed by remember { mutableStateOf(0) }
    var wrong by remember { mutableStateOf(0) }
    var solved by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("Plot A(2,0). Tap the grid.") }
    val cell = 66
    Puzzle(
        "20.2", "Quadrilateral ABCD", "Find the area of ABCD with A(2,0), B(5,2), C(3,5), D(0,3).",
        "Use Coordinates", "Put the points on a grid. Then count: a square around it, minus the corner triangles.",
        status = if (solved) "Area = 5 x 5 box (25) minus four corner triangles (3 each) = 13." else msg,
        solved = solved, tries = placed + wrong, hint = if (placed == 4 && wrong >= 1) "Bounding box is 5 x 5 = 25. Subtract the four corner triangles." else null,
        onReset = { placed = 0; wrong = 0; solved = false; msg = "Plot A(2,0). Tap the grid." }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(30.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size((cell * 7).dp)) {
                Canvas(Modifier.size((cell * 7).dp)) {
                    drawRect(Color.White, Offset.Zero, size)
                    val s = size.width / 7
                    for (i in 0..6) { drawLine(Color(0xFFD9D2C2), Offset(s * (i + 0.5f), 0f), Offset(s * (i + 0.5f), size.height), 2f); drawLine(Color(0xFFD9D2C2), Offset(0f, s * (i + 0.5f)), Offset(size.width, s * (i + 0.5f)), 2f) }
                    val pts = (0 until placed).map { Offset(s * (QUAD[it].first + 0.5f), s * (6 - QUAD[it].second + 0.5f)) }
                    if (pts.size >= 2) {
                        val p = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) }; if (pts.size == 4) close() }
                        drawPath(p, Color(0xFFE53935), style = Stroke(6f))
                    }
                    pts.forEach { drawCircle(Color(0xFF1B2A44), 12f, it) }
                }
                Column {
                    (6 downTo 0).forEach { y ->
                        Row {
                            (0..6).forEach { x ->
                                Box(Modifier.size(cell.dp).clickable {
                                    if (placed < 4 && !solved) {
                                        if (QUAD[placed] == x to y) { placed++; msg = if (placed < 4) "Good. Now plot ${QNAMES[placed]}(${QUAD[placed].first},${QUAD[placed].second})." else "Quadrilateral drawn. What is its area?" }
                                        else { wrong++; msg = "Not there. ${QNAMES[placed]} is at (${QUAD[placed].first}, ${QUAD[placed].second})." }
                                    }
                                })
                            }
                        }
                    }
                }
            }
            if (placed == 4 && !solved) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    T("Area?", 36, KINK, true)
                    listOf(12, 13, 14).forEach { a -> Btn("$a") { if (a == 13) solved = true else wrong++ } }
                }
            }
        }
    }
}

// ---- Chapter 21: Use Symmetry, problem 21.1 -------------------------------------------------

/** Chapter 21, problem 21.1: slide the collector along the pipeline. The shortest pipe length shows up with a mirror image. */
@Composable
fun CollectorStage(onMenu: (() -> Unit)? = null) {
    var k by remember { mutableStateOf(0f) }
    var moves by remember { mutableStateOf(0) }
    fun set(v: Float) { k = v.coerceIn(0f, 8f); moves++ }
    val ax = 1f; val ay = 2f; val yx = 7f; val yy = 1f
    val total = sqrt((k - ax) * (k - ax) + ay * ay) + sqrt((yx - k) * (yx - k) + yy * yy)
    val solved = kotlin.math.abs(k - 5f) < 0.01f
    Puzzle(
        "21.1", "Oil wells", "Wells A and Y connect to a collector K on a straight pipeline. Where should K be so the two pipes are as short as possible?",
        "Use Symmetry", "Mirror well A across the pipeline. The straight line to Y shows where K belongs.",
        status = if (solved) "K at 5: total ${"%.2f".format(total)}. It lies on the straight line from the mirror of A to Y." else "Slide K along the pipeline. Watch the total pipe length.",
        solved = solved, tries = moves, hint = if (moves >= 6 && !solved) "Reflect A below the pipeline and draw a straight line to Y." else null,
        onReset = { k = 0f; moves = 0 }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("-1") { set(k - 1f) }; Btn("-0.5") { set(k - 0.5f) }
            T("K at ${"%.1f".format(k)}", 38, KINK, true)
            Btn("+0.5") { set(k + 0.5f) }; Btn("+1") { set(k + 1f) }
        }
        Canvas(Modifier.size(width = 760.dp, height = 380.dp)) {
            val s = 90f; val ox = 40f; val oy = size.height - 100f
            fun p(x: Float, y: Float) = Offset(ox + x * s, oy - y * s)
            drawLine(Color(0xFF7A5A2E), p(0f, 0f), p(8f, 0f), 10f)
            drawLine(Color(0xFFE53935), p(ax, ay), p(k, 0f), 6f)
            drawLine(Color(0xFFE53935), p(k, 0f), p(yx, yy), 6f)
            if (moves >= 6 || solved) drawLine(Color(0x882E8BF0), p(ax, -ay), p(yx, yy), 4f)
            drawCircle(Color(0xFF1B2A44), 16f, p(ax, ay)); drawCircle(Color(0xFF1B2A44), 16f, p(yx, yy))
            drawCircle(Color(0xFFF2A93B), 14f, p(k, 0f))
            if (moves >= 6 || solved) drawCircle(Color(0x881B2A44), 12f, p(ax, -ay))
        }
        T("Pipe A-K-Y = ${"%.2f".format(total)}", 38, if (solved) KGREEN else KINK, true)
    }
}

// ---- Chapter 22: Extreme Cases, problem 22.4 ------------------------------------------------

/** Chapter 22, problem 22.4: a rectangle inscribed in a circle of radius 3. Push to the extremes to find the largest area. */
@Composable
fun SprinklerStage(onMenu: (() -> Unit)? = null) {
    var deg by remember { mutableStateOf(15) }
    var moves by remember { mutableStateOf(0) }
    fun set(v: Int) { deg = v.coerceIn(5, 85); moves++ }
    val rad = deg * PI / 180
    val w = 6 * cos(rad); val h = 6 * sin(rad)
    val area = w * h
    val solved = deg == 45
    Puzzle(
        "22.4", "Sprinkler", "A sprinkler waters a circle of radius 3 m. A rectangle with its corners on the circle is watered. What is the largest possible area?",
        "Extreme Cases", "Squash the rectangle very flat or very tall: the area almost vanishes. The best shape is in between.",
        status = if (solved) "The square wins: 18 m2 (diagonal 6, sides 6/sqrt 2)." else "Tilt the corners around the circle and watch the area.",
        solved = solved, tries = moves, hint = if (moves >= 6 && !solved) "Area = 18 x sin(2 x angle). When is sin biggest?" else null,
        onReset = { deg = 15; moves = 0 }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Btn("-10") { set(deg - 10) }; Btn("-5") { set(deg - 5) }
            T("Angle $deg", 38, KINK, true)
            Btn("+5") { set(deg + 5) }; Btn("+10") { set(deg + 10) }
        }
        Canvas(Modifier.size(width = 520.dp, height = 380.dp)) {
            val c = Offset(size.width / 2, size.height / 2); val r = 160f
            drawCircle(Color(0x552E8BF0), r, c)
            drawCircle(Color(0xFF2E8BF0), r, c, style = Stroke(5f))
            val dx = (r * cos(rad)).toFloat(); val dy = (r * sin(rad)).toFloat()
            drawRect(Color(0xCC9CCC65), Offset(c.x - dx, c.y - dy), Size(2 * dx, 2 * dy))
            drawRect(Color(0xFF1B2A44), Offset(c.x - dx, c.y - dy), Size(2 * dx, 2 * dy), style = Stroke(4f))
            drawCircle(Color(0xFFE53935), 10f, c)
        }
        T("${"%.1f".format(w)} x ${"%.1f".format(h)}  =  ${"%.2f".format(area)} m2", 40, if (solved) KGREEN else KINK, true)
    }
}

// ---- Chapter 23: Do a Simulation, problem 23.1 ----------------------------------------------

/** Chapter 23, problem 23.1: simulate many four-child families and watch the share of "more boys than girls". */
@Composable
fun FamilySimStage(onMenu: (() -> Unit)? = null) {
    var families by remember { mutableStateOf(0) }
    var hits by remember { mutableStateOf(0) }
    var last by remember { mutableStateOf("") }
    val rnd = remember { kotlin.random.Random(7) }
    fun run(n: Int) {
        repeat(n) {
            val kids = List(4) { rnd.nextBoolean() }
            families++
            if (kids.count { it } > 2) hits++
            last = kids.joinToString(" ") { if (it) "B" else "G" }
        }
    }
    val share = if (families == 0) 0.0 else hits.toDouble() / families
    val solved = families >= 500
    Puzzle(
        "23.1", "Four children", "A family has four children. What is the probability of more boys than girls?",
        "Do a Simulation", "Let the computer have thousands of families. The more you run, the steadier the share gets.",
        status = if (solved) "About ${"%.0f".format(share * 100)}% (exact: 5/16 = 31%). The book rounds to roughly 1/3." else "Run families. Need 500 for a steady answer ($families so far).",
        solved = solved, tries = families, hint = if (families in 1..99) "Press the x100 and x1000 buttons." else null,
        onReset = { families = 0; hits = 0; last = "" }, onMenu = onMenu,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Btn("Run 1") { run(1) }; Btn("Run 10") { run(10) }; Btn("Run 100") { run(100) }; Btn("Run 1000", KGREEN) { run(1000) }
        }
        Gap(18)
        T("Last family: ${last.ifEmpty { "-" }}", 36)
        Gap(8)
        T("Families: $families   More boys: $hits", 36, KINK, true)
        Gap(8)
        T("Share: ${"%.1f".format(share * 100)} %", 48, if (solved) KGREEN else KINK, true)
        Gap(10)
        Canvas(Modifier.size(width = 760.dp, height = 50.dp)) {
            drawRect(Color(0xFFD9D2C2), Offset.Zero, size)
            drawRect(Color(0xFF2E8BF0), Offset.Zero, Size(size.width * share.toFloat(), size.height))
            drawLine(Color(0xFFE53935), Offset(size.width * 5f / 16f, 0f), Offset(size.width * 5f / 16f, size.height), 4f)
        }
    }
}
