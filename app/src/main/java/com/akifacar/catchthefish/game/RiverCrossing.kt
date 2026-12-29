package com.akifacar.catchthefish.game

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.ModelFormat
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private const val TAG = "CTF_RIVER"
private const val Z = -1.3f
private val NAMES = listOf("Wolf", "Goat", "Cabbage")
private const val TILT = 55f                       // the diorama leans toward the player like a drafting table

/** One box of the state diagram: who stands on the left bank, where the farmer is, and how we got here. */
internal class RiverNode(val left: Int, val farmer: Int, val parent: Int, val cargo: Int, val bad: String?, val seen: Boolean)

/** Pre-order list of (node, indent level). The first child continues the line, later children are indented as new branches. */
internal fun riverLayout(nodes: List<RiverNode>): List<Pair<Int, Int>> {
    val kids = nodes.indices.filter { nodes[it].parent >= 0 }.groupBy { nodes[it].parent }
    val out = mutableListOf<Pair<Int, Int>>()
    fun go(n: Int, level: Int) { out.add(n to level); kids[n]?.forEachIndexed { k, c -> go(c, if (k == 0) level else level + 1) } }
    go(0, 0)
    return out
}

/** Book-style compact code for a box, e.g. "fcgw|" (farmer+cabbage+goat+wolf on the left, nothing on the right). */
internal fun riverCode(n: RiverNode): String {
    fun side(bank: Int): String {
        val sb = StringBuilder()
        if (n.farmer == bank) sb.append('f')
        if ((n.left shr 0) and 1 == (if (bank == 0) 1 else 0)) sb.append('w')
        if ((n.left shr 1) and 1 == (if (bank == 0) 1 else 0)) sb.append('g')
        if ((n.left shr 2) and 1 == (if (bank == 0) 1 else 0)) sb.append('c')
        return sb.toString()
    }
    return "${side(0)}|${side(1)}"
}

/** Tree layout like the book's Diagram 6.3: every node gets an (x, y) slot, y = trip depth, x spread so siblings split left/right of their parent. */
internal class RiverSlot(val node: Int, val depth: Int, val x: Float)

internal fun riverTree(nodes: List<RiverNode>): List<RiverSlot> {
    val kids = nodes.indices.filter { nodes[it].parent >= 0 }.groupBy { nodes[it].parent }
    fun leafSpan(n: Int): Int { val c = kids[n]; return if (c.isNullOrEmpty()) 1 else c.sumOf { leafSpan(it) } }
    val out = mutableListOf<RiverSlot>()
    fun go(n: Int, depth: Int, x0: Float, x1: Float) {
        out.add(RiverSlot(n, depth, (x0 + x1) / 2f))
        val c = kids[n] ?: return
        var cursor = x0
        val spans = c.map { leafSpan(it) }
        val total = spans.sum().coerceAtLeast(1)
        c.forEachIndexed { i, child ->
            val w = (x1 - x0) * spans[i] / total
            go(child, depth + 1, cursor, cursor + w)
            cursor += w
        }
    }
    go(0, 0, 0f, 1f)
    return out
}

/** The first animal pair that would be eaten on a bank holding the given item bits (wolf 1, goat 2, cabbage 4). */
internal fun riverEaten(bank: Int): String? = when {
    bank and 3 == 3 -> "The wolf ate the goat!"
    bank and 6 == 6 -> "The goat ate the cabbage!"
    else -> null
}

private fun Entity.at(p: Vector3) { components[TransformComponent::class.java]?.setPosition(p) }
private fun Entity.pos(): Vector3 = components[TransformComponent::class.java]?.position ?: Vector3.ZERO
private fun Entity.turn(pitch: Float, yaw: Float) { components[TransformComponent::class.java]?.setEulerAngles(EulerAngles(pitch, yaw, 0f)) }

@Composable
private fun hit(e: Entity, w: Int, h: Int, y: Float, onTap: () -> Unit) {
    e.at(Vector3(0f, y, 0.03f)); e.turn(-TILT, 0f)
    e.components.set(attachmentPanelComponent(size = panelSize(w.dp, h.dp)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).clickable { onTap() })
    })
}

private fun loadArt(context: android.content.Context, name: String): ImageBitmap =
    BitmapFactory.decodeStream(context.assets.open("art/$name.png")).let { Bitmap.createScaledBitmap(it, 256, 256, true) }.asImageBitmap()

