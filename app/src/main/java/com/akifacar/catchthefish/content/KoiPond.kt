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
import com.pico.spatial.core.ecs.animation.AnimationPlaybackController
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/*
 * Koi swimming through the room around the player, as if the air were a pond.
 * The loops run under the shelves, above the title, high overhead and behind the player, so the
 * fish never cover a card.
 * Model: assets/models/koi-animated.glb, the animated "Koi Fish" from the Mint free library
 * (https://mint.gg/free-3d-models/koi-fish), CC0. It is 0.60 m long with its nose toward +z and is skinned
 * (Body, Head, Tail1-Tail4) with a 0.77 s looping "Swim" clip that bends the body and beats the tail.
 * If no clip can be played, the joints Tail1 and Tail2 are wagged from code instead.
 */

private const val KOI_TAG = "CTF_KOI"
private const val KOI_LENGTH = 0.60f
private const val NOSE_YAW = 90f            // turns the model's +z nose onto +x of the swimming frame

/** One koi: [root] follows the loop; [anim] is the playing Swim clip, or null when [tail1]/[tail2] are wagged by hand. */
internal class Koi(
    val root: Entity, val anim: AnimationPlaybackController?, val tail1: Entity?, val tail2: Entity?,
    val y: Float, val rx: Float, val rz: Float, val cz: Float, val speed: Float, val phase: Float, val bob: Float,
)

private fun loadKoi(context: Context): Entity = try {
    val t = System.currentTimeMillis()
    Entity.load(context.assets.open("models/koi-animated.glb"), ModelFormat.GLTF).also { Log.i(KOI_TAG, "koi loaded in ${System.currentTimeMillis() - t} ms") }
} catch (e: Throwable) { Log.e(KOI_TAG, "koi failed: $e"); Entity() }

/** Starts the looping Swim clip on [model] at [rate] times normal speed; null if the model has no playable clip. */
private fun playSwim(model: Entity, rate: Float): AnimationPlaybackController? = try {
    val clips = model.getAnimationResources()
    Log.i(KOI_TAG, "clips: ${clips.joinToString { it.getName() }}")
    val swim = clips.firstOrNull { it.getName().contains("Swim", ignoreCase = true) } ?: clips.firstOrNull()
    swim?.let { model.playAnimation(it.repeat(1_000_000)) }?.also { it.setSpeed(rate) }
} catch (e: Throwable) { Log.e(KOI_TAG, "swim clip failed: $e"); null }

/** [length] in metres, [rate] the tail beat; path: height, x radius, z radius, centre z, speed (rad/s, negative swims the other way), phase, bob height. */
private fun koi(context: Context, length: Float, rate: Float, path: FloatArray): Koi {
    val model = loadKoi(context)
    val anim = playSwim(model, rate)
    val turned = Entity().apply { addChild(model); bRot(0f, NOSE_YAW, 0f); bScale(length / KOI_LENGTH) }
    val root = Entity().apply { addChild(turned) }
    val tail1 = if (anim == null) model.findEntity("Tail1") else null
    val tail2 = if (anim == null) model.findEntity("Tail2") else null
    return Koi(root, anim, tail1, tail2, path[0], path[1], path[2], path[3], path[4], path[5], path[6])
}

internal fun koiSchool(context: Context): List<Koi> = listOf(
    koi(context, 0.55f, 1.0f, floatArrayOf(0.97f, 1.2f, 0.45f, -0.70f, 0.26f, 4.1f, 0.03f)),   // under the shelves, in front of the wall
    koi(context, 0.45f, 1.2f, floatArrayOf(2.24f, 1.3f, 0.50f, -0.75f, -0.24f, 0f, 0.04f)),   // just above the title
    koi(context, 0.65f, 0.8f, floatArrayOf(2.50f, 1.9f, 1.50f, -0.50f, 0.22f, 2.0f, 0.10f)),  // high and wide
    koi(context, 0.60f, 0.9f, floatArrayOf(1.45f, 2.2f, 1.90f, -0.40f, -0.20f, 1.0f, 0.12f)), // wide loop behind the wall and the player
)

/** Swims every koi along its loop around the player, nose along the path; the clip (or the hand wag) moves tail and fins. */
@Composable
internal fun KoiSwim(school: List<Koi>) {
    LaunchedEffect(school) {
        var t = 0f
        while (true) {
            school.forEachIndexed { k, f ->
                val a = f.speed * t + f.phase
                val x = f.rx * cos(a); val z = f.cz + f.rz * sin(a)
                val y = f.y + f.bob * sin(0.6f * t + k)
                // velocity direction of the ellipse; yaw turns the nose onto it, a small roll follows the climb
                val vx = -f.rx * sin(a) * f.speed; val vz = f.rz * cos(a) * f.speed
                val vy = f.bob * 0.6f * cos(0.6f * t + k)
                f.root.bPut(Vector3(x, y, z))
                f.root.bRot(0f, Math.toDegrees(atan2(-vz, vx).toDouble()).toFloat(), Math.toDegrees(atan2(vy, 0.35f).toDouble()).toFloat())
                if (f.anim == null) {
                    val wag = sin(t * 6f + k)
                    f.tail1?.bRot(0f, 18f * wag, 0f)
                    f.tail2?.bRot(0f, 26f * sin(t * 6f + k - 0.8f), 0f)
                }
            }
            t += 0.033f
            delay(33)
        }
    }
}
