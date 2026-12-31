package com.akifacar.catchthefish.content

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akifacar.catchthefish.game.Autoplay
import com.akifacar.catchthefish.game.Panel
import com.akifacar.catchthefish.game.Sfx
import com.akifacar.catchthefish.game.bBall
import com.akifacar.catchthefish.game.bBox
import com.akifacar.catchthefish.game.bPut
import com.akifacar.catchthefish.game.pbr
import com.akifacar.catchthefish.game.shake
import com.akifacar.catchthefish.game.tweenTo
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val HIDDEN = Vector3(0f, -10f, 0f)
private val TRAY_X = listOf(-0.42f, -0.14f, 0.14f, 0.42f)
private const val TRAY_Z = TABLE_Z + 0.17f

/**
 * Understanding a problem, done with the hands (sections 2 and 3):
 *  1. tap the phrases that are not needed to cross them out (the book's Image 1.2 way),
 *  2. read the problem in your own words,
 *  3. tap a card, then tap a tray on the table: Data, Unknown, Condition or Not needed; the card flies into it,
 *  4. for 1.3, draw a marble from one of the three mislabeled boxes on the table; 1.1 and 1.2 open their games.
 */
@Composable
internal fun UnderstandStation(
    number: Int, title: String, banner: String, backdrop: Entity, pages: List<BookText>, music: String,
    problems: List<Understand>, done: Boolean, onDone: () -> Unit, onPond: () -> Unit, onNext: () -> Unit, onPlay: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var which by remember { mutableStateOf(0) }
    val solvedIds = remember { mutableStateListOf<String>() }
    val p = problems[which]
    var step by remember(which) { mutableStateOf(0) }          // 0 strike, 1 own words + sort, 2 boxes (1.3), 3 done
    val struck = remember(which) { mutableStateListOf<Int>() }
    var strikeNote by remember(which) { mutableStateOf("") }
    val placed = remember(which) { mutableStateListOf<Int>() }  // card indices already in a tray
    var picked by remember(which) { mutableStateOf<Int?>(null) }
    var sortNote by remember(which) { mutableStateOf("Tap a card, then tap its tray on the table.") }
    val cards = remember(which) { p.cards.indices.shuffled(java.util.Random(which.toLong() + 7)) }

    // 3D pieces: four trays and a card tile per card, three boxes with a marble for 1.3
    val trayM = remember { pbr(0.42f, 0.30f, 0.18f, 0.6f) }
    val tileM = remember { pbr(0.97f, 0.95f, 0.88f, 0.8f) }
    val trays = remember { TRAY_X.map { x -> bBox(0.24f, 0.035f, 0.16f, trayM, 0.01f).apply { bPut(Vector3(x, TABLE_Y + 0.018f, TRAY_Z)) } } }
    val trayTags = remember { TRAY_X.map { x -> at(x, TABLE_Y + 0.085f, TRAY_Z + 0.07f, pitch = -30f) } }
    val tiles = remember { List(4) { bBox(0.16f, 0.006f, 0.10f, tileM, 0.004f).apply { bPut(HIDDEN) } } }
    val boxM = remember { pbr(0.86f, 0.74f, 0.52f, 0.7f) }
    val boxes = remember { List(3) { k -> bBox(0.16f, 0.14f, 0.14f, boxM, 0.01f).apply { bPut(HIDDEN) } } }
    val boxTags = remember { List(3) { at(0f, 0f, 0f).apply { bPut(HIDDEN) } } }
    val marble = remember { bBall(0.025f, pbr(0.98f, 0.85f, 0.15f, 0.3f)).apply { bPut(HIDDEN) } }
    val marbleW = remember { bBall(0.025f, pbr(0.97f, 0.97f, 0.97f, 0.3f)).apply { bPut(HIDDEN) } }
    var boxLabels by remember(which) { mutableStateOf(listOf("Y", "W", "M")) }
    var boxNote by remember(which) { mutableStateOf("All three labels are wrong. Tap the box you would take a marble from.") }
    val phraseE = remember { at(0f, TABLE_Y + 0.23f, TABLE_Z - 0.13f, pitch = -25f) }

    fun layoutTable() {
        val boxStep = step == 2
        trays.forEachIndexed { i, e -> e.bPut(if (!boxStep && i < (if (p.cards.any { it.tray == 3 }) 4 else 3)) Vector3(TRAY_X[i], TABLE_Y + 0.018f, TRAY_Z) else HIDDEN) }
        trayTags.forEachIndexed { i, e -> e.bPut(if (!boxStep && i < (if (p.cards.any { it.tray == 3 }) 4 else 3)) Vector3(TRAY_X[i], TABLE_Y + 0.085f, TRAY_Z + 0.07f) else HIDDEN) }
        tiles.forEachIndexed { i, e -> if (i !in placed || boxStep) e.bPut(HIDDEN) }
        boxes.forEachIndexed { i, e -> e.bPut(if (boxStep) Vector3(-0.3f + i * 0.3f, TABLE_Y + 0.07f, TRAY_Z) else HIDDEN) }
        boxTags.forEachIndexed { i, e -> e.bPut(if (boxStep) Vector3(-0.3f + i * 0.3f, TABLE_Y + 0.2f, TRAY_Z + 0.02f) else HIDDEN) }
        if (!boxStep) { marble.bPut(HIDDEN); marbleW.bPut(HIDDEN) }
    }
    LaunchedEffect(which, step) { layoutTable() }

    fun checkStrike() {
        val missed = p.phrases.indices.count { p.phrases[it].extra && it !in struck }
        val wrong = struck.count { !p.phrases[it].extra }
        if (missed == 0 && wrong == 0) { Sfx.sideOk(); strikeNote = "Like the book. Now read it in your own words."; step = 1 }
        else { Sfx.wrong(); strikeNote = buildString { if (missed > 0) append("$missed unnecessary part${if (missed > 1) "s" else ""} still there. "); if (wrong > 0) append("$wrong crossed part${if (wrong > 1) "s are" else " is"} needed.") } }
    }
    fun drop(tray: Int) {
        val c = picked ?: run { sortNote = "First tap a card."; return }
        if (p.cards[c].tray == tray) {
            placed.add(c); picked = null; Sfx.snap()
            val n = placed.count { p.cards[it].tray == tray }
            val tile = tiles[c]
            tile.bPut(Vector3(0.80f, 1.40f, -1.15f))
            scope.launch { tweenTo(tile, Vector3(TRAY_X[tray], TABLE_Y + 0.04f + n * 0.008f, TRAY_Z), 500) }
            sortNote = "\"${p.cards[c].text}\" is ${TRAYS[tray].lowercase()}."
            if (placed.size == p.cards.size) {
                Sfx.sideOk()
                if (p.id == "1.3") { step = 2 } else { step = 3; if (p.id !in solvedIds) solvedIds.add(p.id) }
            }
        } else { Sfx.wrong(); sortNote = "Not ${TRAYS[tray].lowercase()}. Read the card again."; scope.launch { shake(trayTags[tray], Vector3(TRAY_X[tray], TABLE_Y + 0.085f, TRAY_Z + 0.07f)) } }
    }
    fun drawFrom(box: Int) {
        if (step != 2) return
        val from = Vector3(-0.3f + box * 0.3f, TABLE_Y + 0.12f, TRAY_Z)
        val ball = if (boxLabels[box] == "M") marble else marbleW
        (if (ball === marble) marbleW else marble).bPut(HIDDEN)
        ball.bPut(from)
        scope.launch { tweenTo(ball, Vector3(from.x, TABLE_Y + 0.30f, TRAY_Z + 0.05f), 500) }
        when (boxLabels[box]) {
            "M" -> {
                Sfx.win()
                boxNote = "A yellow marble! The box labeled M is not mixed, so it is all yellow. Then W must be mixed and Y is white."
                scope.launch { delay(1400); boxLabels = listOf("W", "M", "Y"); step = 3; if (p.id !in solvedIds) solvedIds.add(p.id) }
            }
            else -> { Sfx.wrong(); boxNote = "A white marble. But a box labeled ${boxLabels[box]} could hold white or mixed balls, so we still do not know. Try another box." }
        }
    }
    LaunchedEffect(solvedIds.size) { if (solvedIds.size == problems.size && !done) onDone() }

    Autoplay { mode ->
        if (mode == "solve") {
            delay(2000)
            p.phrases.indices.filter { p.phrases[it].extra }.forEach { struck.add(it); delay(400) }
            checkStrike(); delay(1500)
            p.cards.indices.forEach { c -> picked = c; delay(500); drop(p.cards[c].tray); delay(900) }
            if (p.id == "1.3") { delay(1500); drawFrom(0); delay(2000); drawFrom(2) }
        }
    }

    phraseE.Panel(880, 430) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(26.dp)).background(Color(0xFFFFFDF7)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BT("Problem ${p.id}  ${p.title}", 26, BROWN, true)
            if (step == 0) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    p.phrases.forEachIndexed { i, ph ->
                        val off = i in struck
                        Text(
                            ph.text, fontSize = 21.sp, lineHeight = 27.sp,
                            color = if (off) Color(0xFF8E887C) else INK,
                            textDecoration = if (off) TextDecoration.LineThrough else TextDecoration.None,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (off) Color(0xFFE9E3D6) else Color(0xFFF3EEE2))
                                .clickable { if (off) struck.remove(i) else struck.add(i); Sfx.snap() }.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            } else {
                BT("In our own words:", 22, PEN, true)
                BT(p.ownWords, 25, PEN, italic = true)
                if (p.id == "1.3") bookBitmap(ctx, "corrected_1_3.jpg")?.let {
                    Image(it, "Image 1.2", Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Fit)
                }
            }
        }
    }
    trayTags.forEachIndexed { i, e -> e.Tag(TRAYS[i], 230, 66, if (i == 3) Color(0xE0857A68) else Color(0xE02E6FC0), size = 24) { drop(i) } }
    boxTags.forEachIndexed { i, e -> e.Tag(boxLabels[i], 120, 90, Color(0xE0FFFFFF), PEN, 54) { drawFrom(i) } }

    Station(
        number, title, banner, backdrop, pages, music, done, onPond, onNext,
        scene = trays + trayTags + tiles + boxes + boxTags + listOf(marble, marbleW, phraseE), controlsHeight = 660,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            problems.forEachIndexed { i, q ->
                val ok = q.id in solvedIds
                Box(
                    Modifier.height(56.dp).clip(RoundedCornerShape(28.dp)).background(if (i == which) SKY else if (ok) OKG else Color(0xFFD9D2C2))
                        .clickable { which = i }.padding(horizontal = 16.dp),
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                ) { BT(if (ok) "${q.id} ok" else q.id, 22, if (i == which || ok) Color.White else INK, true) }
            }
        }
        when (step) {
            0 -> {
                BT("1. Cross out", 30, INK, true)
                BT("Tap every part of the problem on the table that we do not need. Tap again to bring it back.", 24)
                if (strikeNote.isNotEmpty()) BT(strikeNote, 23, BADR, true)
                BBtn("Check", OKG) { checkStrike() }
            }
            1 -> {
                BT("2. Data, Unknown, Condition", 30, INK, true)
                cards.filter { it !in placed }.forEach { c ->
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (picked == c) Color(0xFFFFE3A8) else Color.White)
                            .border(3.dp, if (picked == c) Color(0xFFF2A93B) else Color(0xFFE0D8C8), RoundedCornerShape(16.dp))
                            .clickable { picked = c; Sfx.snap() }.padding(14.dp),
                    ) { BT(p.cards[c].text, 23, INK, true) }
                }
                BT(sortNote, 22, BROWN)
            }
            2 -> {
                BT("3. Take one marble", 30, INK, true)
                BT(boxNote, 24)
            }
            else -> {
                BT("Understood!", 34, OKG, true)
                BT(if (p.id == "1.3") boxNote else "You found the data, the unknown and the condition, as the book does.", 24)
                p.game?.let { g -> BBtn("Play problem ${p.id}", SKY) { onPlay(g) } }
                if (which < problems.size - 1) BBtn("Next problem") { which += 1 }
            }
        }
    }
}
