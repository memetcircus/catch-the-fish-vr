package com.akifacar.catchthefish.content

import android.content.Context
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akifacar.catchthefish.game.Autoplay
import com.akifacar.catchthefish.game.Panel
import com.akifacar.catchthefish.game.Sfx
import com.akifacar.catchthefish.game.bBox
import com.akifacar.catchthefish.game.bPut
import com.akifacar.catchthefish.game.bRot
import com.akifacar.catchthefish.game.bScale
import com.akifacar.catchthefish.game.confetti
import com.akifacar.catchthefish.game.pbr
import com.akifacar.catchthefish.game.shake
import com.akifacar.catchthefish.game.tweenTo
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.resource.Material
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val TAG = "CTF_BOOK1"
private val HIDDEN = Vector3(0f, -10f, 0f)

/** Which chapter 1 sections the player finished (kept between runs). */
private object Ch1Progress {
    private const val PREFS = "ctf_ch1"
    fun load(ctx: Context): Set<Int> = ctx.getSharedPreferences(PREFS, 0).getStringSet("done", emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet()
    fun save(ctx: Context, done: Set<Int>) = ctx.getSharedPreferences(PREFS, 0).edit().putStringSet("done", done.map { "$it" }.toSet()).apply()
}

/**
 * Chapter 1 "How to Solve a Problem?" as a place: a koi pond (the book's own pond video on the water) with the six
 * sections floating on it as lily pads, and one station per section. [onPlay] opens a game such as "2.1".
 */
@Composable
fun HowToSolveStage(onBack: () -> Unit, onPlay: (String) -> Unit) {
    val ctx = LocalContext.current
    var station by remember { mutableStateOf(debugStation(ctx)) }
    val done = remember { mutableStateListOf<Int>().apply { addAll(Ch1Progress.load(ctx)) } }
    fun finish(n: Int) { if (n !in done) { done.add(n); Ch1Progress.save(ctx, done.toSet()); Log.i(TAG, "section $n done") } }
    DisposableEffect(Unit) {
        Ambient.stop()
        onDispose { BookMusic.stop(); Ambient.start() }
    }
    val toPond = { station = 0 }
    val next = { n: Int -> { station = if (n < 6) n + 1 else 0 } }
    when (station) {
        0 -> PondHub(done, onBack) { station = it }
        1 -> CycleStation(1 in done, { finish(1) }, toPond, next(1))
        2 -> {
            val s = CH1_SECTIONS[1]
            val v = videoScreen("watchmaker", 1.5f * BACK_K, 0.84f * BACK_K, Vector3(0f, BACK_Y, BACK_Z))
            UnderstandStation(2, s.title, s.banner, v, S2_PAGES, "music_jazz", UNDERSTAND, 2 in done, { finish(2) }, toPond, next(2), onPlay)
        }
        3 -> {
            val s = CH1_SECTIONS[2]
            val pic = remember { framedPicture("piano_underwater.jpg", 0.56f * BACK_K, 0.84f * BACK_K, Vector3(0f, BACK_Y, BACK_Z)) }
            UnderstandStation(3, s.title, s.banner, pic, S3_PAGES, "music_piano", EXERCISES, 3 in done, { finish(3) }, toPond, next(3), onPlay)
        }
        4 -> TechniqueStation(4 in done, { finish(4) }, toPond, next(4))
        5 -> TrainStation(5 in done, { finish(5) }, toPond, next(5))
        else -> LookBackStation(6 in done, { finish(6) }, toPond, next(6))
    }
}

/** Debug builds: `setprop debug.ctf.station <0-6>` opens a station directly. */
private fun debugStation(ctx: Context): Int {
    val debuggable = (ctx.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    if (!debuggable) return 0
    return try { Runtime.getRuntime().exec(arrayOf("getprop", "debug.ctf.station")).inputStream.bufferedReader().readText().trim().toIntOrNull()?.coerceIn(0, 6) ?: 0 } catch (_: Throwable) { 0 }
}

// ---- The pond hub ---------------------------------------------------------------------------------------------------

private const val POND_Y = 0.62f
private const val POND_Z = -1.15f
private const val COVER_Z = POND_Z - 0.50f
private const val COVER_Y = POND_Y + 0.66f

@Composable
private fun PondHub(done: List<Int>, onBack: () -> Unit, onOpen: (Int) -> Unit) {
    val ctx = LocalContext.current
    val root = remember { Entity() }
    val light = remember { stationLight() }
    val pond = videoScreen("koi_pond", 1.5f, 0.84f, Vector3(0f, POND_Y, POND_Z), pitch = -90f, framed = false)
    val stoneM = remember { pbr(0.42f, 0.40f, 0.37f, 0.9f) }
    val rim = remember {
        listOf(
            bBox(1.66f, 0.08f, 0.08f, stoneM, 0.02f).apply { bPut(Vector3(0f, POND_Y, POND_Z - 0.46f)) },
            bBox(1.66f, 0.08f, 0.08f, stoneM, 0.02f).apply { bPut(Vector3(0f, POND_Y, POND_Z + 0.46f)) },
            bBox(0.08f, 0.08f, 0.84f, stoneM, 0.02f).apply { bPut(Vector3(-0.79f, POND_Y, POND_Z)) },
            bBox(0.08f, 0.08f, 0.84f, stoneM, 0.02f).apply { bPut(Vector3(0.79f, POND_Y, POND_Z)) },
        )
    }
    val padM = remember { pbr(0.25f, 0.55f, 0.25f, 0.7f) }
    val padDoneM = remember { pbr(0.95f, 0.70f, 0.25f, 0.5f) }
    val padX = listOf(-0.58f, -0.35f, -0.12f, 0.12f, 0.35f, 0.58f)
    val padZ = listOf(-1.02f, -0.92f, -0.86f, -0.86f, -0.92f, -1.02f)
    val pads = remember { padX.indices.map { i -> ModelEntity(MeshResource.createCylinder(0.01f, 0.085f), padM).apply { bPut(Vector3(padX[i], POND_Y + 0.01f, padZ[i])) } } }
    val padDone = remember { padX.indices.map { i -> ModelEntity(MeshResource.createCylinder(0.012f, 0.03f), padDoneM).apply { bPut(HIDDEN) } } }
    val labels = remember { padX.indices.map { i -> at(padX[i], POND_Y + 0.24f, padZ[i], pitch = -35f).apply { bScale(1.1f) } } }
    // The picture stands right on the pond's far rim, so the water and the picture read as one piece.
    // Sized by the legibility rule in Book1Kit (text at least 1 degree tall): the picture is as wide as the pond.
    val titleE = remember { at(-0.42f, COVER_Y, COVER_Z + 0.015f).apply { bScale(1.5f) } }
    val cover = remember { framedPicture("curiosity.jpg", 1.65f, 1.2f, Vector3(0f, COVER_Y, COVER_Z)) }
    // Back and Music sit together on one bar at the pond's near rim, like the bar at the front of every station.
    val navE = remember { at(0f, POND_Y + 0.06f, POND_Z + 0.64f, pitch = -50f).apply { bScale(NAV_K) } }
    val school = remember { koiSchool(ctx) }
    KoiSwim(school)
    LaunchedEffect(Unit) { BookMusic.play(ctx, "music_curiosity") }
    LaunchedEffect(done.size) { padDone.forEachIndexed { i, e -> e.bPut(if ((i + 1) in done) Vector3(padX[i] + 0.04f, POND_Y + 0.03f, padZ[i] + 0.03f) else HIDDEN) } }
    // lily pads bob gently on the water
    LaunchedEffect(Unit) {
        var t = 0f
        while (true) { pads.forEachIndexed { i, e -> e.bPut(Vector3(padX[i], POND_Y + 0.01f + 0.006f * sin(t * 1.3f + i), padZ[i])) }; t += 0.05f; delay(50) }
    }

    // Like the book's chapter opener: the title and Polya's words sit on the empty dark left half of the picture.
    titleE.Panel(520, 700) {
        Column(Modifier.fillMaxSize().padding(start = 10.dp, end = 6.dp), verticalArrangement = Arrangement.Center) {
            Text("Chapter 1", fontSize = 30.sp, color = Color(0xFFF2D9A6), fontWeight = FontWeight.Bold)
            Text("How to Solve a Problem?", fontSize = 52.sp, color = Color.White, fontWeight = FontWeight.Bold, lineHeight = 58.sp)
            androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 18.dp))
            Text(CH1_QUOTE, fontSize = 27.sp, color = Color(0xFFE8E2D4), lineHeight = 35.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
            Text("[Pol04;p.5]", fontSize = 21.sp, color = Color(0xFFB9B2A0))
        }
    }
    labels.forEachIndexed { i, e ->
        val s = CH1_SECTIONS[i]
        val ok = s.number in done
        e.Panel(200, 150) {
            Column(
                Modifier.fillMaxSize().clip(RoundedCornerShape(30.dp)).background(if (ok) Color(0xE02F8F4E) else Color(0xE0234A2E))
                    .clickable { Sfx.snap(); onOpen(s.number) }.padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text("${s.number}", fontSize = 40.sp, color = Color.White, fontWeight = FontWeight.Bold)
                Text(s.title, fontSize = 21.sp, color = Color.White, textAlign = TextAlign.Center, lineHeight = 24.sp, maxLines = 3)
            }
        }
    }
    var musicOn by remember { mutableStateOf(Ambient.on) }
    navE.Panel(760, 96) {
        Row(Modifier.fillMaxSize().clip(RoundedCornerShape(48.dp)).background(Color(0xE01B2A44)).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            BBtn("Back", SKY) { onBack() }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center) { BT("Tap a lily pad", 24, Color.White, true) }
            BBtn(if (musicOn) "Music: On" else "Music: Off", BROWN) {
                Ambient.toggle(); Ambient.stop(); musicOn = Ambient.on
                if (Ambient.on) BookMusic.play(ctx, "music_curiosity") else BookMusic.stop()
            }
        }
    }