/** A 3D model from assets/models, scaled and shifted so it stands on y = 0 and is centered on x and z. */
private class ModelSpec(val file: String, val scale: Float, val cx: Float, val minY: Float, val cz: Float)

private val SPECS = mapOf(
    "wolf" to ModelSpec("wolf.glb", 0.105f, 0f, 0.358f, 0f),
    "goat" to ModelSpec("goat.glb", 0.098f, 0f, -0.889f, 0f),
    "cabbage" to ModelSpec("cabbage.glb", 0.040f, 0f, -0.941f, 0f),
    "farmer" to ModelSpec("farmer.glb", 0.165f, 0.023f, 0.676f, 0.104f),
    "boat" to ModelSpec("boat.glb", 0.095f, 0f, 0f, 0f),
)

private fun loadModel(context: android.content.Context, key: String): Entity {
    val spec = SPECS.getValue(key)
    val model = try {
        val t = System.currentTimeMillis()
        Entity.load(context.assets.open("models/${spec.file}"), ModelFormat.GLTF).also { Log.i(TAG, "loaded $key in ${System.currentTimeMillis() - t} ms") }
    } catch (t: Throwable) { Log.e(TAG, "model $key failed: $t"); Entity() }
    model.at(Vector3(-spec.cx, -spec.minY, -spec.cz))
    return Entity().apply { addChild(model); setScale(spec.scale) }
}

private suspend fun glide(e: Entity, to: Vector3, ms: Int, arc: Float = 0f) {
    val from = e.pos()
    val steps = (ms / 16).coerceAtLeast(1)
    for (k in 1..steps) {
        val t = k / steps.toFloat()
        val s = t * t * (3 - 2 * t)
        e.at(Vector3(from.x + (to.x - from.x) * s, from.y + (to.y - from.y) * s + arc * sin(PI * t).toFloat(), from.z + (to.z - from.z) * s))
        delay(16)
    }
}

private suspend fun scaleAnim(e: Entity, from: Float, to: Float, ms: Int) {
    val steps = (ms / 16).coerceAtLeast(1)
    for (k in 1..steps) { e.setScale(from + (to - from) * k / steps); delay(16) }
}

/**
 * Problem 6.3 as a 3D diorama. The animals are real models that hop into the boat, ride across and hop out;
 * when one is left alone with its prey, it is eaten on the spot. Every trip is also drawn as a box in a state diagram,
 * dead ends turn red, and tapping an earlier box goes back to that moment.
 */
