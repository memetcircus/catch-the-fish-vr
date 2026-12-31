package com.akifacar.catchthefish.content

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akifacar.catchthefish.game.Panel
import com.akifacar.catchthefish.game.bPut
import com.akifacar.catchthefish.game.bRot
import com.akifacar.catchthefish.game.bScale
import com.akifacar.catchthefish.game.pbr
import com.akifacar.catchthefish.game.woodMaterial
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.VideoPlayerComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.LoadType
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.ecs.resource.VideoMaterial
import com.pico.spatial.core.ecs.video.CypressMediaPlayer
import com.pico.spatial.core.ecs.video.CypressMediaPlayerCallback
import com.pico.spatial.core.ecs.video.CypressMediaPlayerErrorCode
import com.pico.spatial.core.ecs.video.VideoDimensionMode
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Text

/*
 * Shared pieces of the chapter 1 experience ("How to Solve a Problem?"), built from the book's own assets in
 * assets/book1: section images, short videos and section music from the iBook export, and the notebook art of
 * its Interactive 1.1 widget.
 *
 * Layout of every station (the player stands still, the scene is placed around them):
 *  - a koi banner and the section title high up at the back, the section's picture or video in a frame behind,
 *  - the book page on the left, turned toward the player, paged without scrolling,
 *  - a wooden table in the middle with the activity on it, its controls on the right,
 *  - a slim navigation strip at the front edge of the table.
 */

private const val TAG = "CTF_BOOK1"
internal const val B1 = "book1"

internal val SKY = Color(0xFF2E6FC0)
internal val PEN = Color(0xFF1F5FA8)     // the blue "handwriting" of the book's notebook widgets
internal val OKG = Color(0xFF2F8F4E)
internal val BADR = Color(0xFFB3402A)

/** Section music and one-shot sounds from the book (AAC in assets/book1), played once like in the book (not looped). Honours the menu's Music switch. */
internal object BookMusic {
    private var player: MediaPlayer? = null
    private var current: String? = null

    fun play(ctx: Context, name: String, loop: Boolean = false, volume: Float = 0.45f) {
        if (current == name && player != null) return
        stop()
        current = name
        if (!Ambient.on) return
        player = open(ctx, name)?.apply {
            isLooping = loop; setVolume(volume, volume)
            // when the piece ends, free it so the same section can play it again on the next visit
            if (!loop) setOnCompletionListener { mp -> if (player === mp) { player = null; current = null }; mp.release() }
            start()
        }
        Log.i(TAG, "music $name ${if (player != null) "playing" else "failed"}")
    }

    fun sfx(ctx: Context, name: String, volume: Float = 0.8f) {
        if (!Ambient.on) return
        open(ctx, name)?.apply { setVolume(volume, volume); setOnCompletionListener { it.release() }; start() }
    }

    fun stop() {
        player?.let { try { it.stop(); it.release() } catch (_: Throwable) { } }
        player = null; current = null
    }

    private fun open(ctx: Context, name: String): MediaPlayer? = try {
        val fd = ctx.assets.openFd("$B1/$name.m4a")
        MediaPlayer().apply { setDataSource(fd.fileDescriptor, fd.startOffset, fd.length); fd.close(); prepare() }
    } catch (t: Throwable) { Log.w(TAG, "audio $name failed: $t"); null }
}

private val bitmaps = HashMap<String, ImageBitmap?>()

/** A book picture from assets/book1 for a Compose panel (cached). */
internal fun bookBitmap(ctx: Context, name: String): ImageBitmap? = bitmaps.getOrPut(name) {
    try { ctx.assets.open("$B1/$name").use(BitmapFactory::decodeStream)?.asImageBitmap() } catch (t: Throwable) { Log.w(TAG, "image $name failed: $t"); null }
}

internal fun at(x: Float, y: Float, z: Float, pitch: Float = 0f, yaw: Float = 0f) = Entity().apply { bPut(Vector3(x, y, z)); if (pitch != 0f || yaw != 0f) bRot(pitch, yaw, 0f) }