    SpatialView { content, _ ->
        listOf(light, pond, cover, titleE, navE).forEach { root.addChild(it) }
        (rim + pads + padDone + labels).forEach { root.addChild(it) }
        school.forEach { root.addChild(it.root) }
        content.addEntity(root)
        Log.i(TAG, "pond ready")
    }
}

// ---- Section 1: the problem-solving cycle (Interactive 1.1 and 1.2) -------------------------------------------------

private val STEPS = listOf("Understand the Problem", "Choose a technique", "Apply", "Look back")

/** What the notebook shows: [shown] steps, plus the extra arrows and notes of the two interactives. */
private data class Notebook(
    val shown: Int = 0, val back: Boolean = false, val correct: Boolean = false,
    val tech: String? = null, val techFailed: Boolean = false, val failNote: Boolean = false,
)

@Composable
private fun NotebookPage(nb: Notebook) {
    val hand = FontFamily.Cursive
    // node centres as fractions of the page (like the book's widget)
    val pos = listOf(0.17f to 0.50f, 0.50f to 0.22f, 0.83f to 0.50f, 0.50f to 0.78f)
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(Color.White)) {
        Canvas(Modifier.fillMaxSize()) {
            val gs = size.width / 36f
            var x = 0f; while (x < size.width) { drawLine(Color(0xFFDCE3EA), Offset(x, 0f), Offset(x, size.height), 1.5f); x += gs }
            var y = 0f; while (y < size.height) { drawLine(Color(0xFFDCE3EA), Offset(0f, y), Offset(size.width, y), 1.5f); y += gs }
            var r = gs; while (r < size.width - gs) { drawCircle(Color(0xFF222222), gs * 0.32f, Offset(r, gs * 0.7f), style = Stroke(gs * 0.18f)); r += gs * 2.2f }
            fun p(i: Int) = Offset(pos[i].first * size.width, pos[i].second * size.height)
            val pen = PEN
            if (nb.shown >= 2) arrow(Offset(p(0).x + 10f, p(0).y - 50f), Offset(p(1).x - 120f, p(1).y + 10f), Offset(p(0).x + 30f, p(1).y - 10f), pen)
            if (nb.shown >= 3) arrow(Offset(p(1).x + 120f, p(1).y + 10f), Offset(p(2).x - 10f, p(2).y - 50f), Offset(p(2).x - 30f, p(1).y - 10f), pen)
            if (nb.shown >= 4) arrow(Offset(p(2).x, p(2).y + 40f), Offset(p(3).x + 110f, p(3).y - 10f), Offset(p(2).x + 10f, p(3).y - 20f), pen)
            if (nb.back) arrow(Offset(p(3).x - 110f, p(3).y - 10f), Offset(p(0).x, p(0).y + 50f), Offset(p(0).x - 10f, p(3).y), BADR)
            if (nb.techFailed) arrow(Offset(p(2).x - 60f, p(2).y + 10f), Offset(p(1).x + 30f, p(1).y + 70f), Offset(p(1).x + 120f, p(2).y + 40f), BADR)
        }
        STEPS.forEachIndexed { i, s ->
            if (i < nb.shown) {
                val (fx, fy) = pos[i]
                Column(Modifier.offset((fx * 900 - 130).dp, (fy * 620 - 40).dp).width(260.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(s, fontFamily = hand, fontSize = 36.sp, color = PEN, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 38.sp)
                    if (i == 1 && nb.tech != null) Text(nb.tech, fontFamily = hand, fontSize = 32.sp, color = Color(0xFF7A3FD1), fontWeight = FontWeight.Bold)
                    if (i == 3 && nb.correct) Text("Correct result", fontFamily = hand, fontSize = 36.sp, color = Color(0xFF19B34A), fontWeight = FontWeight.Bold)
                }
            }
        }
        if (nb.techFailed) Text("Technique fails", fontFamily = hand, fontSize = 30.sp, color = BADR, fontWeight = FontWeight.Bold, modifier = Modifier.offset(560.dp, 330.dp))
        if (nb.back) Text("Incorrect? Start again", fontFamily = hand, fontSize = 28.sp, color = BADR, fontWeight = FontWeight.Bold, modifier = Modifier.offset(40.dp, 530.dp))
    }
}

