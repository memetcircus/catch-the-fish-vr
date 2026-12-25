package com.akifacar.catchthefish.game

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.platform.LengthUnit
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

private val SLOT_POS = listOf(
    Vector3(0f, 1.70f, -0.7f), Vector3(-0.30f, 1.18f, -0.7f), Vector3(0.30f, 1.18f, -0.7f),
    Vector3(-0.15f, 1.44f, -0.7f), Vector3(0f, 1.18f, -0.7f), Vector3(0.15f, 1.44f, -0.7f),
)
private val TRAY_POS = List(6) { Vector3(-0.375f + it * 0.15f, 1.00f, -0.65f) }
private const val SNAP = 0.06f

private fun unlit(r: Float, g: Float, b: Float) =
    UnlitMaterial.create().apply { setBaseColor(Color4(r, g, b, 1f)) }

private fun Entity.pos(): Vector3 = components[TransformComponent::class.java]?.position ?: Vector3.ZERO
private fun Entity.moveTo(p: Vector3) { components[TransformComponent::class.java]?.setPosition(p) }

@Composable
fun ChipsTriangleStage(level: ChipsTriangleLevel = ChipsTriangleLevel()) {
    val context = LocalContext.current
    val converter = LocalPhysicalLengthConverter.current
    fun pxToM(px: Float): Float = converter.dpToLength((px / converter.density).dp, LengthUnit.Meters)

    var status by remember { mutableStateOf("Place the chips: every side must add up to ${level.target}") }
    var solved by remember { mutableStateOf(false) }

    val root = remember { Entity() }
    val slotEntities = remember {
        SLOT_POS.map { ModelEntity(MeshResource.createBox(Vector3(0.085f, 0.085f, 0.004f)), unlit(0.35f, 0.35f, 0.4f)) }
    }
    val panels = level.chips.map { n ->
        attachmentPanelComponent(size = panelSize(70.dp, 70.dp)) {
            Box(
                modifier = Modifier.fillMaxSize().clip(CircleShape).background(Color(0xFF2E8BF0)),
                contentAlignment = Alignment.Center,
            ) { Text(n.toString(), fontSize = 40.sp, color = Color.White) }
        }
    }
    val chipEntities = remember {
        level.chips.mapIndexed { i, _ ->
            val e = ModelEntity(MeshResource.createBox(Vector3(0.07f, 0.07f, 0.02f)), unlit(0.9f, 0.6f, 0.1f))
            val face = Entity()
            face.components.set(panels[i])
            face.moveTo(Vector3(0f, 0f, 0.012f))
            e.addChild(face)
            e.components.set(InteractableComponent())
            e.components.set(
                CollisionComponent(
                    collisionShape = listOf(ShapeResource.createBox(Vector3(0.08f, 0.08f, 0.04f))),
                    physicsMaterial = PhysicsMaterialResource(),
                )
            )
            e.moveTo(TRAY_POS[i])
            e
        }
    }
    val chipSlot = remember { IntArray(6) { -1 } }

    fun evaluate() {
        val values = IntArray(6) { 0 }
        for (c in chipEntities.indices) if (chipSlot[c] >= 0) values[chipSlot[c]] = level.chips[c]
        var allOk = chipSlot.all { it >= 0 }
        val parts = level.sides.map { side ->
            val full = side.all { values[it] > 0 }
            val sum = side.sumOf { values[it] }
            if (full && sum != level.target) allOk = false
            if (!full) "?" else "$sum"
        }
        solved = allOk && level.sides.all { s -> s.sumOf { values[it] } == level.target }
        status = if (solved) "Solved! Guess, test, adjust." else "Sides: ${parts.joinToString(" | ")}  (goal ${level.target})"
        slotEntities.forEachIndexed { i, s ->
            val sideOk = level.sides.filter { i in it }.any { side -> side.all { values[it] > 0 } && side.sumOf { values[it] } == level.target }
            val m = if (solved) unlit(0.2f, 0.8f, 0.3f) else if (sideOk) unlit(0.3f, 0.65f, 0.35f) else unlit(0.35f, 0.35f, 0.4f)
            s.components[ModelComponent::class.java]?.materials?.set(0, m)
        }
        Log.i(TAG, "evaluate slots=${chipSlot.toList()} status=$status solved=$solved")
    }

    SpatialView(
        modifier = Modifier.pointerInput(Unit) {
            detectSpatialDragGesture(context, TargetEntity.any()) { v ->
                val idx = chipEntities.indexOf(v.targetEntity)
                if (idx >= 0 && !solved) {
                    val d = v.dragAmount
                    val p = chipEntities[idx].pos()
                    var np = Vector3(p.x + pxToM(d.x), p.y - pxToM(d.y), p.z + pxToM(d.z))
                    val free = SLOT_POS.indices.filter { s -> chipSlot.indices.none { c -> c != idx && chipSlot[c] == s } }
                    val near = free.minByOrNull { Vector3.distance(np, SLOT_POS[it]) }
                    val newSlot = if (near != null && Vector3.distance(np, SLOT_POS[near]) < SNAP) near else -1
                    if (newSlot >= 0) np = Vector3(SLOT_POS[newSlot].x, SLOT_POS[newSlot].y, SLOT_POS[newSlot].z + 0.01f)
                    chipEntities[idx].moveTo(np)
                    if (chipSlot[idx] != newSlot) { chipSlot[idx] = newSlot; evaluate() }
                }
            }
        },
    ) { content, _ ->
        slotEntities.forEachIndexed { i, s -> s.moveTo(SLOT_POS[i]); root.addChild(s) }
        chipEntities.forEach { root.addChild(it) }
        content.addEntity(root)
        slotEntities.forEachIndexed { i, e -> Log.i(TAG, "slot $i pos=${e.pos()}") }
        chipEntities.forEachIndexed { i, e -> Log.i(TAG, "chip $i pos=${e.pos()}") }
        Log.i(TAG, "scene ready")
    }
}
