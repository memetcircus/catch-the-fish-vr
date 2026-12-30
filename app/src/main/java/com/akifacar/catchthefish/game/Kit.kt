package com.akifacar.catchthefish.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize

internal val KINK = Color(0xFF1B2A44)
internal val KBROWN = Color(0xFF7A5A2E)
internal val KBLUE = Color(0xFF2E8BF0)
internal val KGREEN = Color(0xFF2E7D46)
internal val KRED = Color(0xFFA8452A)
private const val KZ = -1.3f

private fun Entity.at(p: Vector3) { components[TransformComponent::class.java]?.setPosition(p) }

@Composable
internal fun T(text: String, size: Int = 30, color: Color = KINK, bold: Boolean = false) =
    Text(text, fontSize = size.sp, color = color, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)

@Composable
internal fun Btn(label: String, color: Color = KBROWN, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.height(72.dp).widthIn(min = 90.dp).clip(RoundedCornerShape(36.dp))
            .background(if (enabled) color else Color(0xFFB8B2A5)).clickable(enabled = enabled) { onClick() }.padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) { T(label, 30, Color.White, true) }
}

@Composable
internal fun Gap(h: Int = 12) = Spacer(Modifier.height(h.dp))

/**
 * Shared frame of every interactive chapter: wooden board, status pill, problem card, technique card,
 * Back and Start over buttons, win confetti and a wrong-move shake. The puzzle itself goes into [bench].
 */
@Composable
fun Puzzle(
    id: String, subtitle: String, condition: String, technique: String, tip: String,
    status: String, solved: Boolean, failed: Boolean = false, tries: Int = 0, hint: String? = null,
    onReset: () -> Unit, onMenu: (() -> Unit)?,
    /** 3D pieces placed on the board. When set, the bench panel shrinks to a control strip of [benchHeight] dp at the board's foot. */
    scene: List<Entity> = emptyList(), benchHeight: Int = 700,
    bench: @Composable ColumnScope.() -> Unit,
) {
    val root = remember { Entity() }
    val decor = remember {
        val board = ModelEntity(MeshResource.createBox(Vector3(0.98f, 0.94f, 0.03f), 0.03f), woodMaterial()).apply { at(Vector3(0f, 1.52f, KZ - 0.022f)) }
        val sun = Entity().apply {
            components.set(DirectionalLightComponent(Color4(1f, 0.96f, 0.9f, 1f), 1500f, true))
            components[TransformComponent::class.java]?.setEulerAngles(EulerAngles(-35f, 25f, 0f))
        }
        listOf(board, sun)
    }
    // Panels map about 1 dp to 1 mm here, so a short strip sits just above the board's bottom edge (y = 1.05).
    val benchY = if (benchHeight >= 700) 1.52f else 1.06f + benchHeight / 2000f
    val benchE = remember { Entity().apply { at(Vector3(0f, benchY, KZ + 0.02f)) } }
    val statusE = remember { Entity().apply { at(Vector3(0f, 2.05f, KZ)) } }
    val cardL = remember { Entity().apply { at(Vector3(-0.82f, 1.55f, KZ + 0.05f)) } }
    val cardR = remember { Entity().apply { at(Vector3(0.82f, 1.55f, KZ + 0.05f)) } }
    val menuE = remember { Entity().apply { at(Vector3(-0.82f, 2.05f, KZ + 0.05f)) } }
    val resetE = remember { Entity().apply { at(Vector3(0f, 1.0f, KZ + 0.03f)) } }

    benchE.components.set(attachmentPanelComponent(size = panelSize(1000.dp, benchHeight.dp)) {
        Column(
            Modifier.fillMaxSize().clip(RoundedCornerShape(30.dp)).background(Color(0xF0F6F1E6)).padding(if (benchHeight >= 700) 20.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { bench() }
    })
    statusE.components.set(attachmentPanelComponent(size = panelSize(1000.dp, 84.dp)) {
        val bg = when { solved -> 0xE02E7D46; failed -> 0xE0A8452A; else -> 0xD01B2A44 }
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(42.dp)).background(Color(bg)), contentAlignment = Alignment.Center) {
            Text(status, fontSize = 28.sp, maxLines = 1, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    })
    cardL.components.set(attachmentPanelComponent(size = panelSize(500.dp, 600.dp)) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(Color(0xF0F6F1E6)).padding(26.dp)) {
            T("Problem $id", 42, KINK, true)
            T(subtitle, 30, KBROWN)
            Gap(14)
            T(condition, 28)
        }
    })
    cardR.components.set(attachmentPanelComponent(size = panelSize(500.dp, 600.dp)) {
        Column(Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(Color(0xF0F6F1E6)).padding(26.dp)) {
            T(technique, 40, KINK, true)
            Gap(10)
            T(tip, 28)
            Gap(14)
            T(if (tries == 0) "Tries: none yet" else "Tries: $tries", 28, KBROWN, true)
            if (hint != null && !solved) { Gap(10); T("Hint: $hint", 27, KBLUE, true) }
        }
    })
    resetE.components.set(attachmentPanelComponent(size = panelSize(300.dp, 76.dp)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(38.dp)).background(KBLUE).clickable { onReset() }, contentAlignment = Alignment.Center) {
            T(if (solved || failed) "Play again" else "Start over", 32, Color.White, true)
        }
    })
    if (onMenu != null) menuE.components.set(attachmentPanelComponent(size = panelSize(260.dp, 84.dp)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(42.dp)).background(Color(0xF07A5A2E)).clickable { onMenu() }, contentAlignment = Alignment.Center) {
            T("Back", 34, Color.White, true)
        }
    })
    LaunchedEffect(solved) { if (solved) { Sfx.win(); confetti(root, Vector3(0f, 1.85f, KZ + 0.12f)) } }
    LaunchedEffect(failed) { if (failed) { Sfx.wrong(); shake(root, Vector3.ZERO) } }

    SpatialView { content, _ ->
        decor.forEach { root.addChild(it) }
        scene.forEach { root.addChild(it) }
        listOf(benchE, statusE, cardL, cardR, resetE).forEach { root.addChild(it) }
        if (onMenu != null) root.addChild(menuE)
        content.addEntity(root)
    }
}
