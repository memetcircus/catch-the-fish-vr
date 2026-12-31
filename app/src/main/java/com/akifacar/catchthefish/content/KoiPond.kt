package com.akifacar.catchthefish.content

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.akifacar.catchthefish.game.bPut
import com.akifacar.catchthefish.game.bRot
import com.akifacar.catchthefish.game.bScale
import com.akifacar.catchthefish.game.pbr
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.resource.Material
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/*
 * Koi swimming through the room around the player, as if the air were a pond.
 * The loops run above the menu wall, below the shelves, and behind the player, so the fish never
 * cover a card. Built from scaled spheres only (no external art).
 * Local axes of one fish: +x nose, +y back (top), z the sides.
 */

/** One koi: [root] moves and turns, [body] sways, [tail] wags. */
internal class Koi(
    val root: Entity, val body: Entity, val tail: Entity,
    val y: Float, val rx: Float, val rz: Float, val cz: Float, val speed: Float, val phase: Float, val bob: Float,
)

private fun blob(m: Material, sx: Float, sy: Float, sz: Float, at: Vector3, pitch: Float = 0f, yaw: Float = 0f, roll: Float = 0f) =
    ModelEntity(MeshResource.createSphere(0.5f), m).apply {
        bPut(at); bScale(sx, sy, sz)
        if (pitch != 0f || yaw != 0f || roll != 0f) bRot(pitch, yaw, roll)
    }

private fun koi(skin: Material, fin: Material, spots: List<Pair<Material, Vector3>>, eye: Material, size: Float, path: FloatArray): Koi {
    val root = Entity()
    val body = Entity()
    body.addChild(blob(skin, 0.20f, 0.065f, 0.060f, Vector3(0f, 0f, 0f)))                  // trunk
    body.addChild(blob(skin, 0.09f, 0.058f, 0.056f, Vector3(0.065f, -0.002f, 0f)))          // head
    body.addChild(blob(skin, 0.08f, 0.036f, 0.034f, Vector3(-0.085f, 0.002f, 0f)))          // tail root
    body.addChild(blob(fin, 0.09f, 0.035f, 0.006f, Vector3(-0.005f, 0.040f, 0f), roll = -8f)) // dorsal fin
    listOf(1f, -1f).forEach { s ->
        body.addChild(blob(fin, 0.045f, 0.006f, 0.032f, Vector3(0.035f, -0.022f, s * 0.038f), yaw = s * 30f, roll = -15f)) // pectoral fins
        body.addChild(blob(eye, 0.010f, 0.010f, 0.010f, Vector3(0.095f, 0.010f, s * 0.020f)))
    }
    spots.forEach { (m, p) -> body.addChild(blob(m, p.z, 0.012f, p.z * 0.75f, Vector3(p.x, 0.028f + p.y, 0f))) }
    val tail = Entity().apply { bPut(Vector3(-0.115f, 0.002f, 0f)) }
    tail.addChild(blob(fin, 0.075f, 0.075f, 0.005f, Vector3(-0.030f, 0f, 0f)))
    body.addChild(tail)
    root.addChild(body)
    root.bScale(size)
    return Koi(root, body, tail, path[0], path[1], path[2], path[3], path[4], path[5], path[6])
}

/** Path: height, x radius, z radius, centre z, speed (rad/s, negative swims the other way), phase, bob height. */
internal fun koiSchool(): List<Koi> {
    val white = pbr(0.95f, 0.94f, 0.90f, 0.35f)
    val red = pbr(0.86f, 0.22f, 0.12f, 0.35f)
    val orange = pbr(0.96f, 0.55f, 0.12f, 0.30f)
    val gold = pbr(0.98f, 0.78f, 0.25f, 0.25f, 0.3f)
    val black = pbr(0.08f, 0.08f, 0.09f, 0.4f)
    val finW = pbr(0.98f, 0.92f, 0.85f, 0.6f)
    val finO = pbr(0.99f, 0.72f, 0.40f, 0.6f)
    return listOf(
        // kohaku: white with red patches, just above the title
        koi(white, finW, listOf(red to Vector3(0.045f, 0.004f, 0.07f), red to Vector3(-0.030f, 0f, 0.06f)), black, 1.3f, floatArrayOf(2.24f, 1.3f, 0.5f, -0.75f, 0.22f, 0f, 0.04f)),
        // ogon: plain gold, high and wide, the other way round
        koi(gold, finO, emptyList(), black, 1.1f, floatArrayOf(2.50f, 1.9f, 1.5f, -0.5f, -0.17f, 2.0f, 0.10f)),
        // orange with a white saddle, under the shelves in front of the wall
        koi(orange, finO, listOf(white to Vector3(0.005f, 0f, 0.07f)), black, 1.0f, floatArrayOf(0.97f, 1.2f, 0.45f, -0.70f, 0.26f, 4.1f, 0.03f)),
        // sanke: white, red and black, wide loop that passes behind the wall and the player
        koi(white, finW, listOf(red to Vector3(0.040f, 0f, 0.07f), black to Vector3(-0.030f, 0.004f, 0.04f), black to Vector3(0.005f, 0.002f, 0.03f)), black, 1.2f, floatArrayOf(1.45f, 2.2f, 1.9f, -0.4f, -0.14f, 1.0f, 0.12f)),
        // small orange one, lowest
        koi(orange, finO, emptyList(), black, 0.8f, floatArrayOf(0.80f, 1.0f, 0.40f, -0.75f, -0.31f, 5.6f, 0.04f)),
    )
}

/** Swims every koi along its loop around the player, nose along the path, body swaying and tail wagging. */
@Composable
internal fun KoiSwim(school: List<Koi>) {
    LaunchedEffect(school) {
        var t = 0f
        while (true) {
            school.forEachIndexed { k, f ->
                val a = f.speed * t + f.phase
                val x = f.rx * cos(a); val z = f.cz + f.rz * sin(a)
                val y = f.y + f.bob * sin(0.6f * t + k)
                // velocity direction of the ellipse; yaw turns the +x nose onto it
                val vx = -f.rx * sin(a) * f.speed; val vz = f.rz * cos(a) * f.speed
                val vy = f.bob * 0.6f * cos(0.6f * t + k)
                f.root.bPut(Vector3(x, y, z))
                f.root.bRot(0f, Math.toDegrees(atan2(-vz, vx).toDouble()).toFloat(), Math.toDegrees(atan2(vy, 0.35f).toDouble()).toFloat())
                val wag = sin(t * 4.5f + k)
                f.body.bRot(0f, 6f * wag, 0f)
                f.tail.bRot(0f, -28f * wag, 0f)
            }
            t += 0.033f
            delay(33)
        }
    }
}