/** A flat picture in the scene ([w] x [h] metres), unlit so it shows its own colours. */
internal fun imagePlane(file: String, w: Float, h: Float): Entity {
    val m = UnlitMaterial.create(BlendingMode.OPAQUE).apply {
        setBaseColor(Color4(1f, 1f, 1f, 1f))
        try { setBaseColorTexture(TextureResource.load("$B1/$file", LoadType.FROM_ASSETS)) } catch (t: Throwable) { Log.w(TAG, "texture $file failed: $t"); setBaseColor(Color4(0.3f, 0.4f, 0.5f, 1f)) }
    }
    return ModelEntity(MeshResource.createPlane(w, h, 0f), m)
}

/** A picture in a wooden frame, standing at [pos]. */
internal fun framedPicture(file: String, w: Float, h: Float, pos: Vector3, yaw: Float = 0f, border: Float = 0.04f): Entity =
    Entity().apply {
        bPut(pos); if (yaw != 0f) bRot(0f, yaw, 0f)
        addChild(ModelEntity(MeshResource.createBox(Vector3(w + border * 2, h + border * 2, 0.03f), 0.01f), woodMaterial(0.8f)).apply { bPut(Vector3(0f, 0f, -0.018f)) })
        addChild(imagePlane(file, w, h))
    }

/** A looping silent video from assets/book1 on a [w] x [h] screen. Returns the screen entity; the player is closed with the composable. */
@Composable
internal fun videoScreen(name: String, w: Float, h: Float, pos: Vector3, pitch: Float = 0f, yaw: Float = 0f, framed: Boolean = true): Entity {
    val ctx = LocalContext.current
    val player = remember(name) { CypressMediaPlayer() }
    val screen = remember(name) {
        Entity().apply {
            bPut(pos); if (pitch != 0f || yaw != 0f) bRot(pitch, yaw, 0f)
            components.set(VideoPlayerComponent(player, MeshResource.createPlane(w, h, 0f), VideoMaterial(BlendingMode.OPAQUE, VideoDimensionMode.MONO, MaterialCullingMode.NONE, Color4(1f, 1f, 1f, 1f))))
            if (framed) addChild(ModelEntity(MeshResource.createBox(Vector3(w + 0.08f, h + 0.08f, 0.03f), 0.01f), woodMaterial(0.8f)).apply { bPut(Vector3(0f, 0f, -0.02f)) })
        }
    }
    DisposableEffect(name) { onDispose { try { player.stop(); player.close() } catch (_: Throwable) { } } }
    LaunchedEffect(name) {
        try {
            player.registerCypressMediaPlayerCallback(object : CypressMediaPlayerCallback {
                override fun onPrepared() { player.play() }
                override fun onStarted() {}
                override fun onPaused() {}
                override fun onStopped() {}
                override fun onCompleted() {}
                override fun onSeekToCompleted() {}
                override fun onError(code: CypressMediaPlayerErrorCode) { Log.w(TAG, "video $name error $code") }
                override fun onVideoSizeChanged(w: Int, h: Int) {}
            })
            player.setDataSource(ctx.assets.openFd("$B1/$name.mp4"))
            player.setLoop(true)
            player.prepareAsync()
        } catch (t: Throwable) { Log.w(TAG, "video $name failed: $t") }
    }
    return screen
}

/** Warm light from the upper left, the same in every station. */
internal fun stationLight() = Entity().apply {
    components.set(DirectionalLightComponent(Color4(1f, 0.96f, 0.9f, 1f), 1500f, true))
    components[TransformComponent::class.java]?.setEulerAngles(EulerAngles(-40f, 25f, 0f))
}

/**
 * One "window" in front of the player, following the PICO OS 6 design guidelines: every panel stands on the same
 * depth plane (different depths make the eyes refocus and push content into the background), the core content stays
 * inside about +-33 degrees across and +-20 degrees up and down, and panels sit about 56 dp (4 cm) apart.
 * The section's picture or video is a small header right above the two panels with the title bar over its top edge;
 * the book page (left) and the question (right) are the two big equal panels, 620 x 700 dp scaled by [PANEL_K].
 */
