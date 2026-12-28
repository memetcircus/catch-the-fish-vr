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
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TAG = "CTF_RIVER"
private const val Z = -1.3f
private const val PZ = Z + 0.03f
private val NAMES = listOf("Wolf", "Goat", "Cabbage")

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

/** The first animal pair that would be eaten on a bank holding the given item bits (wolf 1, goat 2, cabbage 4). */
internal fun riverEaten(bank: Int): String? = when {
    bank and 3 == 3 -> "The wolf ate the goat!"
    bank and 6 == 6 -> "The goat ate the cabbage!"
    else -> null
}

private fun Entity.at(p: Vector3) { components[TransformComponent::class.java]?.setPosition(p) }

private fun loadArt(context: android.content.Context, name: String): ImageBitmap =
    BitmapFactory.decodeStream(context.assets.open("art/$name.png")).let { Bitmap.createScaledBitmap(it, 256, 256, true) }.asImageBitmap()

/**
 * Problem 6.3: take the wolf, the goat and the cabbage across the river. Every trip is drawn as a box in a state diagram,
 * dead ends turn red, and tapping an earlier box goes back to that moment, so the player learns to draw the diagram.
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
    var shown by remember { mutableStateOf(-1) }      // animal drawn in the boat (stays a moment after landing)
    var msg by remember { mutableStateOf("Tap an animal to put it in the boat, then tap the boat.") }
    var fails by remember { mutableStateOf(0) }

    fun stNow() = nodes[cur]
    fun bankOf(i: Int) = if ((stNow().left shr i) and 1 == 1) 0 else 1
    fun isDone() = stNow().bad != null || (stNow().left == 0 && stNow().farmer == 1)
    val failed = stNow().bad != null
    val solved = stNow().left == 0 && stNow().farmer == 1
    val trips = generateSequence(cur) { nodes[it].parent.takeIf { p -> p >= 0 } }.count() - 1
    val onPath = generateSequence(cur) { nodes[it].parent.takeIf { p -> p >= 0 } }.toSet()

    val boatX = listOf(-0.075f, 0.075f)
    fun target(i: Int): Vector3 =
        if (i == shown) Vector3(boatX[stNow().farmer], 1.50f, PZ + 0.04f)
        else Vector3(if (bankOf(i) == 0) -0.34f else 0.34f, 1.80f - i * 0.18f, PZ)

    val decor = remember {
        fun slab(w: Float, x: Float, r: Float, g: Float, b: Float) =
            ModelEntity(MeshResource.createBox(Vector3(w, 0.78f, 0.006f), 0.003f), pbr(r, g, b, 0.9f)).apply { at(Vector3(x, 1.55f, Z - 0.004f)) }
        val board = ModelEntity(MeshResource.createBox(Vector3(0.98f, 0.94f, 0.03f), 0.03f), woodMaterial()).apply { at(Vector3(0f, 1.52f, Z - 0.022f)) }
        val sun = Entity().apply {
            components.set(DirectionalLightComponent(Color4(1f, 0.96f, 0.9f, 1f), 1500f, true))
            components[TransformComponent::class.java]?.setEulerAngles(EulerAngles(-35f, 25f, 0f))
        }
        listOf(board, slab(0.36f, 0f, 0.20f, 0.45f, 0.75f), slab(0.30f, -0.33f, 0.30f, 0.52f, 0.25f), slab(0.30f, 0.33f, 0.30f, 0.52f, 0.25f), sun)
    }
    val items = remember { List(3) { Entity().apply { at(Vector3(-0.34f, 1.80f - it * 0.18f, PZ)) } } }
    val boat = remember { Entity().apply { at(Vector3(boatX[0], 1.27f, PZ + 0.02f)) } }
    val statusE = remember { Entity().apply { at(Vector3(0f, 2.05f, Z)) } }
    val problemE = remember { Entity().apply { at(Vector3(-0.84f, 1.55f, Z + 0.05f)) } }
    val diagramE = remember { Entity().apply { at(Vector3(0.98f, 1.50f, Z + 0.05f)) } }
    val menuE = remember { Entity().apply { at(Vector3(-0.82f, 2.05f, Z + 0.05f)) } }
    val resetE = remember { Entity().apply { at(Vector3(0f, 1.0f, PZ)) } }

    fun refresh() {
        items.forEachIndexed { i, e -> scope.launch { tweenTo(e, target(i), 450) } }
        scope.launch { tweenTo(boat, Vector3(boatX[nodes[cur].farmer], 1.27f, PZ + 0.02f), 520) }
    }

    fun reset() {
        nodes.clear(); nodes.add(RiverNode(7, 0, -1, -1, null, false)); cur = 0; cargo = -1; shown = -1; fails = 0
        msg = "Tap an animal to put it in the boat, then tap the boat."; Sfx.snap(); refresh()
    }

    fun tapAnimal(i: Int) {
        if (isDone()) return
        if (bankOf(i) != stNow().farmer) { msg = "The farmer is on the other bank."; Sfx.wrong(); return }
        cargo = if (cargo == i) -1 else i; shown = cargo; Sfx.snap()
        msg = if (cargo >= 0) "${NAMES[cargo]} is in the boat. Tap the boat to row." else "The boat is empty."
        refresh()
    }

    fun row() {
        if (isDone()) return
        val old = nodes[cur]
        val c = cargo
        val newLeft = if (c >= 0) old.left xor (1 shl c) else old.left
        val nf = 1 - old.farmer
        val behind = if (old.farmer == 0) newLeft else newLeft.inv() and 7     // animals left without the farmer
        val bad = riverEaten(behind)
        val seen = nodes.any { it.left == newLeft && it.farmer == nf }
        nodes.add(RiverNode(newLeft, nf, cur, c, bad, seen))
        cur = nodes.lastIndex; cargo = -1
        refresh()
        scope.launch { delay(800); shown = -1; refresh() }
        if (bad != null) { fails++; msg = "$bad Tap an earlier box in the diagram to go back." ; Sfx.wrong(); scope.launch { shake(root, Vector3.ZERO) } }
        else if (newLeft == 0) { msg = "Everyone is across!"; Sfx.win(); scope.launch { confetti(root, Vector3(0f, 1.85f, Z + 0.12f)) } }
        else { msg = if (seen) "You have been in this situation before. Try another way." else "Crossed. The diagram got a new box."; Sfx.snap() }
    }

    fun goBack(k: Int) {
        if (k == cur) return
        cur = k; cargo = -1; shown = -1; msg = "Back to this box. Try a different trip from here."; Sfx.snap(); refresh()
    }

    // ---- panels ----
    items.forEachIndexed { i, e ->
        e.components.set(attachmentPanelComponent(size = panelSize(170.dp, 190.dp)) {
            Column(
                Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(if (cargo == i) Color(0xB02E8BF0) else Color(0x00000000))
                    .clickable { Log.i(TAG, "tap ${NAMES[i]}"); tapAnimal(i) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(art[i], NAMES[i], Modifier.size(150.dp))
                Text(NAMES[i], fontSize = 26.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
        })
    }
    boat.components.set(attachmentPanelComponent(size = panelSize(260.dp, 230.dp)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).clickable { Log.i(TAG, "tap boat"); row() }, contentAlignment = Alignment.BottomCenter) {
            Image(art[4], "Boat", Modifier.size(210.dp).offset(y = 6.dp))
            Image(art[3], "Farmer", Modifier.size(130.dp).align(Alignment.TopCenter).offset(y = 0.dp))
        }
    })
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
    diagramE.components.set(attachmentPanelComponent(size = panelSize(740.dp, 980.dp)) {
        val rows = riverLayout(nodes).let { if (it.size > 13) it.takeLast(13) else it }
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(Color(0xF0F6F1E6)).padding(18.dp)) {
            Text("Your diagram   (trips: $trips)", fontSize = 40.sp, color = ink, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            rows.forEach { (n, level) ->
                val node = nodes[n]
                Row(Modifier.padding(start = (level * 20).dp, top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when { node.parent < 0 -> "Start"; node.cargo >= 0 -> "+ ${NAMES[node.cargo]}"; else -> "alone" },
                        fontSize = 28.sp, color = Color(0xFF7A5A2E), modifier = Modifier.width(130.dp),
                    )
                    val border = when { n == cur -> Color(0xFF2E8BF0); solved && n in onPath -> Color(0xFF2E7D46); node.bad != null -> Color(0xFFA8452A); else -> Color(0xFFB8B2A5) }
                    val fill = when { node.bad != null -> Color(0x33A8452A); solved && n in onPath -> Color(0x332E7D46); else -> Color(0xFFFFFFFF) }
                    Row(
                        Modifier.clip(RoundedCornerShape(12.dp)).background(fill).border(if (n == cur) 4.dp else 2.dp, border, RoundedCornerShape(12.dp))
                            .clickable { goBack(n) }.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(Modifier.width(208.dp)) {
                            if (node.farmer == 0) Image(art[3], "Farmer", Modifier.size(52.dp))
                            (0..2).filter { (node.left shr it) and 1 == 1 }.forEach { Image(art[it], NAMES[it], Modifier.size(52.dp)) }
                        }
                        Text("~", fontSize = 36.sp, color = Color(0xFF2E8BF0), fontWeight = FontWeight.Bold)
                        Row(Modifier.width(208.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
                            (0..2).filter { (node.left shr it) and 1 == 0 }.forEach { Image(art[it], NAMES[it], Modifier.size(52.dp)) }
                            if (node.farmer == 1) Image(art[3], "Farmer", Modifier.size(52.dp))
                        }
                    }
                    if (node.bad != null) Text(" X", fontSize = 40.sp, color = Color(0xFFA8452A), fontWeight = FontWeight.Bold)
                    else if (node.seen) Text(" again", fontSize = 26.sp, color = Color(0xFFF2A93B), fontWeight = FontWeight.Bold)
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

    // Debug only: `setprop debug.ctf.autoplay solve|wrong`. Numbers 0..2 tap an animal, 9 taps the boat.
    LaunchedEffect(Unit) {
        val debuggable = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!debuggable) return@LaunchedEffect
        val mode = try { Runtime.getRuntime().exec(arrayOf("getprop", "debug.ctf.autoplay")).inputStream.bufferedReader().readText().trim() } catch (_: Throwable) { "" }
        val script = when (mode) {
            "solve" -> listOf(1, 9, 9, 0, 9, 1, 9, 2, 9, 9, 1, 9)
            "wrong" -> listOf(0, 9)
            "dead" -> listOf(1, 9, 9, 0, 9, 9, 0, 9)   // goat across, back, wolf across, back, then wolf alone again: shows a branch
            else -> return@LaunchedEffect
        }
        delay(3000)
        for (a in script) { if (a == 9) row() else tapAnimal(a); delay(1400) }
    }

    SpatialView { content, _ ->
        decor.forEach { root.addChild(it) }
        items.forEach { root.addChild(it) }
        listOf(boat, statusE, problemE, diagramE, resetE).forEach { root.addChild(it) }
        if (onMenu != null) root.addChild(menuE)
        content.addEntity(root)
        refresh()
        Log.i(TAG, "scene ready")
    }
}
