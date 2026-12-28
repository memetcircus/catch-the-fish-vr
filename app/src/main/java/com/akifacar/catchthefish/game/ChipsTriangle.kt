package com.akifacar.catchthefish.game

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.HoverEffectComponent
import com.pico.spatial.core.ecs.LoadType
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.Material
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.platform.HandController
import com.pico.spatial.ui.platform.HandControllerHapticType
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalHandControllerHaptic
import androidx.compose.foundation.clickable
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter

private const val TAG = "CTF_GAME"

/**
 * Level data for "Guess and Test": place chips 1..6 on the six circles of a triangle
 * so that the numbers on every side add up to [target].
 * Slots 0..2 are the corners (top, bottom-left, bottom-right); 3..5 are the side middles
 * (left, bottom, right). Each side lists its three slot indices.
 */
data class ChipsTriangleLevel(
    val chips: List<Int> = listOf(1, 2, 3, 4, 5, 6),
    val target: Int = 10,
    val sides: List<List<Int>> = listOf(listOf(0, 3, 1), listOf(1, 4, 2), listOf(2, 5, 0)),
)

// Layout: a vertical wooden puzzle board about 1 m in front of the player.
private const val PLANE_Z = -1.3f
private val SLOT_POS = listOf(
    Vector3(0f, 1.84f, PLANE_Z), Vector3(-0.30f, 1.34f, PLANE_Z), Vector3(0.30f, 1.34f, PLANE_Z),
    Vector3(-0.15f, 1.59f, PLANE_Z), Vector3(0f, 1.34f, PLANE_Z), Vector3(0.15f, 1.59f, PLANE_Z),
)
private const val CHIP_Z = PLANE_Z + 0.014f
private const val TRAY_Y = 1.15f
private val TRAY_POS = List(6) { Vector3(-0.35f + it * 0.14f, TRAY_Y, CHIP_Z) }
private const val SNAP = 0.07f
private const val CHIP_R = 0.045f
private const val CHIP_H = 0.018f

private fun unlit(r: Float, g: Float, b: Float) =
    UnlitMaterial.create().apply { setBaseColor(Color4(r, g, b, 1f)) }

internal fun pbr(r: Float, g: Float, b: Float, rough: Float, metal: Float = 0f) =
    PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4(r, g, b, 1f)); setRoughness(rough); setMetallic(metal)
    }

private fun tex(path: String, raw: Boolean): TextureResource? = try {
    TextureResource.load(path, LoadType.FROM_ASSETS)
} catch (t: Throwable) { Log.w(TAG, "texture $path failed: $t"); null }

internal fun woodMaterial(tint: Float = 1f): Material = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
    setBaseColor(Color4(tint, tint, tint, 1f))
    tex("textures/wood_color.jpg", false)?.let { setBaseColorTexture(it) } ?: setBaseColor(Color4(0.55f, 0.36f, 0.2f, 1f))
    setRoughness(0.7f); setMetallic(0f)
}

private val BRASS get() = pbr(0.83f, 0.66f, 0.32f, 0.28f, 1f)
private val FELT get() = pbr(0.10f, 0.14f, 0.20f, 0.95f)
private val FELT_OK get() = pbr(0.12f, 0.45f, 0.25f, 0.9f)
private val FELT_SOLVED get() = pbr(0.15f, 0.70f, 0.35f, 0.8f)
private val FELT_OFF get() = pbr(0.45f, 0.24f, 0.12f, 0.9f)
private val FELT_WRONG get() = pbr(0.75f, 0.18f, 0.15f, 0.8f)

private fun Entity.pos(): Vector3 = components[TransformComponent::class.java]?.position ?: Vector3.ZERO
private fun Entity.moveTo(p: Vector3) { components[TransformComponent::class.java]?.setPosition(p) }
private fun Entity.rotate(e: EulerAngles) { components[TransformComponent::class.java]?.setEulerAngles(e) }

/** A disc (cylinder) turned so its flat face looks at the player (+Z). */
private fun faceDisc(radius: Float, height: Float, m: Material, z: Float = 0f) =
    ModelEntity(MeshResource.createCylinder(height, radius), m).apply { rotate(EulerAngles(90f, 0f, 0f)); moveTo(Vector3(0f, 0f, z)) }