internal const val PANEL_Z = -1.22f   // TABLE_Z - 0.17: on the back of the table, right behind the pieces
internal const val PANEL_K = 1.4f
internal const val PANEL_HALF_GAP = 0.375f
internal const val PANEL_Y = 1.40f    // centre below eye height; the bottom edge clears the table pieces
internal const val PANEL_TOP = 1.77f  // PANEL_Y + half the scaled height
internal const val BACK_K = 0.30f
internal const val BACK_Z = PANEL_Z
internal const val BACK_Y = 1.94f     // PANEL_TOP + 4 cm + half the tallest picture (0.84 m x BACK_K)

/**
 * Legibility rule for every chapter 1 screen: text must be at least about 1 degree tall where the player stands,
 * so a font needs at least 24 sp x distance (m) / panel scale. The station panels (scale 1.4, about 1.3 m away)
 * keep body text at 23 sp or more; the plaque and the navigation bars are scaled by [NAV_K].
 */
internal const val NAV_K = 1.25f

/** The wooden activity table in front of the player (top surface at [TABLE_Y]). */
internal const val TABLE_Y = 0.95f
internal const val TABLE_Z = -1.05f
internal fun table(): List<Entity> {
    val top = ModelEntity(MeshResource.createBox(Vector3(1.16f, 0.04f, 0.62f), 0.012f), woodMaterial()).apply { bPut(Vector3(0f, TABLE_Y - 0.02f, TABLE_Z)) }
    val legM = pbr(0.30f, 0.20f, 0.11f, 0.7f)
    val legs = listOf(-0.52f, 0.52f).flatMap { x -> listOf(-0.26f, 0.26f).map { dz -> ModelEntity(MeshResource.createBox(Vector3(0.05f, TABLE_Y - 0.04f, 0.05f), 0.01f), legM).apply { bPut(Vector3(x, (TABLE_Y - 0.04f) / 2, TABLE_Z + dz)) } } }
    return listOf(top) + legs
}

// ---- Compose pieces -------------------------------------------------------------------------------------------

@Composable
internal fun BT(text: String, size: Int = 28, color: Color = INK, bold: Boolean = false, italic: Boolean = false) =
    Text(text, fontSize = size.sp, color = color, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, lineHeight = (size * 1.35f).sp)

/** A big rounded button (at least 64 dp tall, per the VR target guidance). */
@Composable
internal fun BBtn(label: String, color: Color = BROWN, enabled: Boolean = true, size: Int = 26, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(66.dp).clip(RoundedCornerShape(33.dp)).background(if (enabled) color else Color(0xFFBDB6A8))
            .clickable(enabled = enabled) { onClick() }.padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) { BT(label, size, Color.White, true) }
}

/** Paper card used for the book page and the activity controls. */
@Composable
internal fun Paper(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(30.dp)).background(PAPER).padding(26.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)

/** One page of book text: short paragraphs, the page's picture (optional) and page turning without a scroll bar. */
@Composable
internal fun BookPage(section: String, pages: List<BookText>, page: Int, onPage: (Int) -> Unit) {
    val ctx = LocalContext.current
    val p = pages[page.coerceIn(0, pages.size - 1)]
    Paper {
        BT(section, 22, BROWN, true)
        BT(p.head, 36, INK, true)
        p.picture?.let { pic -> bookBitmap(ctx, pic)?.let { Image(it, null, Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop) } }
        p.lines.forEach { l -> if (l.startsWith("\"")) BT(l, 27, PEN, true, italic = true) else BT(l, 26) }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            BBtn("<", enabled = page > 0, size = 30) { onPage(page - 1) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.indices.forEach { i -> Box(Modifier.size(14.dp).clip(CircleShape).background(if (i == page) BROWN else Color(0xFFD6CDBB))) }
            }
            BBtn(">", enabled = page < pages.size - 1, size = 30) { onPage(page + 1) }
        }
        p.source?.let { BT(it, 19, Color(0xFF8A8172)) }
    }
}

/** A page of the book: a heading, 1-4 short paragraphs in the book's words, optional picture and reference. */
internal data class BookText(val head: String, val lines: List<String>, val picture: String? = null, val source: String? = null)

/**
 * The frame every chapter 1 section shares: banner, title, picture or video behind, book page on the left,
 * table in the middle, activity controls on the right, navigation strip in front.
 */
