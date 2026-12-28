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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.HoverEffectComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TAG = "CTF_GARDEN"
private const val Z = -1.3f
private const val N = 5            // 5 x 5 grid of planting spots
private const val GAP = 0.14f
private const val X0 = -0.28f
private const val Y0 = 1.30f
private const val SEEDS = 5
private const val TREE_Z = Z + 0.016f
private const val TRAY_Y = 1.10f
private const val SNAP = 0.07f
private const val R = 0.04f

private fun spot(col: Int, row: Int) = Vector3(X0 + col * GAP, Y0 + row * GAP, TREE_Z)
private val TRAY = List(SEEDS) { Vector3(-0.28f + it * 0.14f, TRAY_Y, TREE_Z) }

private fun Entity.tfm() = components[TransformComponent::class.java]
private fun Entity.put(p: Vector3) { tfm()?.setPosition(p) }

private fun disc(radius: Float, h: Float, m: com.pico.spatial.core.ecs.resource.Material) =
    ModelEntity(MeshResource.createCylinder(h, radius), m).apply { tfm()?.setEulerAngles(EulerAngles(90f, 0f, 0f)) }

/** Distinct straight lines that pass through three or more of the given grid points. Each line is a sorted list of tree indexes. */
internal fun gardenRows(pts: List<Pair<Int, Int>>): List<List<Int>> {
    val rows = mutableSetOf<List<Int>>()
    for (i in pts.indices) for (j in i + 1 until pts.size) {
        val (x1, y1) = pts[i]; val (x2, y2) = pts[j]
        val on = pts.indices.filter { k ->
            val (x, y) = pts[k]
            (x2 - x1) * (y - y1) - (y2 - y1) * (x - x1) == 0
        }
        if (on.size >= 3) rows.add(on.sorted())
    }
    return rows.toList()
}

