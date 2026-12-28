package com.akifacar.catchthefish.game

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
private val COLORS = listOf(0xFF6B7280, 0xFFB08A5B, 0xFF3E8E48)
private const val BOAT = 2   // location value meaning "on the boat"

private fun Entity.put(p: Vector3) { components[TransformComponent::class.java]?.setPosition(p) }

/** Problem 6.3: take the wolf, the goat and the cabbage across the river, one at a time, without anything being eaten. */
@Composable
fun RiverCrossingStage(onMenu: (() -> Unit)? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val root = remember { Entity() }
    // loc[i]: 0 left bank, 1 right bank, BOAT. farmer: 0 left, 1 right.
    val loc = remember { intArrayOf(0, 0, 0) }
    var farmer by remember { mutableStateOf(0) }
    var moves by remember { mutableStateOf(0) }
    var status by remember { mutableStateOf("Get everyone to the right bank. The boat carries one.") }
    var failed by remember { mutableStateOf(false) }
    var won by remember { mutableStateOf(false) }
    var fails by remember { mutableStateOf(0) }
    var tick by remember { mutableStateOf(0) }   // bumps to refresh panels

    val refreshKey = tick   // read so panels rebuild after every move
    fun bankOf(i: Int) = if (loc[i] == BOAT) farmer else loc[i]
    fun onBoat(): Int = (0..2).firstOrNull { loc[it] == BOAT } ?: -1

    val boatX = listOf(-0.06f, 0.06f)
    fun target(i: Int): Vector3 {
        if (loc[i] == BOAT) return Vector3(boatX[farmer], 1.45f, PZ + 0.02f)
        val x = if (loc[i] == 0) -0.34f else 0.34f
        return Vector3(x, 1.80f - i * 0.15f, PZ)
    }

    val decor = remember {
        val board = ModelEntity(MeshResource.createBox(Vector3(0.98f, 0.94f, 0.03f), 0.03f), woodMaterial()).apply { put(Vector3(0f, 1.52f, Z - 0.022f)) }
        val river = ModelEntity(MeshResource.createBox(Vector3(0.36f, 0.78f, 0.006f), 0.003f), pbr(0.20f, 0.45f, 0.75f, 0.4f)).apply { put(Vector3(0f, 1.55f, Z - 0.004f)) }
        val left = ModelEntity(MeshResource.createBox(Vector3(0.30f, 0.78f, 0.006f), 0.003f), pbr(0.30f, 0.52f, 0.25f, 0.95f)).apply { put(Vector3(-0.33f, 1.55f, Z - 0.004f)) }
        val right = ModelEntity(MeshResource.createBox(Vector3(0.30f, 0.78f, 0.006f), 0.003f), pbr(0.30f, 0.52f, 0.25f, 0.95f)).apply { put(Vector3(0.33f, 1.55f, Z - 0.004f)) }
        val sun = Entity().apply {
            components.set(DirectionalLightComponent(Color4(1f, 0.96f, 0.9f, 1f), 1500f, true))
            components[TransformComponent::class.java]?.setEulerAngles(EulerAngles(-35f, 25f, 0f))
        }
        listOf(board, river, left, right, sun)
    }

    val items = remember { List(3) { Entity().apply { put(Vector3(-0.34f, 1.80f - it * 0.15f, PZ)) } } }
    val boat = remember { Entity().apply { put(Vector3(boatX[0], 1.30f, PZ + 0.01f)) } }
    val statusEntity = remember { Entity().apply { put(Vector3(0f, 2.05f, Z)) } }
    val problemEntity = remember { Entity().apply { put(Vector3(-0.82f, 1.55f, Z + 0.05f)) } }
    val noteEntity = remember { Entity().apply { put(Vector3(0.82f, 1.55f, Z + 0.05f)) } }
    val menuEntity = remember { Entity().apply { put(Vector3(-0.82f, 2.05f, Z + 0.05f)) } }
    val resetEntity = remember { Entity().apply { put(Vector3(0f, 1.02f, PZ)) } }

    fun refresh() {
        tick++
        items.forEachIndexed { i, e -> scope.launch { tweenTo(e, target(i), 420) } }
        scope.launch { tweenTo(boat, Vector3(boatX[farmer], 1.30f, PZ + 0.01f), 520) }
    }

    fun reset() {
        for (i in 0..2) loc[i] = 0
        farmer = 0; moves = 0; failed = false; won = false
        status = "Get everyone to the right bank. The boat carries one."
        Sfx.snap(); refresh()
    }

    fun tapItem(i: Int) {
        if (failed || won) return
        if (loc[i] == BOAT) {
            loc[i] = farmer; Sfx.snap()
            status = if ((0..2).all { bankOf(it) == 1 }) "" else "Unloaded the ${NAMES[i].lowercase()}."
        } else if (bankOf(i) == farmer) {
            if (onBoat() >= 0) { status = "The boat carries only one at a time."; Sfx.wrong(); return }
            loc[i] = BOAT; Sfx.snap(); status = "${NAMES[i]} is in the boat. Tap the boat to row."
        } else { status = "The farmer is on the other bank."; Sfx.wrong(); return }
        if ((0..2).all { bankOf(it) == 1 } && onBoat() < 0) {
            won = true
            status = "Everyone crossed in $moves ${if (moves == 1) "trip" else "trips"}! ${if (moves == 7) "That is the fewest possible." else "Can you do it in 7?"}"
            Sfx.win(); scope.launch { confetti(root, Vector3(0f, 1.85f, Z + 0.12f)) }
        }
        refresh()
    }

    fun row() {
        if (failed || won) return
        val left = farmer
        farmer = 1 - farmer; moves++
        val here = (0..2).filter { loc[it] == left }
        val eaten = when {
            1 in here && 0 in here -> "The wolf ate the goat!"
            1 in here && 2 in here -> "The goat ate the cabbage!"
            else -> null
        }
        refresh()
        if (eaten != null) {
            failed = true; fails++; status = "$eaten Start over and think again."
            Sfx.wrong(); scope.launch { shake(root, Vector3.ZERO) }
        } else { status = "Crossed. Trips: $moves."; Sfx.snap() }
    }

    items.forEachIndexed { i, e ->
        e.components.set(attachmentPanelComponent(size = panelSize(190.dp, 76.dp)) {
            val inBoat = loc[i] == BOAT
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(38.dp)).background(Color(COLORS[i]))
                    .clickable { Log.i(TAG, "tap ${NAMES[i]}"); tapItem(i) },
                contentAlignment = Alignment.Center,
            ) { Text(NAMES[i] + if (inBoat && tick >= 0) " *" else "", fontSize = 32.sp, color = Color.White, fontWeight = FontWeight.Bold) }
        })
    }
    boat.components.set(attachmentPanelComponent(size = panelSize(200.dp, 84.dp)) {
        Box(
            Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(Color(0xFF7A5A2E))
                .clickable { Log.i(TAG, "tap boat"); row() },
            contentAlignment = Alignment.Center,
        ) { Text(if (farmer == 0) "Row >>" else "<< Row", fontSize = 30.sp, color = Color.White, fontWeight = FontWeight.Bold) }
    })
    statusEntity.components.set(attachmentPanelComponent(size = panelSize(1000.dp, 84.dp)) {
        val bg = when { won -> 0xE02E7D46; failed -> 0xE0A8452A; else -> 0xD01B2A44 }
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(42.dp)).background(Color(bg)), contentAlignment = Alignment.Center) {
            Text(status, fontSize = 28.sp, maxLines = 1, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    })
    val ink = Color(0xFF1B2A44)
    problemEntity.components.set(attachmentPanelComponent(size = panelSize(500.dp, 600.dp)) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(Color(0xF0F6F1E6)).padding(26.dp)) {
            Text("Problem 6.3", fontSize = 42.sp, color = ink, fontWeight = FontWeight.Bold)
            Text("River crossing", fontSize = 30.sp, color = Color(0xFF7A5A2E))
            Spacer(Modifier.height(14.dp))
            Text("Data", fontSize = 30.sp, color = ink, fontWeight = FontWeight.Bold)
            Text("Farmer, wolf, goat, cabbage. A small boat.", fontSize = 28.sp, color = ink)
            Spacer(Modifier.height(10.dp))
            Text("Condition", fontSize = 30.sp, color = ink, fontWeight = FontWeight.Bold)
            Text("The boat carries the farmer and one thing. Never leave wolf with goat, or goat with cabbage.", fontSize = 28.sp, color = ink)
        }
    })
    noteEntity.components.set(attachmentPanelComponent(size = panelSize(500.dp, 600.dp)) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(Color(0xF0F6F1E6)).padding(26.dp)) {
            Text("Draw a Diagram", fontSize = 40.sp, color = ink, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text("Track who stands on which bank after every trip.", fontSize = 28.sp, color = ink)
            Spacer(Modifier.height(14.dp))
            Text("Trips: $moves", fontSize = 30.sp, color = Color(0xFF7A5A2E), fontWeight = FontWeight.Bold)
            Text("Left bank: " + ((0..2).filter { bankOf(it) == 0 }.joinToString { NAMES[it] }.ifEmpty { "-" }) + if (farmer == 0) " + Farmer" else "", fontSize = 26.sp, color = ink)
            Text("Right bank: " + ((0..2).filter { bankOf(it) == 1 }.joinToString { NAMES[it] }.ifEmpty { "-" }) + if (farmer == 1) " + Farmer" else "", fontSize = 26.sp, color = ink)
            if (fails >= 2 && !won) {
                Spacer(Modifier.height(10.dp))
                Text("Hint: the goat is the problem. Start with it, and bring something back.", fontSize = 26.sp, color = Color(0xFF2E8BF0), fontWeight = FontWeight.Bold)
            }
        }
    })
    resetEntity.components.set(attachmentPanelComponent(size = panelSize(300.dp, 76.dp)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(38.dp)).background(Color(0xF02E8BF0)).clickable { reset() }, contentAlignment = Alignment.Center) {
            Text(if (won || failed) "Play again" else "Start over", fontSize = 32.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }
    })
    if (onMenu != null) menuEntity.components.set(attachmentPanelComponent(size = panelSize(260.dp, 84.dp)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(42.dp)).background(Color(0xF07A5A2E)).clickable { onMenu() }, contentAlignment = Alignment.Center) {
            Text("Back", fontSize = 34.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }
    })

    // Debug only: `setprop debug.ctf.autoplay solve|wrong` taps through a script. Item taps are 0,1,2; 9 rows the boat.
    LaunchedEffect(Unit) {
        val debuggable = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!debuggable) return@LaunchedEffect
        val mode = try { Runtime.getRuntime().exec(arrayOf("getprop", "debug.ctf.autoplay")).inputStream.bufferedReader().readText().trim() } catch (_: Throwable) { "" }
        val script = when (mode) {
            "solve" -> listOf(1, 9, 1, 9, 0, 9, 0, 1, 9, 1, 2, 9, 2, 9, 1, 9, 1)
            "wrong" -> listOf(0, 9)
            else -> return@LaunchedEffect
        }
        delay(3000)
        for (a in script) { if (a == 9) row() else tapItem(a); delay(1100) }
    }

    SpatialView { content, _ ->
        decor.forEach { root.addChild(it) }
        items.forEach { root.addChild(it) }
        listOf(boat, statusEntity, problemEntity, noteEntity, resetEntity).forEach { root.addChild(it) }
        if (onMenu != null) root.addChild(menuEntity)
        content.addEntity(root)
        Log.i(TAG, "scene ready")
    }
}