private fun DrawScope.arrow(a: Offset, b: Offset, c: Offset, color: Color) {
    val path = Path().apply { moveTo(a.x, a.y); quadraticTo(c.x, c.y, b.x, b.y) }
    drawPath(path, color, style = Stroke(7f, cap = StrokeCap.Round))
    val dx = b.x - c.x; val dy = b.y - c.y; val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val ux = dx / len; val uy = dy / len
    drawLine(color, b, Offset(b.x - 26f * ux + 14f * uy, b.y - 26f * uy - 14f * ux), 7f, StrokeCap.Round)
    drawLine(color, b, Offset(b.x - 26f * ux - 14f * uy, b.y - 26f * uy + 14f * ux), 7f, StrokeCap.Round)
}

@Composable
private fun CycleStation(done: Boolean, onDone: () -> Unit, onPond: () -> Unit, onNext: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var nb by remember { mutableStateOf(Notebook()) }
    var phase by remember { mutableStateOf(0) }   // 0 order the steps, 1 correct?, 2 interactive 1.2, 3 done
    var sub by remember { mutableStateOf(0) }     // progress inside interactive 1.2
    var note by remember { mutableStateOf("Tap the four steps on the table in the right order.") }
    val order = remember { listOf(2, 0, 3, 1) }   // table slot -> step index
    val slotX = listOf(-0.39f, -0.13f, 0.13f, 0.39f)
    val blockM = remember { pbr(0.86f, 0.74f, 0.52f, 0.7f) }
    val blocks = remember { slotX.map { x -> bBox(0.22f, 0.05f, 0.09f, blockM, 0.012f).apply { bPut(Vector3(x, TABLE_Y + 0.025f, TABLE_Z + 0.20f)) } } }
    val blockTags = remember { slotX.map { x -> at(x, TABLE_Y + 0.09f, TABLE_Z + 0.22f, pitch = -35f) } }
    // The notebook is drawn inside the question panel; this point (on that panel) is where the confetti bursts.
    val notebookE = remember { at(PANEL_HALF_GAP, TABLE_Y + 0.25f, TABLE_Z - 0.12f) }
    val backdrop = remember { framedPicture("maze_garden.jpg", 1.9f * BACK_K, 0.71f * BACK_K, Vector3(0f, BACK_Y, BACK_Z)) }

    fun tapBlock(slot: Int) {
        if (phase != 0) return
        val step = order[slot]
        if (step == nb.shown) {
            Sfx.snap(); nb = nb.copy(shown = nb.shown + 1)
            scope.launch { tweenTo(blocks[slot], Vector3(slotX[slot], TABLE_Y + 0.25f, TABLE_Z - 0.1f), 350); blocks[slot].bPut(HIDDEN); blockTags[slot].bPut(HIDDEN) }
            if (nb.shown == 4) { phase = 1; note = "Is the result correct?" } else note = "Good. What comes next?"
        } else {
            Sfx.wrong(); note = "Not yet. Polya's process starts with understanding and ends with looking back."
            scope.launch { shake(blockTags[slot], Vector3(slotX[slot], TABLE_Y + 0.09f, TABLE_Z + 0.22f)) }
        }
    }
    fun answer(correct: Boolean) {
        if (correct) { Sfx.sideOk(); nb = nb.copy(correct = true, back = false); note = "The process is complete when the result is correct. Now Interactive 1.2: what if a technique fails?"; phase = 2; sub = 0 }
        else { Sfx.wrong(); nb = nb.copy(back = true); note = "Then we go back to the beginning, reread the question and start the process again." }
    }
    fun step12(choice: Int) {
        when (sub) {
            0 -> { BookMusic.play(ctx, "music_urban_garden"); nb = Notebook(shown = 3, tech = "Guess and Test"); note = "We chose Guess and Test and applied it..."; sub = 1 }
            1 -> { Sfx.wrong(); nb = nb.copy(techFailed = true); note = "...but failed to reach the result. What now?"; sub = 2 }
            2 -> if (choice == 0) { Sfx.wrong(); note = "Trying the same thing again and again gets us nowhere. Try a new approach." }
                 else { Sfx.snap(); nb = Notebook(shown = 3, tech = "Look for a Pattern"); note = "The failure gave us the idea that Look for a Pattern fits better. Apply it!"; sub = 3 }
            3 -> { Sfx.win(); nb = nb.copy(shown = 4, correct = true); note = "This time we solved the problem."; sub = 4; phase = 3; onDone(); scope.launch { confetti(notebookE, Vector3(0f, 0.1f, 0.05f)) } }
        }
    }
    Autoplay { mode ->
        if (mode == "solve") { delay(1500); listOf(1, 3, 0, 2).forEach { tapBlock(it); delay(900) }; answer(false); delay(1500); answer(true); delay(1500); step12(0); delay(1200); step12(0); delay(1200); step12(1); delay(1200); step12(0) }
    }

    blockTags.forEachIndexed { slot, e -> e.Tag(STEPS[order[slot]], 250, 96, Color(0xE01B2A44), size = 22) { tapBlock(slot) } }

    Station(
        1, CH1_SECTIONS[0].title, CH1_SECTIONS[0].banner, backdrop, S1_PAGES, "music_typewriter", done, onPond, onNext,
        scene = blocks + blockTags + listOf(notebookE),
    ) {
        BT(if (phase < 2) "Interactive 1.1" else "Interactive 1.2", 24, BROWN, true)
        BT(if (phase < 2) "Problem Solving Process" else "Problem Solving-Technique Shifting", 30, INK, true)
        BT(note, 23)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            when {
                phase == 1 -> { BBtn("Yes, correct", OKG, size = 22) { answer(true) }; BBtn("No, incorrect", BADR, size = 22) { answer(false) } }
                phase == 2 && sub == 0 -> BBtn("Choose a technique", size = 22) { step12(0) }
                phase == 2 && sub == 1 -> BBtn("Apply Guess and Test", size = 22) { step12(0) }
                phase == 2 && sub == 2 -> { BBtn("Apply it again", BADR, size = 22) { step12(0) }; BBtn("Choose another", OKG, size = 22) { step12(1) } }
                phase == 2 && sub == 3 -> BBtn("Apply Look for a Pattern", OKG, size = 22) { step12(0) }
                phase == 3 -> BT("\"It is better to solve one problem in several ways than several problems in one way.\"", 21, PEN, true, italic = true)
            }
        }
        Spacer(Modifier.weight(1f))
        // The book's notebook widget (laid out at 900 x 620 dp), shrunk to fit the panel.
        Box(Modifier.fillMaxWidth().height(390.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.requiredSize(900.dp, 620.dp).graphicsLayer(scaleX = 0.63f, scaleY = 0.63f)) { NotebookPage(nb) }
        }
    }
}