@Composable
fun RiverCrossingStage(onMenu: (() -> Unit)? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val root = remember { Entity() }
    val art = remember { listOf("wolf", "goat", "cabbage", "farmer", "boat").map { loadArt(context, it) } }
    val nodes = remember { mutableStateListOf(RiverNode(7, 0, -1, -1, null, false)) }
    var cur by remember { mutableStateOf(0) }
    var cargo by remember { mutableStateOf(-1) }      // animal chosen to ride along, -1 = none
    var msg by remember { mutableStateOf("Tap an animal to put it in the boat, then tap the boat.") }
    var fails by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var animJob by remember { mutableStateOf<Job?>(null) }

    fun stNow() = nodes[cur]
    fun bankOf(i: Int) = if ((stNow().left shr i) and 1 == 1) 0 else 1
    fun isDone() = stNow().bad != null || (stNow().left == 0 && stNow().farmer == 1)
    val failed = stNow().bad != null
    val solved = stNow().left == 0 && stNow().farmer == 1
    val trips = generateSequence(cur) { nodes[it].parent.takeIf { p -> p >= 0 } }.count() - 1
    val onPath = generateSequence(cur) { nodes[it].parent.takeIf { p -> p >= 0 } }.toSet()

    // ---- the 3D scene (local coordinates of `stage`: x right, y up, z toward the player) ----
    val stage = remember { Entity().apply { at(Vector3(0f, 1.40f, Z + 0.15f)); turn(TILT, 0f) } }
    val dock = listOf(-0.075f, 0.075f)
    fun slot(i: Int, bank: Int) = Vector3(if (bank == 0) -0.34f else 0.34f, 0.012f, -0.25f + i * 0.25f)
    fun boatSpot(side: Int) = Vector3(dock[side], 0.0f, 0f)
    fun cargoSpot(side: Int) = Vector3(dock[side] + 0.065f, 0.04f, 0f)

    val decor = remember {
        fun slab(w: Float, x: Float, y: Float, h: Float, d: Float, m: com.pico.spatial.core.ecs.resource.Material) =
            ModelEntity(MeshResource.createBox(Vector3(w, h, d), 0.004f), m).apply { at(Vector3(x, y, 0f)) }
        val sun = Entity().apply {
            components.set(DirectionalLightComponent(Color4(1f, 0.96f, 0.9f, 1f), 2200f, true))
            components[TransformComponent::class.java]?.setEulerAngles(EulerAngles(-50f, 20f, 0f))
        }
        listOf(
            slab(1.12f, 0f, -0.045f, 0.05f, 0.80f, woodMaterial()),
            slab(0.33f, -0.33f, -0.005f, 0.03f, 0.72f, pbr(0.32f, 0.58f, 0.27f, 0.95f)),
            slab(0.33f, 0.33f, -0.005f, 0.03f, 0.72f, pbr(0.32f, 0.58f, 0.27f, 0.95f)),
            slab(0.33f, 0f, -0.012f, 0.012f, 0.72f, pbr(0.16f, 0.45f, 0.78f, 0.15f, 0.2f)),
            sun,
        )
    }
    val waves = remember { List(6) { ModelEntity(MeshResource.createBox(Vector3(0.07f, 0.004f, 0.012f), 0.002f), pbr(0.75f, 0.9f, 1f, 0.2f)) } }
    val wolf = remember { loadModel(context, "wolf") }
    val goat = remember { loadModel(context, "goat") }
    val cabbageM = remember { loadModel(context, "cabbage") }
    val farmerM = remember { loadModel(context, "farmer") }
    val boatM = remember { loadModel(context, "boat").apply { turn(0f, 90f) } }
    val models = listOf(wolf, goat, cabbageM)
    // Containers move; the models inside turn to face where they are going.
    val animals = remember { List(3) { Entity().apply { addChild(models[it]); at(slot(it, 0)) } } }
    val boat = remember { Entity().apply { addChild(boatM); addChild(farmerM.apply { at(Vector3(-0.043f, 0.016f, 0f)); turn(0f, -90f) }); at(boatSpot(0)) } }

    fun face(i: Int, yaw: Float) { models[i].turn(0f, yaw) }
    fun snap() {
        val s = stNow()
        animals.forEachIndexed { i, e ->
            val bank = if ((s.left shr i) and 1 == 1) 0 else 1
            e.at(slot(i, bank)); e.setScale(1f); face(i, if (bank == 0) -90f else 90f)
        }
        boat.at(boatSpot(s.farmer)); farmerM.turn(0f, if (s.farmer == 0) -90f else 90f)
        // an eaten animal stays gone while its box is the current one
        if (s.bad != null) { val prey = if (s.bad.contains("goat ate")) 2 else 1; animals[prey].setScale(0.001f) }
    }

    // ---- invisible tap areas on top of each model ----
    val hits = remember { List(4) { Entity() } }
    remember { animals.forEachIndexed { i, e -> e.addChild(hits[i]) }; boat.addChild(hits[3]); 0 }

    // ---- logic ----
    fun gotoBoardPose(i: Int, boarded: Boolean) {
        animJob?.cancel()
        animJob = scope.launch {
            val s = stNow()
            if (boarded) { face(i, if (s.farmer == 0) -90f else 90f); glide(animals[i], cargoSpot(s.farmer), 420, 0.08f) }
            else glide(animals[i], slot(i, s.farmer), 420, 0.06f)
        }
    }

    fun tapAnimal(i: Int) {
        if (busy || isDone()) return
        if (bankOf(i) != stNow().farmer) { msg = "The farmer is on the other bank."; Sfx.wrong(); return }
        val previous = cargo
        if (previous >= 0 && previous != i) { gotoBoardPose(previous, false) }
        cargo = if (cargo == i) -1 else i
        Sfx.snap()
        if (cargo >= 0) { gotoBoardPose(i, true); msg = "${NAMES[i]} is in the boat. Tap the boat to row." }
        else { gotoBoardPose(i, false); msg = "The boat is empty." }
    }

    fun row() {
        if (busy || isDone()) return
        val old = nodes[cur]
        val c = cargo
        val newLeft = if (c >= 0) old.left xor (1 shl c) else old.left
        val nf = 1 - old.farmer
        val behind = if (old.farmer == 0) newLeft else newLeft.inv() and 7
        val bad = riverEaten(behind)
        val seen = nodes.any { it.left == newLeft && it.farmer == nf }
        nodes.add(RiverNode(newLeft, nf, cur, c, bad, seen))
        cur = nodes.lastIndex; cargo = -1
        busy = true
        animJob?.cancel()
        animJob = scope.launch {
            farmerM.turn(0f, if (nf == 1) -90f else 90f)
            if (c >= 0) face(c, if (nf == 1) -90f else 90f)
            val jobs = mutableListOf<Job>()
            jobs += launch { glide(boat, boatSpot(nf), 1300, 0.012f) }
            if (c >= 0) jobs += launch { glide(animals[c], cargoSpot(nf), 1300, 0.012f) }
            jobs.joinAll()
            if (c >= 0) { face(c, if (nf == 1) -90f else 90f); glide(animals[c], slot(c, nf), 450, 0.08f) }
            if (bad != null) {
                val prey = if (bad.contains("goat ate")) 2 else 1
                val pred = if (prey == 2) 1 else 0
                fails++
                msg = "$bad Tap an earlier box in the diagram to go back."
                val bank = if (nf == 1) 0 else 1   // the bank the farmer just left
                val preyPos = slot(prey, bank)
                face(pred, if (bank == 0) 0f else 180f)
                glide(animals[pred], Vector3(preyPos.x, 0.012f, preyPos.z - 0.09f), 500, 0.05f)
                repeat(3) { animals[pred].setScale(1.25f); delay(110); animals[pred].setScale(1f); delay(110) }
                Sfx.wrong()
                launch { shake(root, Vector3.ZERO) }
                scaleAnim(animals[prey], 1f, 0.001f, 350)
                glide(animals[pred], slot(pred, bank), 500, 0.04f)
                face(pred, if (bank == 0) -90f else 90f)
            } else if (newLeft == 0) {
                msg = "Everyone is across!"; Sfx.win()
                launch { confetti(root, Vector3(0f, 1.75f, Z + 0.25f)) }
                animals.forEachIndexed { i, e -> launch { delay(i * 160L); glide(e, e.pos(), 500, 0.1f) } }
            } else {
                msg = if (seen) "You have been in this situation before. Try another way." else "Crossed. The diagram got a new box."
                Sfx.snap()
            }
            busy = false
        }
    }

    fun goBack(k: Int) {
        if (k == cur || busy) return
        animJob?.cancel(); cur = k; cargo = -1; busy = false
        snap(); msg = "Back to this box. Try a different trip from here."; Sfx.snap()
    }

    fun reset() {
        animJob?.cancel(); nodes.clear(); nodes.add(RiverNode(7, 0, -1, -1, null, false)); cur = 0; cargo = -1; fails = 0; busy = false
        snap(); msg = "Tap an animal to put it in the boat, then tap the boat."; Sfx.snap()
    }

    // ---- flat panels ----
    (0..2).forEach { i -> hit(hits[i], 190, 190, if (i == 2) 0.04f else 0.07f) { Log.i(TAG, "tap ${NAMES[i]}"); tapAnimal(i) } }
    hit(hits[3], 330, 220, 0.05f) { Log.i(TAG, "tap boat"); row() }
    val statusE = remember { Entity().apply { at(Vector3(0f, 2.05f, Z)) } }
    val problemE = remember { Entity().apply { at(Vector3(-0.84f, 1.55f, Z + 0.05f)) } }
    val diagramE = remember { Entity().apply { at(Vector3(0.84f, 1.50f, Z + 0.05f)) } }
    val menuE = remember { Entity().apply { at(Vector3(-0.82f, 2.05f, Z + 0.05f)) } }
    val resetE = remember { Entity().apply { at(Vector3(0f, 1.30f, Z + 0.30f)) } }
    statusE.components.set(attachmentPanelComponent(size = panelSize(1000.dp, 84.dp)) {
        val bg = when { solved -> 0xE02E7D46; failed -> 0xE0A8452A; else -> 0xD01B2A44 }
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(42.dp)).background(Color(bg)), contentAlignment = Alignment.Center) {
            Text(if (solved) "Everyone crossed in $trips trips${if (trips == 7) ". The fewest possible!" else ". Can you do it in 7?"}" else msg, fontSize = 28.sp, maxLines = 1, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    })
    val ink = Color(0xFF1B2A44)
    problemE.components.set(attachmentPanelComponent(size = panelSize(500.dp, 640.dp)) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(Color(0xF0F6F1E6)).padding(26.dp)) {
            Text("Problem 6.3", fontSize = 42.sp, color = ink, fontWeight = FontWeight.Bold)
            Text("River crossing", fontSize = 30.sp, color = Color(0xFF7A5A2E))
            Spacer(Modifier.height(12.dp))
            Text("The farmer's boat carries him and one thing. Never leave the wolf with the goat, or the goat with the cabbage.", fontSize = 27.sp, color = ink)
            Spacer(Modifier.height(14.dp))
            Text("Draw a Diagram", fontSize = 34.sp, color = ink, fontWeight = FontWeight.Bold)
            Text("Every trip adds a box: who is on which bank. Red boxes are dead ends. Tap a box to go back and try another way.", fontSize = 26.sp, color = ink)
            if (fails >= 2 && !solved) { Spacer(Modifier.height(10.dp)); Text("Hint: start with the goat, and bring something back.", fontSize = 26.sp, color = Color(0xFF2E8BF0), fontWeight = FontWeight.Bold) }
        }
    })
    diagramE.components.set(attachmentPanelComponent(size = panelSize(640.dp, 980.dp)) {
        // Book style (Diagram 6.3): each box is a compact code like "fcgw|", joined top-to-bottom by green
        // arrows, a branch point splits into a V with the trip number on each arrow, dead ends turn red.
        // Fixed-height panel, no scroll in VR attachment panels: rowH must fit the worst case of 7 trips
        // (8 rows, depth 0..7) within this panel's height, or later boxes render below the visible area.
        val slots = riverTree(nodes)
        val density = androidx.compose.ui.platform.LocalDensity.current
        val rowH = 92.dp
        val boxW = 180.dp
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(Color(0xF0F6F1E6)).padding(18.dp)) {
            Text("Your diagram   (trips: $trips)", fontSize = 36.sp, color = ink, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxSize()) {
                val rowHpx = with(density) { rowH.toPx() }
                val boxWpx = with(density) { boxW.toPx() }
                val panelWpx = with(density) { 600.dp.toPx() }
                fun xOf(x: Float) = 30f + x * (panelWpx - 60f)
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    val arrowColor = androidx.compose.ui.graphics.Color(0xFF3E8E41)
                    slots.forEach { s ->
                        val node = nodes[s.node]
                        if (node.parent < 0) return@forEach
                        val p = slots.firstOrNull { it.node == node.parent } ?: return@forEach
                        val x0 = xOf(p.x); val y0 = p.depth * rowHpx + rowHpx * 0.82f
                        val x1 = xOf(s.x); val y1 = s.depth * rowHpx + rowHpx * 0.20f
                        val path = androidx.compose.ui.graphics.Path().apply { moveTo(x0, y0); lineTo(x1, y1) }
                        drawPath(path, arrowColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f))
                        val ah = androidx.compose.ui.graphics.Path().apply {
                            val ang = kotlin.math.atan2(y1 - y0, x1 - x0)
                            val hx = x1 - 16f * kotlin.math.cos(ang); val hy = y1 - 16f * kotlin.math.sin(ang)
                            moveTo(x1, y1)
                            lineTo(hx - 8f * kotlin.math.sin(ang), hy + 8f * kotlin.math.cos(ang))
                            lineTo(hx + 8f * kotlin.math.sin(ang), hy - 8f * kotlin.math.cos(ang))
                            close()
                        }
                        drawPath(ah, arrowColor)
                    }
                }
                slots.forEach { s ->
                    val node = nodes[s.node]
                    val trip = generateSequence(s.node) { nodes[it].parent.takeIf { p -> p >= 0 } }.count() - 1
                    if (trip >= 1) {
                        val p = slots.firstOrNull { it.node == node.parent }
                        if (p != null) {
                            val mx = (xOf(p.x) + xOf(s.x)) / 2f
                            val my = (p.depth * rowHpx * 0 + (p.depth + s.depth) / 2f * rowHpx)
                            Text(
                                "$trip", fontSize = 22.sp, color = Color(0xFF3E8E41), fontWeight = FontWeight.Bold,
                                modifier = Modifier.offset(
                                    x = with(density) { (mx - 8f).toDp() },
                                    y = with(density) { (my - 14f).toDp() },
                                ),
                            )
                        }
                    }
                    val border = when { s.node == cur -> Color(0xFF2E8BF0); solved && s.node in onPath -> Color(0xFF2E7D46); node.bad != null -> Color(0xFFA8452A); else -> Color(0xFFB8B2A5) }
                    val fill = when { node.bad != null -> Color(0xFFF7DCD6); solved && s.node in onPath -> Color(0xFFDCEEDC); else -> Color(0xFFFFFFFF) }
                    Box(
                        Modifier
                            .offset(
                                x = with(density) { (xOf(s.x) - boxWpx / 2f).toDp() },
                                y = with(density) { (s.depth * rowHpx + rowHpx * 0.20f).toDp() },
                            )
                            .width(boxW)
                            .clip(RoundedCornerShape(10.dp)).background(fill)
                            .border(if (s.node == cur) 4.dp else 2.dp, border, RoundedCornerShape(10.dp))
                            .clickable { goBack(s.node) }.padding(horizontal = 6.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row {
                                if (node.farmer == 0) Image(art[3], "Farmer", Modifier.size(22.dp))
                                (0..2).filter { (node.left shr it) and 1 == 1 }.forEach { Image(art[it], NAMES[it], Modifier.size(22.dp)) }
                            }
                            Text("|", fontSize = 22.sp, color = Color(0xFF7A5A2E), fontWeight = FontWeight.Bold)
                            Row {
                                (0..2).filter { (node.left shr it) and 1 == 0 }.forEach { Image(art[it], NAMES[it], Modifier.size(22.dp)) }
                                if (node.farmer == 1) Image(art[3], "Farmer", Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }
    })
    resetE.components.set(attachmentPanelComponent(size = panelSize(300.dp, 76.dp)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(38.dp)).background(Color(0xF02E8BF0)).clickable { reset() }, contentAlignment = Alignment.Center) {
            Text(if (solved || failed) "Play again" else "Start over", fontSize = 32.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }
    })
    if (onMenu != null) menuE.components.set(attachmentPanelComponent(size = panelSize(260.dp, 84.dp)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(42.dp)).background(Color(0xF07A5A2E)).clickable { onMenu() }, contentAlignment = Alignment.Center) {
            Text("Back", fontSize = 34.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }
    })

    // Water shimmer: small white strips drift across the river.
    LaunchedEffect(Unit) {
        var t = 0f
        while (true) {
            waves.forEachIndexed { k, w ->
                val x = -0.13f + ((t * 0.012f + k * 0.045f) % 0.26f)
                w.at(Vector3(x, 0.0f, -0.30f + k * 0.12f))
            }
            t += 1f; delay(50)
        }
    }

    // Debug only: `setprop debug.ctf.autoplay solve|wrong|dead`. Numbers 0..2 tap an animal, 9 taps the boat.
    LaunchedEffect(Unit) {
        val debuggable = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!debuggable) return@LaunchedEffect
        val mode = try { Runtime.getRuntime().exec(arrayOf("getprop", "debug.ctf.autoplay")).inputStream.bufferedReader().readText().trim() } catch (_: Throwable) { "" }
        val script = when (mode) {
            "solve" -> listOf(1, 9, 9, 0, 9, 1, 9, 2, 9, 9, 1, 9)
            "wrong" -> listOf(0, 9)
            "wrong2" -> listOf(1, 9, 9, 2, 9, 9, 1, 9, 9, 0, 9)   // goat across, back, cabbage across: goat+cabbage? no: leaves wolf+goat -> eaten
            else -> return@LaunchedEffect
        }
        delay(3500)
        for (a in script) { if (a == 9) row() else tapAnimal(a); delay(3200) }
    }

    SpatialView { content, _ ->
        decor.forEach { stage.addChild(it) }
        waves.forEach { stage.addChild(it) }
        animals.forEach { stage.addChild(it) }
        stage.addChild(boat)
        root.addChild(stage)
        listOf(statusE, problemE, diagramE, resetE).forEach { root.addChild(it) }
        if (onMenu != null) root.addChild(menuE)
        content.addEntity(root)
        snap()
        Log.i(TAG, "scene ready")
    }
}
