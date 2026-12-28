package com.akifacar.catchthefish.content

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.VideoPlayerComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.VideoMaterial
import com.pico.spatial.core.ecs.video.VideoDimensionMode
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.ecs.video.CypressMediaPlayer
import com.pico.spatial.core.ecs.video.CypressMediaPlayerCallback
import com.pico.spatial.core.ecs.video.CypressMediaPlayerErrorCode
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView

private const val TAG = "CTF_VIDEO"

/** Chapters that have a bundled video (assets/videos/<chapter>.mp4, our own animation). */
val CHAPTERS_WITH_VIDEO = setOf(2)

/** Plays the chapter video on a screen in front of the wall. The background music pauses meanwhile. */
@Composable
fun VideoStage(chapter: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val root = remember { Entity() }
    val decor = remember { wallEntities() }
    val titleE = remember { Entity().apply { moveTo(Vector3(0f, 2.0f, WALL_Z)) } }
    titlePill(titleE, Techniques.titleOf(chapter), "Watch and listen")
    val backE = remember { Entity().apply { moveTo(Vector3(-0.68f, 2.0f, WALL_Z + 0.02f)) } }
    val openedAt = remember { System.currentTimeMillis() }
    // Ignore a Back press in the first seconds: the emulator injects a stray tap right after launch.
    pillButton(backE, "Back", 240) {
        if (System.currentTimeMillis() - openedAt > 8000) { Log.i(TAG, "back"); onBack() } else Log.i(TAG, "back ignored (just opened)")
    }

    val player = remember { CypressMediaPlayer() }
    val screen = remember {
        Entity().apply {
            moveTo(Vector3(0f, 1.45f, WALL_Z + 0.05f))
            components.set(VideoPlayerComponent(player, MeshResource.createPlane(1.2f, 0.9f, 0f), VideoMaterial(BlendingMode.OPAQUE, VideoDimensionMode.MONO, MaterialCullingMode.NONE, Color4(1f, 1f, 1f, 1f))))
        }
    }
    DisposableEffect(Unit) {
        Ambient.stop()
        onDispose {
            try { player.stop(); player.close() } catch (_: Throwable) { }
            Ambient.start()
        }
    }
    LaunchedEffect(Unit) {
        try {
            player.registerCypressMediaPlayerCallback(object : CypressMediaPlayerCallback {
                override fun onPrepared() { Log.i(TAG, "prepared ${player.getVideoWidth()}x${player.getVideoHeight()}"); player.play() }
                override fun onStarted() { Log.i(TAG, "started") }
                override fun onPaused() {}
                override fun onStopped() {}
                override fun onCompleted() { Log.i(TAG, "completed") }
                override fun onSeekToCompleted() {}
                override fun onError(code: CypressMediaPlayerErrorCode) { Log.w(TAG, "error $code") }
                override fun onVideoSizeChanged(w: Int, h: Int) { Log.i(TAG, "size ${w}x$h") }
            })
            player.setDataSource(ctx.assets.openFd("videos/$chapter.mp4"))
            player.setLoop(true)
            player.prepareAsync()
        } catch (t: Throwable) { Log.w(TAG, "video failed: $t") }
    }

    SpatialView { content, _ ->
        decor.forEach { root.addChild(it) }
        listOf(titleE, backE, screen).forEach { root.addChild(it) }
        content.addEntity(root)
        Log.i(TAG, "video stage ready chapter=$chapter")
    }
}