// ---- Section 4: choose a technique ----------------------------------------------------------------------------------

@Composable
private fun TechniqueStation(done: Boolean, onDone: () -> Unit, onPond: () -> Unit, onNext: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf(0) }
    var answered by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("Which technique would you try? Tap a token on the table.") }
    val question = TECHNIQUE_QUESTIONS[q.coerceIn(0, TECHNIQUE_QUESTIONS.size - 1)]
    val xs = listOf(-0.39f, -0.13f, 0.13f, 0.39f)
    val brass = remember { pbr(0.83f, 0.66f, 0.32f, 0.3f, 1f) }
    val tokens = remember { xs.map { x -> ModelEntity(MeshResource.createCylinder(0.03f, 0.07f), brass).apply { bPut(Vector3(x, TABLE_Y + 0.015f, TABLE_Z + 0.17f)) } } }
    val tokenTags = remember { xs.map { x -> at(x, TABLE_Y + 0.10f, TABLE_Z + 0.19f, pitch = -35f) } }
    val backdrop = remember { framedPicture("picnic.jpg", 1.54f * BACK_K, 0.84f * BACK_K, Vector3(0f, BACK_Y, BACK_Z)) }

    fun pick(i: Int) {
        if (answered) return
        val question = TECHNIQUE_QUESTIONS[q]
        val t = question.options[i]
        if (t in question.good) {
            answered = true; Sfx.sideOk(); note = "Yes: $t. ${question.why}"
            scope.launch { tweenTo(tokens[i], Vector3(xs[i], TABLE_Y + 0.12f, TABLE_Z + 0.17f), 300); delay(300); tweenTo(tokens[i], Vector3(xs[i], TABLE_Y + 0.015f, TABLE_Z + 0.17f), 300) }
            if (q == TECHNIQUE_QUESTIONS.size - 1) { onDone(); BookMusic.play(ctx, "music_choose") }
        } else { Sfx.wrong(); note = "$t is not the best start here. Look at the unknown again."; scope.launch { shake(tokenTags[i], Vector3(xs[i], TABLE_Y + 0.10f, TABLE_Z + 0.19f)) } }
    }
    Autoplay { mode -> if (mode == "solve") { delay(1500); TECHNIQUE_QUESTIONS.forEachIndexed { k, tq -> q = k; answered = false; delay(800); pick(tq.options.indexOfFirst { it in tq.good }); delay(1500) } } }

    tokenTags.forEachIndexed { i, e -> e.Tag(question.options[i], 250, 84, if (answered && question.options[i] in question.good) Color(0xE02F8F4E) else Color(0xE01B2A44), size = 22) { pick(i) } }

    Station(
        4, CH1_SECTIONS[3].title, CH1_SECTIONS[3].banner, backdrop, S4_PAGES, "music_forest", done, onPond, onNext,
        scene = tokens + tokenTags,
    ) {
        BT("Make a plan  -  problem ${question.id} (${q + 1} of ${TECHNIQUE_QUESTIONS.size})", 22, BROWN, true)
        BT(question.ownWords, 36, INK, true)
        BT(note, 28, if (answered) OKG else BROWN)
        if (answered && q < TECHNIQUE_QUESTIONS.size - 1) BBtn("Next problem") { q += 1; answered = false; note = "Which technique would you try?" }
        if (answered && q == TECHNIQUE_QUESTIONS.size - 1) BT("We chose the technique, and now it's time to apply!", 26, OKG, true)
    }
}