@Composable
internal fun Station(
    number: Int, title: String, banner: String, backdrop: Entity, pages: List<BookText>, music: String,
    done: Boolean, onPond: () -> Unit, onNext: (() -> Unit)?, scene: List<Entity>,
    /** Both panels stand on the back of the table, right behind the pieces; [sideX] is each panel's distance from the middle. */
    panelsZ: Float = PANEL_Z, sideX: Float = PANEL_HALF_GAP,
    controls: @Composable ColumnScope.() -> Unit,
) {
    val ctx = LocalContext.current
    val root = remember { Entity() }
    val light = remember { stationLight() }
    val tableE = remember { table() }
    // A small wooden plaque on top of the picture frame names the section; the side panels stand on an arc around
    // the player at eye height.
    val titleE = remember { at(0f, BACK_Y + 0.14f, panelsZ + 0.02f).apply { bScale(NAV_K) } }
    val pageE = remember { at(-sideX, PANEL_Y, panelsZ).apply { bScale(PANEL_K) } }
    val ctrlE = remember { at(sideX, PANEL_Y, panelsZ).apply { bScale(PANEL_K) } }
    val navE = remember { at(0f, TABLE_Y + 0.02f, TABLE_Z + 0.37f, pitch = -62f).apply { bScale(NAV_K) } }
    var page by remember { mutableStateOf(0) }
    LaunchedEffect(music) { BookMusic.play(ctx, music) }

    titleE.Plaque("$number", title, number)
    pageE.Panel(620, 700) { BookPage("Section $number  -  from the book", pages, page) { page = it } }
    ctrlE.Panel(620, 700) { Paper(controls) }
    navE.Panel(760, 96) {
        Row(Modifier.fillMaxSize().clip(RoundedCornerShape(48.dp)).background(Color(0xE01B2A44)).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            BBtn("Pond", SKY) { onPond() }
            Spacer(Modifier.width(14.dp))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center) { BT(if (done) "Section $number done" else "Section $number of 6", 24, Color.White, true) }
            if (onNext != null) BBtn("Next section", if (done) OKG else BROWN) { onNext() }
        }
    }

    com.pico.spatial.ui.foundation.content.SpatialView { content, _ ->
        root.addChild(light)
        tableE.forEach { root.addChild(it) }
        listOf(titleE, backdrop, pageE, ctrlE, navE).forEach { root.addChild(it) }
        scene.forEach { root.addChild(it) }
        content.addEntity(root)
        Log.i(TAG, "station $number ready")
    }
}

/** A tappable label floating at a 3D spot (used as the tap target of table pieces). */
@Composable
internal fun Entity.Tag(text: String, w: Int, h: Int, bg: Color, fg: Color = Color.White, size: Int = 22, onTap: (() -> Unit)? = null) = Panel(w, h) {
    Box(
        Modifier.fillMaxSize().clip(RoundedCornerShape((h / 2).dp)).background(bg).let { if (onTap != null) it.clickable { onTap() } else it },
        contentAlignment = Alignment.Center,
    ) { if (text.isNotEmpty()) Text(text, fontSize = size.sp, color = fg, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, lineHeight = (size * 1.2f).sp, modifier = Modifier.padding(horizontal = 10.dp)) }
}

/**
 * A small wooden name plaque (like a museum label) that sits on a picture frame: a round [badge], the [title], and
 * six progress dots when [section] is 1-6 (0 = none).
 */
@Composable
internal fun Entity.Plaque(badge: String, title: String, section: Int = 0) = Panel(760, 90) {
    Row(
        Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(Color(0xF2654A26)).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(68.dp).clip(CircleShape).background(Color(0xFFF2A93B)), contentAlignment = Alignment.Center) {
            Text(badge, fontSize = 34.sp, color = INK, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(14.dp))
        Text(title, fontSize = 28.sp, color = Color(0xFFFFF6E4), fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
        if (section > 0) Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            (1..6).forEach { i -> Box(Modifier.size(16.dp).clip(CircleShape).background(when { i == section -> Color(0xFFF2A93B); i < section -> Color(0xFFD9CBB0); else -> Color(0x55FFFFFF) })) }
        }
    }
}

