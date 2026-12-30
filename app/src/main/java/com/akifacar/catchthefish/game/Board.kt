package com.akifacar.catchthefish.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.Material
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize
import kotlinx.coroutines.CoroutineScope
import kotlin.math.atan2
import kotlin.math.sqrt

/*
 * Shared pieces for the 3D boards drawn on the Puzzle frame (see Puzzle(scene = ...)).
 * The board face is the plane z = BZ. With a 150 dp control strip the free area is
 * about x -0.46..0.46 and y 1.24..1.97 (metres).
 */

internal const val BZ = -1.3f + 0.012f
internal val HIDE = Vector3(0f, -10f, 0f)

internal fun Entity.bt() = components[TransformComponent::class.java]
internal fun Entity.bPut(p: Vector3) { bt()?.setPosition(p) }
internal fun Entity.bPos(): Vector3 = bt()?.position ?: Vector3.ZERO
internal fun Entity.bScale(x: Float, y: Float = x, z: Float = x) { bt()?.setScaleVector(Vector3(x, y, z)) }
internal fun Entity.bRot(pitch: Float, yaw: Float, roll: Float) { bt()?.setEulerAngles(EulerAngles(pitch, yaw, roll)) }

/** A point on the board, [dz] in front of its face. */
internal fun bv(x: Float, y: Float, dz: Float = 0f) = Vector3(x, y, BZ + dz)

internal fun bBox(w: Float, h: Float, d: Float, m: Material, r: Float = 0.003f) =
    ModelEntity(MeshResource.createBox(Vector3(w, h, d), r), m).apply { bPut(HIDE) }
internal fun bBall(r: Float, m: Material) = ModelEntity(MeshResource.createSphere(r), m).apply { bPut(HIDE) }
/** A coin facing the player. */
internal fun bDisc(r: Float, thick: Float, m: Material) =
    Entity().apply { addChild(ModelEntity(MeshResource.createCylinder(thick, r), m).apply { bRot(90f, 0f, 0f) }); bPut(HIDE) }
/** A unit-length rod; place it with [span]. */
internal fun bRod(m: Material, r: Float = 0.004f) = ModelEntity(MeshResource.createCylinder(1f, r), m).apply { bPut(HIDE) }

/** Stretch a unit rod from [a] to [b] (both in the board plane). */
internal fun Entity.span(a: Vector3, b: Vector3) {
    val dx = b.x - a.x; val dy = b.y - a.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.0001f)
    bPut(Vector3((a.x + b.x) / 2, (a.y + b.y) / 2, (a.z + b.z) / 2))
    bRot(0f, 0f, Math.toDegrees(atan2(dy, dx).toDouble()).toFloat() - 90f)
    bScale(1f, len, 1f)
}

/** Linear blend between two points. */
internal fun lerp(a: Vector3, b: Vector3, t: Float) = Vector3(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t)

/** Ease-out scale change from [from] to [to] (x, y, z each). */
internal suspend fun tweenScale(e: Entity, from: Vector3, to: Vector3, ms: Int = 300) {
    val frames = maxOf(1, ms / 16)
    for (i in 1..frames) {
        val t = i / frames.toFloat(); val k = 1f - (1f - t) * (1f - t) * (1f - t)
        e.bScale(from.x + (to.x - from.x) * k, from.y + (to.y - from.y) * k, from.z + (to.z - from.z) * k)
        kotlinx.coroutines.delay(16)
    }
}

/** Attach a flat Compose panel of [w] x [h] dp (about 1 dp per mm) to [e]. */
@Composable
internal fun Entity.Panel(w: Int, h: Int, content: @Composable () -> Unit) {
    components.set(attachmentPanelComponent(size = panelSize(w.dp, h.dp)) { content() })
}

/** A rounded text tag, hidden while [text] is empty. */
@Composable
internal fun Entity.Pill(text: String, w: Int = 200, h: Int = 64, size: Int = 28, bg: Color = Color(0xE01B2A44), fg: Color = Color.White) =
    Panel(w, h) {
        if (text.isNotEmpty()) Box(Modifier.fillMaxSize().clip(RoundedCornerShape((h / 2).dp)).background(bg), contentAlignment = Alignment.Center) {
            T(text, size, fg, true)
        }
    }

/** An invisible tap target of [w] x [h] dp. */
@Composable
internal fun Entity.TapArea(w: Int, h: Int, onTap: () -> Unit) =
    Panel(w, h) { Box(Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).clickable { onTap() }) }

/** A board label entity at board point (x, y). */
internal fun bLabel(x: Float, y: Float, dz: Float = 0.012f) = Entity().apply { bPut(bv(x, y, dz)) }

/**
 * Debug builds only: runs [play] once with the value of `debug.ctf.autoplay` (for example "solve")
 * after the scene has settled, so the emulator can show a full game without taps.
 */
@Composable
internal fun Autoplay(play: suspend CoroutineScope.(String) -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val debuggable = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!debuggable) return@LaunchedEffect
        val mode = try { Runtime.getRuntime().exec(arrayOf("getprop", "debug.ctf.autoplay")).inputStream.bufferedReader().readText().trim() } catch (_: Throwable) { "" }
        if (mode.isEmpty()) return@LaunchedEffect
        kotlinx.coroutines.delay(3000)
        play(mode)
    }
}
