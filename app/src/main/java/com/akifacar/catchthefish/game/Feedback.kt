package com.akifacar.catchthefish.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlinx.coroutines.delay
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Small synthesized sound effects, so the game needs no audio assets. */
object Sfx {
    private const val RATE = 44100

    private fun tone(freqs: List<Pair<Float, Int>>, volume: Float, decay: Float): ShortArray {
        val out = ArrayList<Short>()
        for ((f, ms) in freqs) {
            val n = RATE * ms / 1000
            for (i in 0 until n) {
                val t = i.toFloat() / RATE
                val env = exp(-decay * t) * minOf(1f, i / 200f)
                val s = sin(2 * PI * f * t) + 0.3 * sin(4 * PI * f * t)
                out.add((s * env * volume * Short.MAX_VALUE / 1.3).toInt().toShort())
            }
        }
        return out.toShortArray()
    }

    private fun play(pcm: ShortArray) = thread(isDaemon = true) {
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(pcm.size * 1000L / RATE + 100)
            track.release()
        } catch (_: Throwable) { }
    }

    private val snapPcm by lazy { tone(listOf(1320f to 60), 0.35f, 40f) }
    private val sideOkPcm by lazy { tone(listOf(880f to 90, 1175f to 140), 0.35f, 8f) }
    private val wrongPcm by lazy { tone(listOf(330f to 140, 262f to 220), 0.4f, 6f) }
    private val winPcm by lazy { tone(listOf(523f to 110, 659f to 110, 784f to 110, 1047f to 420), 0.45f, 3f) }

    fun snap() = play(snapPcm)
    fun sideOk() = play(sideOkPcm)
    fun wrong() = play(wrongPcm)
    fun win() = play(winPcm)
}

private fun Entity.tf() = components[TransformComponent::class.java]

/** Scale "pop" when a chip lands in a slot: 1.18 -> 1.0 with an ease-out. */
suspend fun pop(e: Entity) {
    val steps = 10
    for (i in 0..steps) {
        val k = 1f - i / steps.toFloat()
        val s = 1f + 0.18f * k * k
        e.tf()?.setScaleVector(Vector3(s, s, s))
        delay(16)
    }
}

/** Decaying horizontal shake around [base]. Used for a wrong full board. */
suspend fun shake(e: Entity, base: Vector3, amp: Float = 0.012f, ms: Int = 450) {
    val frames = ms / 16
    for (i in 0 until frames) {
        val k = 1f - i / frames.toFloat()
        val x = (sin(i * 1.9) * amp * k * k).toFloat()
        e.tf()?.setPosition(Vector3(base.x + x, base.y, base.z))
        delay(16)
    }
    e.tf()?.setPosition(base)
}

private val CONFETTI_COLORS = listOf(
    Color4(0.96f, 0.33f, 0.36f, 1f), Color4(1f, 0.78f, 0.2f, 1f), Color4(0.27f, 0.75f, 0.45f, 1f),
    Color4(0.25f, 0.6f, 0.95f, 1f), Color4(0.7f, 0.45f, 0.95f, 1f), Color4(1f, 0.55f, 0.2f, 1f),
)

/**
 * Confetti burst: thin coloured flakes thrown up and toward the player from [origin],
 * falling under gravity with spin and air drag, then removed.
 */
suspend fun confetti(parent: Entity, origin: Vector3, count: Int = 90, seconds: Float = 3.2f) {
    val mats = CONFETTI_COLORS.map { c -> UnlitMaterial.create().apply { setBaseColor(c) } }
    val mesh = MeshResource.createBox(Vector3(0.022f, 0.012f, 0.002f), 0f)
    class P(val e: Entity, var p: Vector3, var v: Vector3, val spin: Vector3, var rot: Vector3)
    val ps = List(count) {
        val e = ModelEntity(mesh, mats[it % mats.size])
        val v = Vector3(Random.nextFloat() * 1.6f - 0.8f, 0.7f + Random.nextFloat() * 1.0f, 0.15f + Random.nextFloat() * 0.45f)
        val p = Vector3(origin.x + Random.nextFloat() * 0.6f - 0.3f, origin.y, origin.z)
        val spin = Vector3(Random.nextFloat() * 720 - 360, Random.nextFloat() * 720 - 360, Random.nextFloat() * 720 - 360)
        parent.addChild(e)
        P(e, p, v, spin, Vector3(Random.nextFloat() * 360, Random.nextFloat() * 360, 0f))
    }
    val dt = 1f / 60f
    var t = 0f
    while (t < seconds) {
        for (q in ps) {
            q.v = Vector3(q.v.x * 0.985f, (q.v.y - 2.4f * dt) * 0.985f, q.v.z * 0.985f)
            // flakes flutter: cap fall speed
            if (q.v.y < -0.45f) q.v = Vector3(q.v.x + (Random.nextFloat() - 0.5f) * 0.05f, -0.45f, q.v.z)
            q.p = Vector3(q.p.x + q.v.x * dt, q.p.y + q.v.y * dt, q.p.z + q.v.z * dt)
            q.rot = Vector3(q.rot.x + q.spin.x * dt, q.rot.y + q.spin.y * dt, q.rot.z + q.spin.z * dt)
            q.e.tf()?.setPosition(q.p)
            q.e.tf()?.setEulerAngles(EulerAngles(q.rot.x, q.rot.y, q.rot.z))
            if (t > seconds - 0.6f) { val s = (seconds - t) / 0.6f; q.e.tf()?.setScaleVector(Vector3(s, s, s)) }
        }
        delay(16)
        t += dt
    }
    ps.forEach { it.e.removeFromParent() }
}

/** Latest tween ticket per entity, so a new move on an entity stops any older, still-running one. */
private val tweenTickets = java.util.WeakHashMap<Entity, Int>()

/** Ease-out move from the entity's current position to [to]. */
suspend fun tweenTo(e: Entity, to: Vector3, ms: Int = 260) {
    val ticket = synchronized(tweenTickets) { ((tweenTickets[e] ?: 0) + 1).also { tweenTickets[e] = it } }
    val from = e.tf()?.position ?: return
    val frames = maxOf(1, ms / 16)
    for (i in 1..frames) {
        if (synchronized(tweenTickets) { tweenTickets[e] } != ticket) return
        val t = i / frames.toFloat()
        val k = 1f - (1f - t) * (1f - t) * (1f - t)
        e.tf()?.setPosition(Vector3(from.x + (to.x - from.x) * k, from.y + (to.y - from.y) * k, from.z + (to.z - from.z) * k))
        delay(16)
    }
}

fun Entity.setScale(s: Float) { tf()?.setScaleVector(Vector3(s, s, s)) }
