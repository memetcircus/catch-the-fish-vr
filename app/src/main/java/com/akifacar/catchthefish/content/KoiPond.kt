package com.akifacar.catchthefish.content

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.akifacar.catchthefish.game.bPut
import com.akifacar.catchthefish.game.bRot
import com.akifacar.catchthefish.game.bScale
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelFormat
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/*
 * Koi swimming through the room around the player, as if the air were a pond.
 * The loops run under the shelves, above the title, high overhead and behind the player, so the
 * fish never cover a card. Model: assets/models/koi.glb (Mint free library, CC0), a static mesh
 * 1.91 m long on its z axis; it is turned so its nose points along +x of [Koi.body].
 */

private const val KOI_TAG = "CTF_KOI"
private const val KOI_LENGTH = 1.91f
private const val NOSE_YAW = 90f            // turns the model's +z nose onto +x

/** One koi: [root] moves and turns along the loop, [body] sways. */
internal class Koi(
    val root: Entity, val body: Entity,
    val y: Float, val rx: Float, val rz: Float, val cz: Float, val speed: Float, val phase: Float, val bob: Float,
)

private fun loadKoi(context: Context): Entity = try {
    val t = System.currentTimeMillis()
    Entity.load(context.assets.open("models/koi.glb"), ModelFormat.GLTF).also { Log.i(KOI_TAG, "koi loaded in ${System.currentTimeMillis() - t} ms") }
} catch (e: Throwable) { Log.e(KOI_TAG, "koi failed: $e"); Entity() }

/** [length] in metres; path: height, x radius, z radius, centre z, speed (rad/s, negative swims the other way), phase, bob height. */
private fun koi(context: Context, length: Float, path: FloatArray): Koi {
    val model = loadKoi(context).apply { bRot(0f, NOSE_YAW, 0f) }
    val body = Entity().apply { addChild(model); bScale(length / KOI_LENGTH) }
    val root = Entity().apply { addChild(body) }
    return Koi(root, body, path[0], path[1], path[2], path[3], path[4], path[5], path[6])
}

internal fun koiSchool(context: Context): List<Koi> = listOf(
    koi(context, 0.46f, floatArrayOf(0.97f, 1.2f, 0.45f, -0.70f, 0.24f, 4.1f, 0.03f)),   // under the shelves, in front of the wall
    koi(context, 0.40f, floatArrayOf(2.24f, 1.3f, 0.50f, -0.75f, -0.20f, 0f, 0.04f)),   // just above the title
    koi(context, 0.55f, floatArrayOf(2.50f, 1.9f, 1.50f, -0.50f, 0.15f, 2.0f, 0.10f)),  // high and wide
    koi(context, 0.50f, floatArrayOf(1.45f, 2.2f, 1.90f, -0.40f, -0.13f, 1.0f, 0.12f)), // wide loop behind the wall and the player
)

/** Swims every koi along its loop around the player, nose along the path, body swaying gently. */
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
                f.body.bRot(0f, 7f * sin(t * 3.2f + k), 0f)
            }
            t += 0.033f
            delay(33)
        }
    }
}
