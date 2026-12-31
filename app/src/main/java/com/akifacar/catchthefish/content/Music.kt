package com.akifacar.catchthefish.content

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

/**
 * Calm background pad, synthesized in code (no audio files, no licensing questions).
 * Four soft chords of 8 s fade in and out. It plays once per screen, not in a loop.
 */
object Ambient {
    private const val RATE = 22050
    private const val CHORD_SEC = 8

    var on by mutableStateOf(true)
        private set

    private var track: AudioTrack? = null

    private val chords = listOf(
        listOf(130.81f, 164.81f, 196.00f, 246.94f), // C E G B
        listOf(110.00f, 130.81f, 164.81f, 196.00f), // A C E G
        listOf(87.31f, 110.00f, 130.81f, 164.81f),  // F A C E
        listOf(98.00f, 123.47f, 146.83f, 164.81f),  // G B D E
    )

    private val pcm: ShortArray by lazy {
        val n = RATE * CHORD_SEC
        val out = ShortArray(n * chords.size)
        chords.forEachIndexed { c, notes ->
            for (i in 0 until n) {
                val t = i.toFloat() / RATE
                val fade = sin(PI * i / n).toFloat()
                val env = fade * fade
                var s = 0f
                for ((k, f) in notes.withIndex()) {
                    val trem = 0.85f + 0.15f * sin(2 * PI * (0.11 + 0.03 * k) * t).toFloat()
                    s += (sin(2 * PI * f * t) + 0.25 * sin(4 * PI * f * t)).toFloat() * trem
                }
                out[c * n + i] = (s / notes.size * env * 0.5f * Short.MAX_VALUE).toInt().toShort()
            }
        }
        out
    }

    fun start() {
        if (!on || track != null) return
        thread(isDaemon = true) {
            try {
                val data = pcm
                val t = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(data.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                t.write(data, 0, data.size)
                // plays once (32 s) and stops; a pad that loops forever gets tiring
                t.setVolume(0.35f)
                synchronized(this) { if (on && track == null) { track = t; t.play() } else t.release() }
            } catch (_: Throwable) { }
        }
    }

    fun stop() = synchronized(this) {
        track?.let { try { it.stop(); it.release() } catch (_: Throwable) { } }
        track = null
    }

    fun toggle() { on = !on; if (on) start() else stop() }
}