// ---- Section 5: the train that never changes tracks -----------------------------------------------------------------

@Composable
private fun TrainStation(done: Boolean, onDone: () -> Unit, onPond: () -> Unit, onNext: () -> Unit) {
    val ctx = LocalContext.current
    val cx = -0.20f; val cz = TABLE_Z - 0.02f; val r = 0.17f
    val y = TABLE_Y + 0.012f
    var loops by remember { mutableStateOf(0) }
    var switched by remember { mutableStateOf(false) }
    var arrived by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("Our train applies the same technique around the same loop.") }
    val railM = remember { pbr(0.25f, 0.22f, 0.20f, 0.6f) }
    val sleepers = remember {
        (0 until 24).map { k -> val a = 2 * PI * k / 24; bBox(0.05f, 0.008f, 0.014f, railM, 0.002f).apply { bPut(Vector3(cx + r * cos(a).toFloat(), y, cz + r * sin(a).toFloat())); bRot(0f, -Math.toDegrees(a).toFloat(), 0f) } } +
            (1..12).map { k -> bBox(0.014f, 0.008f, 0.05f, railM, 0.002f).apply { bPut(Vector3(cx + k * 0.05f, y, cz + r)) } }
    }
    val engineM = remember { pbr(0.80f, 0.20f, 0.15f, 0.5f) }
    val wagonM = remember { pbr(0.20f, 0.45f, 0.80f, 0.5f) }
    val train = remember { listOf(bBox(0.07f, 0.05f, 0.045f, engineM, 0.008f)) + List(2) { bBox(0.06f, 0.04f, 0.04f, wagonM, 0.008f) } }
    val station = remember { bBox(0.12f, 0.08f, 0.08f, pbr(0.86f, 0.74f, 0.52f, 0.7f), 0.01f).apply { bPut(Vector3(cx + 0.66f, TABLE_Y + 0.04f, cz + r - 0.1f)) } }
    val stationTag = remember { at(cx + 0.66f, TABLE_Y + 0.16f, cz + r - 0.08f, pitch = -20f) }
    val lever = remember { bBox(0.012f, 0.08f, 0.012f, pbr(0.9f, 0.75f, 0.2f, 0.4f), 0.003f).apply { bPut(Vector3(cx + 0.02f, TABLE_Y + 0.04f, cz + r + 0.06f)) } }
    val backdrop = videoScreen("railroad", 1.5f * BACK_K, 0.84f * BACK_K, Vector3(0f, BACK_Y, TABLE_Z - 0.30f))

    LaunchedEffect(Unit) {
        // the train runs clockwise (angle falls); at the front of the loop (90 degrees) it can leave along the straight line
        var a = PI / 2 + 0.3; var straight = -1f; var lastLap = a
        while (true) {
            if (straight >= 0f) {
                straight = (straight + 0.004f).coerceAtMost(0.62f)
                train.forEachIndexed { i, e -> val s = straight - i * 0.075f; if (s >= 0f) { e.bPut(Vector3(cx + s, y + 0.03f, cz + r)); e.bRot(0f, 0f, 0f) } }
                if (straight >= 0.62f && !arrived) { arrived = true; Sfx.win(); BookMusic.sfx(ctx, "sfx_train"); note = "We changed tracks and reached the result!"; onDone() }
            } else {
                a -= 0.025
                val m = ((a % (2 * PI)) + 2 * PI) % (2 * PI)
                if (switched && m <= PI / 2 && m > PI / 2 - 0.03) straight = 0f
                if (lastLap - a >= 2 * PI) { lastLap = a; loops += 1 }
                train.forEachIndexed { i, e ->
                    val ai = a + i * 0.45
                    e.bPut(Vector3(cx + r * cos(ai).toFloat(), y + 0.03f, cz + r * sin(ai).toFloat()))
                    e.bRot(0f, -Math.toDegrees(ai).toFloat() + 90f, 0f)
                }
            }
            delay(33)
        }
    }
    LaunchedEffect(loops) {
        if (loops >= 1 && !switched) note = when (loops) { 1 -> "Round and round: the same technique again."; 2 -> "It will always stay in the same loop..."; else -> "...and it cannot complete its journey. Change the technique!" }
    }
    Autoplay { mode -> if (mode == "solve") { delay(9000); switched = true; note = "Switch thrown." } }
    LaunchedEffect(switched) { lever.bRot(0f, 0f, if (switched) -35f else 20f) }

    stationTag.Tag("Result", 160, 60, Color(0xE02F8F4E), size = 26)

    Station(
        5, CH1_SECTIONS[4].title, CH1_SECTIONS[4].banner, backdrop, S5_PAGES, "music_desert", done, onPond, onNext,
        scene = sleepers + train + listOf(station, stationTag, lever), panelsZ = TABLE_Z - 0.30f, // behind the track
    ) {
        BT("A train in a loop", 30, INK, true)
        BT(note, 25)
        BT("Loops so far: $loops", 24, BROWN, true)
        if (!switched) BBtn("Change the technique (switch tracks)", OKG) { switched = true; Sfx.snap(); note = "Switch thrown. Watch the next pass." }
        if (arrived) BT("Be bold and start over. Often, a fresh start and a different technique will result in success.", 24, PEN, true, italic = true)
    }
}