/** Problem 5.1: plant five seedlings so that they form two straight rows of three. */
@Composable
fun GardenRowsStage(onMenu: (() -> Unit)? = null) {
    val context = LocalContext.current
    val converter = LocalPhysicalLengthConverter.current
    fun pxToM(px: Float): Float = converter.dpToLength((px / converter.density).dp, LengthUnit.Meters)
    val scope = rememberCoroutineScope()
    val root = remember { Entity() }
    var status by remember { mutableStateOf("Plant 5 seedlings in 2 straight rows of 3") }
    var solved by remember { mutableStateOf(false) }
    var attempts by remember { mutableStateOf(0) }
    var showReplay by remember { mutableStateOf(false) }
    var testJob by remember { mutableStateOf<Job?>(null) }
    val spotOf = remember { IntArray(SEEDS) { -1 } }        // seed -> grid index (row * N + col)
    val raw = remember { TRAY.toMutableList() }

    val decor = remember {
        val board = ModelEntity(MeshResource.createBox(Vector3(0.98f, 0.94f, 0.03f), 0.03f), woodMaterial()).apply {
            put(Vector3(0f, 1.52f, Z - 0.022f))
        }
        val grass = ModelEntity(MeshResource.createBox(Vector3(0.80f, 0.68f, 0.006f), 0.003f), pbr(0.28f, 0.50f, 0.24f, 0.95f)).apply {
            put(Vector3(0f, 1.58f, Z - 0.004f))
        }
        val shelf = ModelEntity(MeshResource.createBox(Vector3(0.94f, 0.02f, 0.07f), 0.008f), woodMaterial(0.8f)).apply {
            put(Vector3(0f, TRAY_Y - R - 0.012f, Z + 0.025f))
        }
        val sun = Entity().apply {
            components.set(DirectionalLightComponent(Color4(1f, 0.96f, 0.9f, 1f), 1500f, true))
            tfm()?.setEulerAngles(EulerAngles(-35f, 25f, 0f))
        }
        val dots = (0 until N * N).map { g ->
            disc(0.012f, 0.004f, pbr(0.16f, 0.30f, 0.14f, 0.9f)).apply { put(spot(g % N, g / N).let { Vector3(it.x, it.y, Z + 0.002f) }) }
        }
        listOf(board, grass, shelf, sun) + dots
    }
    val rods = remember {
        List(2) {
            ModelEntity(MeshResource.createCylinder(1f, 0.008f), pbr(0.95f, 0.80f, 0.35f, 0.3f, 0.6f)).apply { put(Vector3(0f, -10f, 0f)) }
        }
    }
    fun showRows(rows: List<List<Int>>) {
        rods.forEachIndexed { r, rod ->
            val line = rows.getOrNull(r)
            if (line == null) { rod.put(Vector3(0f, -10f, 0f)); return@forEachIndexed }
            val pts = line.map { spot(spotOf[it] % N, spotOf[it] / N) }
            val a = pts.minByOrNull { it.x * 1000 + it.y }!!; val b = pts.maxByOrNull { it.x * 1000 + it.y }!!
            val dx = b.x - a.x; val dy = b.y - a.y
            val len = kotlin.math.sqrt(dx * dx + dy * dy) + 0.10f
            val angle = Math.toDegrees(kotlin.math.atan2(dy, dx).toDouble()).toFloat() - 90f
            rod.put(Vector3((a.x + b.x) / 2, (a.y + b.y) / 2, Z + 0.006f))
            rod.tfm()?.setEulerAngles(EulerAngles(0f, 0f, angle))
            rod.tfm()?.setScaleVector(Vector3(1f, len, 1f))
        }
    }

    val seeds = remember {
        List(SEEDS) { i ->
            Entity().apply {
                addChild(disc(R, 0.016f, pbr(0.45f, 0.30f, 0.15f, 0.8f)))
                addChild(disc(R * 0.82f, 0.018f, pbr(0.25f, 0.65f, 0.28f, 0.7f)))
                addChild(disc(R * 0.38f, 0.020f, pbr(0.55f, 0.85f, 0.45f, 0.6f)))
                components.set(InteractableComponent())
                components.set(HoverEffectComponent())
                components.set(CollisionComponent(
                    collisionShape = listOf(ShapeResource.createBox(Vector3(0.10f, 0.10f, 0.04f))),
                    physicsMaterial = PhysicsMaterialResource(),
                ))
                put(TRAY[i])
            }
        }
    }

    val ink = Color(0xFF1B2A44)
    val bold = FontWeight.Bold
    val statusEntity = remember { Entity().apply { put(Vector3(0f, 2.05f, Z)) } }
    statusEntity.components.set(attachmentPanelComponent(size = panelSize(900.dp, 84.dp)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(42.dp)).background(Color(if (solved) 0xE02E7D46 else 0xD01B2A44)), contentAlignment = Alignment.Center) {
            Text(status, fontSize = 30.sp, maxLines = 1, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    })
    val problemEntity = remember { Entity().apply { put(Vector3(-0.82f, 1.55f, Z + 0.05f)) } }
    problemEntity.components.set(attachmentPanelComponent(size = panelSize(500.dp, 600.dp)) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(Color(0xF0F6F1E6)).padding(26.dp)) {
            Text("Problem 5.1", fontSize = 42.sp, color = ink, fontWeight = bold)
            Text("Seedlings", fontSize = 30.sp, color = Color(0xFF7A5A2E))
            Spacer(Modifier.height(14.dp))
            Text("Data", fontSize = 30.sp, color = ink, fontWeight = bold)
            Text("Five tree seedlings.", fontSize = 30.sp, color = ink)
            Spacer(Modifier.height(10.dp))
            Text("Unknown", fontSize = 30.sp, color = ink, fontWeight = bold)
            Text("Where to plant them.", fontSize = 30.sp, color = ink)
            Spacer(Modifier.height(10.dp))
            Text("Condition", fontSize = 30.sp, color = ink, fontWeight = bold)
            Text("Two straight rows, three trees in each row.", fontSize = 30.sp, color = ink)
        }
    })
    val noteEntity = remember { Entity().apply { put(Vector3(0.82f, 1.55f, Z + 0.05f)) } }
    noteEntity.components.set(attachmentPanelComponent(size = panelSize(500.dp, 600.dp)) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(Color(0xF0F6F1E6)).padding(26.dp)) {
            Text("Draw a Picture", fontSize = 40.sp, color = ink, fontWeight = bold)
            Spacer(Modifier.height(10.dp))
            Text("Do not imagine it. Put the trees down and look at the picture.", fontSize = 28.sp, color = ink)
            Spacer(Modifier.height(14.dp))
            Text(if (attempts == 0) "Tries: none yet" else "Tries: $attempts", fontSize = 28.sp, color = Color(0xFF7A5A2E), fontWeight = bold)
            if (attempts >= 2 && !solved) {
                Spacer(Modifier.height(10.dp))
                Text("Hint: can one tree stand in both rows?", fontSize = 28.sp, color = Color(0xFF2E8BF0), fontWeight = bold)
            }
        }
    })
    val menuEntity = remember { Entity().apply { put(Vector3(-0.82f, 2.05f, Z + 0.05f)) } }
    if (onMenu != null) menuEntity.components.set(attachmentPanelComponent(size = panelSize(260.dp, 84.dp)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(42.dp)).background(Color(0xF07A5A2E)).clickable { Log.i(TAG, "menu pressed"); onMenu() }, contentAlignment = Alignment.Center) {
            Text("Back", fontSize = 34.sp, color = Color.White, fontWeight = bold)
        }
    })
    val replayHome = Vector3(0f, TRAY_Y, TREE_Z + 0.02f)
    val replayEntity = remember { Entity().apply { put(Vector3(0f, -10f, 0f)) } }
    fun resetBoard() {
        showReplay = false; solved = false; attempts = 0
        replayEntity.put(Vector3(0f, -10f, 0f))
        testJob?.cancel()
        for (c in 0 until SEEDS) { spotOf[c] = -1; raw[c] = TRAY[c]; scope.launch { delay(c * 60L); tweenTo(seeds[c], TRAY[c], 380) } }
        showRows(emptyList())
        status = "Plant 5 seedlings in 2 straight rows of 3"
        Sfx.snap()
    }
    replayEntity.components.set(attachmentPanelComponent(size = panelSize(300.dp, 76.dp)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(38.dp)).background(Color(0xF02E8BF0)).clickable { resetBoard() }, contentAlignment = Alignment.Center) {
            Text("Play again", fontSize = 32.sp, color = Color.White, fontWeight = bold)
        }
    })
    LaunchedEffect(showReplay) { if (showReplay) replayEntity.put(replayHome) }

    fun evaluate(changed: Int) {
        val placed = (0 until SEEDS).filter { spotOf[it] >= 0 }
        val pts = placed.map { spotOf[it] % N to spotOf[it] / N }
        // gardenRows indexes into `placed`; map back to seed indexes for drawing.
        val rowsLocal = gardenRows(pts)
        val rows = rowsLocal.map { r -> r.map { placed[it] } }
        val full = placed.size == SEEDS
        solved = full && rows.size >= 2
        testJob?.cancel()
        if (spotOf[changed] >= 0) { Sfx.snap(); scope.launch { pop(seeds[changed]) } }
        showRows(if (rows.size >= 1 && (full || rows.isNotEmpty())) rows.take(2) else emptyList())
        status = when {
            solved -> "Solved in ${attempts + 1} ${if (attempts == 0) "try" else "tries"}! One tree sits in both rows."
            rows.size == 1 && full -> "Only one row. Move trees so a second row of three appears."
            rows.size == 1 -> "A row of three! Now make a second one."
            else -> "Plant 5 seedlings in 2 straight rows of 3 (${placed.size}/5 planted)"
        }
        if (solved) {
            Sfx.win()
            scope.launch { confetti(root, Vector3(0f, 1.85f, Z + 0.12f)) }
            seeds.forEachIndexed { i, e -> scope.launch { delay(i * 70L); pop(e) } }
            scope.launch { delay(1800); showReplay = true }
        } else if (full) {
            testJob = scope.launch {
                delay(700)
                if ((0 until SEEDS).all { spotOf[it] >= 0 } && !solved) { attempts++; Sfx.wrong(); shake(root, Vector3.ZERO) }
            }
        }
        Log.i(TAG, "evaluate spots=${spotOf.toList()} rows=${rows.size} solved=$solved")
    }

    // Debug only: `setprop debug.ctf.autoplay solve|wrong` plants the seedlings automatically.
    LaunchedEffect(Unit) {
        val debuggable = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!debuggable) return@LaunchedEffect
        val mode = try { Runtime.getRuntime().exec(arrayOf("getprop", "debug.ctf.autoplay")).inputStream.bufferedReader().readText().trim() } catch (_: Throwable) { "" }
        if (mode.isEmpty() || mode == "menu") return@LaunchedEffect
        val plan = if (mode == "solve") listOf(0 to 0, 1 to 1, 2 to 2, 0 to 2, 2 to 0) else listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0, 4 to 0)
        delay(3000)
        plan.forEachIndexed { c, (col, row) ->
            spotOf[c] = row * N + col; raw[c] = spot(col, row); seeds[c].put(raw[c]); evaluate(c); delay(300)
        }
    }

    fun drop(idx: Int) {
        if (idx < 0) return
        seeds[idx].setScale(1f)
        if (spotOf[idx] >= 0) raw[idx] = spot(spotOf[idx] % N, spotOf[idx] / N)
        else { raw[idx] = TRAY[idx]; scope.launch { tweenTo(seeds[idx], TRAY[idx]) } }
    }

    SpatialView(
        modifier = Modifier.pointerInput(Unit) {
            detectSpatialDragGesture(
                context, TargetEntity.any(),
                onDragStart = { _, v -> val i = seeds.indexOf(v.targetEntity); if (i >= 0 && !solved) seeds[i].setScale(1.08f) },
                onDragEnd = { v -> drop(seeds.indexOf(v.targetEntity)) },
                onDragCancel = { v -> drop(seeds.indexOf(v.targetEntity)) },
            ) { v ->
                val idx = seeds.indexOf(v.targetEntity)
                if (idx >= 0 && !solved) {
                    val d = v.dragAmount
                    val p = raw[idx]
                    raw[idx] = Vector3(p.x + pxToM(d.x), p.y - pxToM(d.y), TREE_Z)
                    var np = Vector3(raw[idx].x, raw[idx].y, TREE_Z + 0.02f)
                    val free = (0 until N * N).filter { g -> (0 until SEEDS).none { c -> c != idx && spotOf[c] == g } }
                    val near = free.minByOrNull { Vector3.distance(raw[idx], spot(it % N, it / N)) }
                    val ns = if (near != null && Vector3.distance(raw[idx], spot(near % N, near / N)) < SNAP) near else -1
                    if (ns >= 0) np = spot(ns % N, ns / N)
                    seeds[idx].put(np)
                    if (spotOf[idx] != ns) { spotOf[idx] = ns; evaluate(idx) }
                }
            }
        },
    ) { content, _ ->
        decor.forEach { root.addChild(it) }
        rods.forEach { root.addChild(it) }
        seeds.forEach { root.addChild(it) }
        root.addChild(statusEntity); root.addChild(problemEntity); root.addChild(noteEntity); root.addChild(replayEntity)
        if (onMenu != null) root.addChild(menuEntity)
        content.addEntity(root)
        Log.i(TAG, "scene ready")
    }
}