/** A thin brass rod from a to b, lying in the board plane. */
private fun rod(a: Vector3, b: Vector3, z: Float): Entity {
    val dx = b.x - a.x; val dy = b.y - a.y
    val len = kotlin.math.sqrt(dx * dx + dy * dy)
    val angle = Math.toDegrees(kotlin.math.atan2(dy, dx).toDouble()).toFloat() - 90f
    return ModelEntity(MeshResource.createCylinder(len, 0.006f), BRASS).apply {
        moveTo(Vector3((a.x + b.x) / 2, (a.y + b.y) / 2, z)); rotate(EulerAngles(0f, 0f, angle))
    }
}

@Composable
fun ChipsTriangleStage(first: ChipsTriangleLevel = ChipsTriangleLevel(), onMenu: (() -> Unit)? = null) {
    var level by remember { mutableStateOf(first) }
    val context = LocalContext.current
    val converter = LocalPhysicalLengthConverter.current
    fun pxToM(px: Float): Float = converter.dpToLength((px / converter.density).dp, LengthUnit.Meters)

    var status by remember { mutableStateOf("Every side must add up to ${level.target}") }
    var solved by remember { mutableStateOf(false) }

    val root = remember { Entity() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHandControllerHaptic.current
    var lastHand by remember { mutableStateOf(HandController.Right) }
    fun buzz(t: HandControllerHapticType) { try { haptic.feedback(t, lastHand) } catch (_: Throwable) { } }
    var showReplay by remember { mutableStateOf(false) }
    val sideSums = remember { mutableStateListOf<Int?>(null, null, null) }
    var attempts by remember { mutableStateOf(0) }
    var testJob by remember { mutableStateOf<Job?>(null) }
    // Guess and Test record: every full board that was tested, and the strategy the coach is on.
    val tested = remember { mutableStateListOf<String>() }
    val testedCorners = remember { mutableStateListOf<String>() }
    val log = remember { mutableStateListOf<String>() }
    var strategy by remember { mutableStateOf(GuessAndTest.Strategy.Random) }
    var inferenceShown by remember { mutableStateOf(false) }

    // Board, shelf and the three brass sides of the triangle.
    val decor = remember {
        val board = ModelEntity(MeshResource.createBox(Vector3(0.98f, 0.94f, 0.03f), 0.03f), woodMaterial()).apply {
            moveTo(Vector3(0f, 1.52f, PLANE_Z - 0.022f))
        }
        val shelf = ModelEntity(MeshResource.createBox(Vector3(0.94f, 0.02f, 0.07f), 0.008f), woodMaterial(0.8f)).apply {
            moveTo(Vector3(0f, TRAY_Y - CHIP_R - 0.012f, PLANE_Z + 0.025f))
        }
        val corners = listOf(SLOT_POS[0], SLOT_POS[1], SLOT_POS[2])
        val rods = listOf(rod(corners[0], corners[1], PLANE_Z - 0.004f), rod(corners[1], corners[2], PLANE_Z - 0.004f), rod(corners[2], corners[0], PLANE_Z - 0.004f))
        val sun = Entity().apply {
            components.set(DirectionalLightComponent(Color4(1f, 0.96f, 0.9f, 1f), 1500f, true))
            rotate(EulerAngles(-35f, 25f, 0f))
        }
        listOf(board, shelf, sun) + rods
    }

    // Slots: a brass ring around a dark felt well.
    val slotFelts = remember { SLOT_POS.map { faceDisc(0.05f, 0.004f, FELT) } }
    val slotEntities = remember {
        SLOT_POS.mapIndexed { i, p ->
            Entity().apply {
                moveTo(p)
                addChild(slotFelts[i])
                addChild(ModelEntity(MeshResource.createTorus(0.058f, 0.050f), BRASS).apply { rotate(EulerAngles(90f, 0f, 0f)) })
            }
        }
    }

    val chipPanels = level.chips.map { n ->
        attachmentPanelComponent(size = panelSize(80.dp, 80.dp)) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(n.toString(), fontSize = 52.sp, color = Color(0xFF1B2A44), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
        }
    }
    val chipEntities = remember {
        level.chips.mapIndexed { i, _ ->
            Entity().apply {
                addChild(faceDisc(CHIP_R, CHIP_H, pbr(0.95f, 0.91f, 0.82f, 0.35f)))
                addChild(faceDisc(CHIP_R * 0.82f, CHIP_H + 0.001f, pbr(0.90f, 0.84f, 0.72f, 0.45f)))
                addChild(Entity().apply { components.set(chipPanels[i]); moveTo(Vector3(0f, 0f, CHIP_H / 2 + 0.002f)) })
                components.set(InteractableComponent())
                components.set(HoverEffectComponent())
                components.set(
                    CollisionComponent(
                        collisionShape = listOf(ShapeResource.createBox(Vector3(0.10f, 0.10f, 0.04f))),
                        physicsMaterial = PhysicsMaterialResource(),
                    )
                )
                moveTo(TRAY_POS[i])
            }
        }
    }
    val statusPanel = attachmentPanelComponent(size = panelSize(900.dp, 84.dp)) {
        Box(
            modifier = Modifier.fillMaxSize().clip(androidx.compose.foundation.shape.RoundedCornerShape(42.dp))
                .background(Color(if (solved) 0xE02E7D46 else 0xD01B2A44)),
            contentAlignment = Alignment.Center,
        ) { Text(status, fontSize = 30.sp, maxLines = 1, color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) }
    }
    val statusEntity = remember { Entity().apply { moveTo(Vector3(0f, 2.05f, PLANE_Z)) } }
    statusEntity.components.set(statusPanel)
    val textDark = Color(0xFF1B2A44)
    val bold = androidx.compose.ui.text.font.FontWeight.Bold
    val problemEntity = remember { Entity().apply { moveTo(Vector3(-0.82f, 1.55f, PLANE_Z + 0.05f)) } }
    problemEntity.components.set(attachmentPanelComponent(size = panelSize(500.dp, 600.dp)) {
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxSize().clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp))
                .background(Color(0xF0F6F1E6)).padding(26.dp),
        ) {
            Text(if (level.target == 10) "Problem 2.1" else "Look back", fontSize = 42.sp, color = textDark, fontWeight = bold)
            Text("Chips", fontSize = 30.sp, color = Color(0xFF7A5A2E))
            androidx.compose.foundation.layout.Spacer(Modifier.height(14.dp))
            Text("Data", fontSize = 30.sp, color = textDark, fontWeight = bold)
            Text("Six chips, six circles.", fontSize = 30.sp, color = textDark)
            androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
            Text("Unknown", fontSize = 30.sp, color = textDark, fontWeight = bold)
            Text("Where each chip goes.", fontSize = 30.sp, color = textDark)
            androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
            Text("Condition", fontSize = 30.sp, color = textDark, fontWeight = bold)
            Text("Use each chip once. Every side adds up to ${level.target}.", fontSize = 30.sp, color = textDark)
        }
    })
    val notebookEntity = remember { Entity().apply { moveTo(Vector3(0.82f, 1.55f, PLANE_Z + 0.05f)) } }
    notebookEntity.components.set(attachmentPanelComponent(size = panelSize(500.dp, 600.dp)) {
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxSize().clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp))
                .background(Color(0xF0F6F1E6)).padding(22.dp),
        ) {
            Text("Guess and Test", fontSize = 40.sp, color = textDark, fontWeight = bold)
            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
            GuessAndTest.Strategy.entries.forEach { st ->
                val on = st == strategy
                Box(
                    Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                        .background(Color(if (on) 0xFF2E8BF0 else 0x00000000))
                        .clickable { if (!solved) { strategy = st; Log.i(TAG, "strategy picked $st") } }
                        .padding(8.dp),
                ) {
                    androidx.compose.foundation.layout.Column {
                        Text("${st.ordinal + 1}. ${st.title}", fontSize = 30.sp, color = if (on) Color.White else textDark, fontWeight = bold)
                        if (on) Text(st.line, fontSize = 24.sp, color = Color.White)
                    }
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
            Text(if (log.isEmpty()) "Tests: none yet" else "Tests", fontSize = 27.sp, color = Color(0xFF7A5A2E), fontWeight = bold)
            log.takeLast(5).forEach { Text(it, fontSize = 27.sp, color = textDark) }
        }
    })
    val menuEntity = remember { Entity().apply { moveTo(Vector3(-0.82f, 2.05f, PLANE_Z + 0.05f)) } }
    if (onMenu != null) menuEntity.components.set(attachmentPanelComponent(size = panelSize(260.dp, 84.dp)) {
        Box(
            Modifier.fillMaxSize().clip(androidx.compose.foundation.shape.RoundedCornerShape(42.dp))
                .background(Color(0xF07A5A2E)).clickable { Log.i(TAG, "menu pressed"); onMenu() },
            contentAlignment = Alignment.Center,
        ) { Text("Back", fontSize = 34.sp, color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) }
    })
    val chipSlot = remember { IntArray(6) { -1 } }
    // Unsnapped finger position per chip, so a chip can be pulled out of a slot smoothly.
    val rawPos = remember { TRAY_POS.toMutableList() }

    // One sum badge per side, just outside the triangle.
    val badgePos = listOf(
        Vector3(SLOT_POS[3].x - 0.13f, SLOT_POS[3].y + 0.05f, PLANE_Z + 0.002f),
        Vector3(SLOT_POS[4].x, SLOT_POS[4].y - 0.095f, PLANE_Z + 0.002f),
        Vector3(SLOT_POS[5].x + 0.13f, SLOT_POS[5].y + 0.05f, PLANE_Z + 0.002f),
    )
    val badgeEntities = remember { badgePos.map { Entity().apply { moveTo(it) } } }
    badgeEntities.forEachIndexed { k, e ->
        e.components.set(attachmentPanelComponent(size = panelSize(84.dp, 54.dp)) {
            val v = sideSums[k]
            val bg = when { v == null -> 0x801B2A44; v == level.target -> 0xF02E7D46; else -> 0xF0A8452A }
            Box(Modifier.fillMaxSize().clip(androidx.compose.foundation.shape.RoundedCornerShape(27.dp)).background(Color(bg)), contentAlignment = Alignment.Center) {
                Text(v?.toString() ?: "?", fontSize = 32.sp, color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
        })
    }

    // "Play again" pill on the empty shelf; parked out of sight until the puzzle is solved.
    val replayHome = Vector3(-0.17f, TRAY_Y, CHIP_Z + 0.02f)
    val nextHome = Vector3(0.17f, TRAY_Y, CHIP_Z + 0.02f)
    val replayEntity = remember { Entity().apply { moveTo(Vector3(0f, -10f, 0f)) } }
    val nextEntity = remember { Entity().apply { moveTo(Vector3(0f, -10f, 0f)) } }
    fun resetBoard() {
        showReplay = false
        replayEntity.moveTo(Vector3(0f, -10f, 0f))
        nextEntity.moveTo(Vector3(0f, -10f, 0f))
        attempts = 0
        tested.clear(); testedCorners.clear(); log.clear()
        strategy = GuessAndTest.Strategy.Random
        inferenceShown = false
        solved = false
        testJob?.cancel()
        for (c in chipSlot.indices) { chipSlot[c] = -1; rawPos[c] = TRAY_POS[c] }
        for (k in sideSums.indices) sideSums[k] = null
        slotFelts.forEach { it.components[ModelComponent::class.java]?.materials?.set(0, FELT) }
        status = "Every side must add up to ${level.target}"
        chipEntities.forEachIndexed { i, e -> scope.launch { delay(i * 60L); tweenTo(e, TRAY_POS[i], 380) } }
        Sfx.snap()
        Log.i(TAG, "board reset target=${level.target}")
    }
    replayEntity.components.set(attachmentPanelComponent(size = panelSize(300.dp, 76.dp)) {
        Box(
            Modifier.fillMaxSize().clip(androidx.compose.foundation.shape.RoundedCornerShape(38.dp))
                .background(Color(0xF02E8BF0)).clickable { resetBoard() },
            contentAlignment = Alignment.Center,
        ) { Text("Play again", fontSize = 32.sp, color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) }
    })
    // Look back (book, end of Section 2): can the same idea solve it when every side must be 11?
    nextEntity.components.set(attachmentPanelComponent(size = panelSize(300.dp, 76.dp)) {
        val nextTarget = if (level.target == 10) 11 else 10
        Box(
            Modifier.fillMaxSize().clip(androidx.compose.foundation.shape.RoundedCornerShape(38.dp))
                .background(Color(0xF07A5A2E)).clickable {
                    level = level.copy(target = nextTarget); resetBoard()
                    Log.i(TAG, "look back: target=$nextTarget")
                },
            contentAlignment = Alignment.Center,
        ) { Text("Sides = $nextTarget", fontSize = 32.sp, color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) }
    })
    LaunchedEffect(showReplay) { if (showReplay) { replayEntity.moveTo(replayHome); nextEntity.moveTo(nextHome) } }

    LaunchedEffect(strategy, level.target) {
        if (solved) return@LaunchedEffect
        when (strategy) {
            GuessAndTest.Strategy.Systematic -> GuessAndTest.nextCorners(level, testedCorners)?.let { status = "Systematic: put $it on the corners next." }
            GuessAndTest.Strategy.Inferential -> GuessAndTest.inference(level)?.let { inf ->
                if (!inferenceShown) { inferenceShown = true; scope.launch { pop(chipEntities[level.chips.indexOf(inf.top)]) } }
                status = "Put ${inf.top} on top. Both its sides need ${inf.need}: " + inf.pairs.joinToString(" or ") { "${it.first}+${it.second}" } + "."
            }
            GuessAndTest.Strategy.Random -> if (log.isEmpty()) status = "Every side must add up to ${level.target}. Just guess!"
        }
    }

    fun celebrate() {
        Sfx.win()
        scope.launch { confetti(root, Vector3(0f, 1.85f, PLANE_Z + 0.12f)) }
        scope.launch { delay(250); confetti(root, Vector3(0f, 1.5f, PLANE_Z + 0.12f), count = 60) }
        chipEntities.forEachIndexed { i, e -> scope.launch { delay(i * 70L); pop(e) } }
        scope.launch {
            delay(1800); showReplay = true
            status = if (level.target == 10) "Look back: can the same idea make every side 11?" else "Same idea, new target. Never give up trying!"
        }
    }

    /** Full board but wrong: gentle shake, low tone, red on the wrong sides, a hint after a few tries. */
    fun wrongBoard(values: IntArray) {
        val key = values.joinToString(",")
        if (key in tested) {
            Sfx.wrong()
            scope.launch { shake(root, Vector3.ZERO, amp = 0.006f) }
            status = "Already tested this board. Try a new guess."
            Log.i(TAG, "repeat board $key")
            return
        }
        tested.add(key)
        val corners = GuessAndTest.cornerKey(values)
        if (corners !in testedCorners) testedCorners.add(corners)
        attempts++
        Sfx.wrong()
        buzz(HandControllerHapticType.custom(80, 60, 220))
        scope.launch { shake(root, Vector3.ZERO) }
        val bad = level.sides.withIndex().filter { (_, side) -> side.sumOf { values[it] } != level.target }
        bad.forEach { (_, side) -> side.forEach { i -> slotFelts[i].components[ModelComponent::class.java]?.materials?.set(0, FELT_WRONG) } }
        val first = bad.first()
        val sideName = listOf("Left", "Bottom", "Right")[first.index]
        val sum = first.value.sumOf { values[it] }
        val sums = GuessAndTest.sideSums(level, values)
        log.add("#$attempts   $corners  ->  ${sums.joinToString("/")}  X")
        // Book order: random guesses first, then corners in order, then the inferential shortcut.
        if (attempts >= 4 && strategy != GuessAndTest.Strategy.Inferential) strategy = GuessAndTest.Strategy.Inferential
        else if (attempts >= 2 && strategy == GuessAndTest.Strategy.Random) strategy = GuessAndTest.Strategy.Systematic
        status = when (strategy) {
            GuessAndTest.Strategy.Random ->
                if (sum > level.target) "$sideName side is $sum. Guess again: a smaller chip there?"
                else "$sideName side is $sum. Guess again: a bigger chip there?"
            GuessAndTest.Strategy.Systematic -> GuessAndTest.nextCorners(level, testedCorners)
                ?.let { "Systematic: put $it on the corners next." } ?: "Every corner set tested. Try the inferential idea."
            GuessAndTest.Strategy.Inferential -> GuessAndTest.inference(level)?.let { inf ->
                val pairs = inf.pairs.joinToString(" or ") { "${it.first}+${it.second}" }
                "Put ${inf.top} on top. Both its sides need ${inf.need}: $pairs."
            } ?: "Fix one corner and work out what its sides need."
        }
        Log.i(TAG, "wrong board attempts=$attempts strategy=$strategy status=$status")
    }

    fun evaluate(changed: Int) {
        val values = IntArray(6) { 0 }
        for (c in chipEntities.indices) if (chipSlot[c] >= 0) values[chipSlot[c]] = level.chips[c]
        val before = sideSums.toList()
        level.sides.forEachIndexed { k, side -> sideSums[k] = if (side.all { values[it] > 0 }) side.sumOf { values[it] } else null }
        val full = chipSlot.all { it >= 0 }
        solved = full && sideSums.all { it == level.target }
        slotFelts.forEachIndexed { i, f ->
            val mine = level.sides.indices.filter { i in level.sides[it] }.mapNotNull { sideSums[it] }
            val m = when {
                solved -> FELT_SOLVED
                mine.any { it == level.target } -> FELT_OK
                mine.isNotEmpty() -> FELT_OFF
                else -> FELT
            }
            f.components[ModelComponent::class.java]?.materials?.set(0, m)
        }
        val newlyOk = sideSums.indices.any { sideSums[it] == level.target && before[it] != level.target }
        if (chipSlot[changed] >= 0) { Sfx.snap(); buzz(HandControllerHapticType.Press); scope.launch { pop(chipEntities[changed]) } }
        if (newlyOk && !solved) Sfx.sideOk()
        status = when {
            solved -> "Solved in ${attempts + 1} ${if (attempts == 0) "test" else "tests"}! Never give up trying."
            else -> "Every side must add up to ${level.target}"
        }
        // Test a full board only once it has settled, not while a chip is passing over a slot.
        testJob?.cancel()
        if (solved) { testJob = null; celebrate() }
        else if (full) testJob = scope.launch { delay(700); if (chipSlot.all { it >= 0 } && !solved) wrongBoard(values) }
        Log.i(TAG, "evaluate slots=${chipSlot.toList()} sums=${sideSums.toList()} solved=$solved")
    }

    /** Debug only: `adb shell setprop debug.ctf.autoplay solve|wrong` places the chips automatically. */
    LaunchedEffect(Unit) {
        val debuggable = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!debuggable) return@LaunchedEffect
        val mode = try { Runtime.getRuntime().exec(arrayOf("getprop", "debug.ctf.autoplay")).inputStream.bufferedReader().readText().trim() } catch (_: Throwable) { "" }
        if (mode.isEmpty()) return@LaunchedEffect
        if (mode == "menu") { delay(4000); Log.i(TAG, "autoplay: back to menu"); onMenu?.invoke(); return@LaunchedEffect }
        // A plan maps chip index -> slot. Boards are slot -> value, so invert a board into a plan.
        fun planOf(board: IntArray) = IntArray(6) { c -> board.indexOf(level.chips[c]) }
        val solve = planOf(GuessAndTest.solutions(level).first())
        val wrongBoards = listOf(intArrayOf(1, 2, 3, 4, 5, 6), intArrayOf(1, 2, 4, 3, 5, 6), intArrayOf(1, 2, 5, 3, 4, 6), intArrayOf(1, 2, 6, 3, 4, 5))
        val plans = when (mode) {
            "wrong" -> listOf(planOf(wrongBoards[0]))
            "hint" -> wrongBoards.map { planOf(it) }
            "repeat" -> listOf(planOf(wrongBoards[0]), planOf(wrongBoards[0]))
            else -> listOf(solve)
        }
        delay(3000)
        for (plan in plans) {
            for (c in plan.indices) chipSlot[c] = -1
            for (c in plan.indices) {
                chipSlot[c] = plan[c]; rawPos[c] = Vector3(SLOT_POS[plan[c]].x, SLOT_POS[plan[c]].y, CHIP_Z)
                chipEntities[c].moveTo(rawPos[c]); evaluate(c); delay(250)
            }
            delay(1500)
        }
    }

    /** Let go of a chip: it stays in its slot, or glides back to its shelf spot. Nothing gets lost. */
    fun dropChip(idx: Int) {
        if (idx < 0) return
        val e = chipEntities[idx]
        e.setScale(1f)
        val slot = chipSlot[idx]
        Log.i(TAG, "drop chip=${idx + 1} raw=${rawPos[idx]} slot=$slot")
        if (slot >= 0) {
            rawPos[idx] = Vector3(SLOT_POS[slot].x, SLOT_POS[slot].y, CHIP_Z)
        } else {
            rawPos[idx] = TRAY_POS[idx]
            scope.launch { tweenTo(e, TRAY_POS[idx]) }
        }
    }

    SpatialView(
        modifier = Modifier.pointerInput(Unit) {
            detectSpatialDragGesture(
                context, TargetEntity.any(),
                onDragStart = { _, v ->
                    val idx = chipEntities.indexOf(v.targetEntity)
                    if (idx >= 0 && !solved) {
                        lastHand = if (v.inputDevicePose.rawPosition.x < 0f) HandController.Left else HandController.Right
                        Log.i(TAG, "drag start chip=${idx + 1}")
                        chipEntities[idx].setScale(1.08f)
                        buzz(HandControllerHapticType.Hover)
                    }
                },
                onDragEnd = { v -> dropChip(chipEntities.indexOf(v.targetEntity)) },
                onDragCancel = { v -> dropChip(chipEntities.indexOf(v.targetEntity)) },
            ) { v ->
                val idx = chipEntities.indexOf(v.targetEntity)
                if (idx >= 0 && !solved) {
                    val d = v.dragAmount
                    val p = rawPos[idx]
                    rawPos[idx] = Vector3(p.x + pxToM(d.x), p.y - pxToM(d.y), CHIP_Z)
                    var np = Vector3(rawPos[idx].x, rawPos[idx].y, CHIP_Z + 0.02f)
                    val free = SLOT_POS.indices.filter { s -> chipSlot.indices.none { c -> c != idx && chipSlot[c] == s } }
                    val near = free.minByOrNull { Vector3.distance(rawPos[idx], Vector3(SLOT_POS[it].x, SLOT_POS[it].y, CHIP_Z)) }
                    val newSlot = if (near != null && Vector3.distance(rawPos[idx], Vector3(SLOT_POS[near].x, SLOT_POS[near].y, CHIP_Z)) < SNAP) near else -1
                    if (newSlot >= 0) np = Vector3(SLOT_POS[newSlot].x, SLOT_POS[newSlot].y, CHIP_Z)
                    chipEntities[idx].moveTo(np)
                    if (chipSlot[idx] != newSlot) { chipSlot[idx] = newSlot; evaluate(idx) }
                }
            }
        },
    ) { content, _ ->
        decor.forEach { root.addChild(it) }
        slotEntities.forEach { root.addChild(it) }
        chipEntities.forEach { root.addChild(it) }
        root.addChild(statusEntity)
        badgeEntities.forEach { root.addChild(it) }
        root.addChild(replayEntity)
        root.addChild(nextEntity)
        root.addChild(problemEntity)
        root.addChild(notebookEntity)
        if (onMenu != null) root.addChild(menuEntity)
        content.addEntity(root)
        chipEntities.forEachIndexed { i, e -> Log.i(TAG, "chip $i pos=${e.pos()}") }
        Log.i(TAG, "scene ready")
    }
}