// ---- Section 6: look back on problem 1.5 ------------------------------------------------------------------------------

@Composable
private fun LookBackStation(done: Boolean, onDone: () -> Unit, onPond: () -> Unit, onNext: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var t by remember { mutableStateOf(5) }
    var checked by remember { mutableStateOf(false) }
    val c = coinCheck(t)
    val okSue = c.whole(c.sueFives); val okWill = c.whole(c.willTens); val okSame = okSue && okWill && kotlin.math.abs(c.sueCoins - c.willCoins) < 1e-9
    val allOk = okSue && okWill && okSame
    val silver = remember { pbr(0.80f, 0.80f, 0.82f, 0.3f, 1f) }
    val copper = remember { pbr(0.75f, 0.45f, 0.25f, 0.35f, 1f) }
    fun stack(m: Material, r: Float) = List(18) { ModelEntity(MeshResource.createCylinder(0.006f, r), m).apply { bPut(HIDDEN) } }
    val sueT = remember { stack(silver, 0.026f) }; val sueF = remember { stack(copper, 0.02f) }
    val wilT = remember { stack(silver, 0.026f) }; val wilF = remember { stack(copper, 0.02f) }
    val nameE = remember { listOf(at(-0.30f, TABLE_Y + 0.04f, TABLE_Z + 0.22f, pitch = -60f), at(0.30f, TABLE_Y + 0.04f, TABLE_Z + 0.22f, pitch = -60f)) }
    val backdrop = videoScreen("detective", 1.5f * BACK_K, 0.84f * BACK_K, Vector3(0f, BACK_Y, BACK_Z))

    fun place(list: List<Entity>, n: Double, x: Float) = list.forEachIndexed { i, e -> e.bPut(if (i < n.toInt().coerceAtLeast(0)) Vector3(x, TABLE_Y + 0.004f + i * 0.0125f, TABLE_Z + 0.08f) else HIDDEN) }
    LaunchedEffect(t) {
        place(sueT, c.sueTens.toDouble(), -0.31f); place(sueF, c.sueFives, -0.21f)
        place(wilT, c.willTens, 0.21f); place(wilF, c.willFives.toDouble(), 0.31f)
        checked = false
    }
    fun check() {
        checked = true
        if (allOk) { Sfx.win(); BookMusic.sfx(ctx, "sfx_rocket"); onDone(); scope.launch { confetti(nameE[0], Vector3(0.26f, 0.1f, 0f)) } } else Sfx.wrong()
    }
    Autoplay { mode -> if (mode == "solve") { delay(2000); check(); delay(2500); t = 4; delay(1200); check() } }

    fun fmt(v: Double) = if (c.whole(v)) "${v.toLong()}" else "%.1f".format(v)
    nameE[0].Tag("Sue: ${c.sueTens} x 10c + ${fmt(c.sueFives)} x 5c", 330, 60, if (checked && !okSue) Color(0xE0B3402A) else Color(0xE01B2A44), size = 20)
    nameE[1].Tag("William: ${fmt(c.willTens)} x 10c + ${c.willFives} x 5c", 360, 60, if (checked && !okWill) Color(0xE0B3402A) else Color(0xE01B2A44), size = 20)

    Station(
        6, CH1_SECTIONS[5].title, CH1_SECTIONS[5].banner, backdrop, S6_PAGES, "music_sneaky", done, onPond, onNext,
        scene = sueT + sueF + wilT + wilF + nameE,
    ) {
        BT("Look back: Problem 1.5", 30, INK, true)
        BT("A student answered: \"Sue has $t ten-cent coins.\" Check the answer against every condition.", 24)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BBtn("-", size = 32) { t = (t - 1).coerceIn(0, 7) }
            BT("$t ten-cents", 28, INK, true)
            BBtn("+", size = 32) { t = (t + 1).coerceIn(0, 7) }
            BBtn("Check", OKG) { check() }
        }
        if (checked) {
            BT("${if (okSue) "OK" else "NO"}  Sue's coins make 75 cents", 23, if (okSue) OKG else BADR, true)
            BT("${if (okWill) "OK" else "NO"}  William's coins make 90 cents (${fmt(c.willTens)} ten-cents)", 23, if (okWill) OKG else BADR, true)
            BT("${if (okSame) "OK" else "NO"}  Same number of coins (${fmt(c.sueCoins)} and ${fmt(c.willCoins)})", 23, if (okSame) OKG else BADR, true)
            BT(if (allOk) "Correct: Sue has 4 ten-cent coins. Look back again and again!" else "Look back: the answer breaks a condition. Change it and check again.", 24, if (allOk) OKG else BADR, true)
        }
    }
}
