package com.akifacar.catchthefish.content

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import com.akifacar.catchthefish.game.woodMaterial
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize

internal const val WALL_Z = -1.3f

internal val INK = Color(0xFF1B2A44)
internal val PAPER = Color(0xF0F6F1E6)
internal val AMBER = Color(0xFFF2A93B)
internal val DIM = Color(0xFFD9D2C2)
internal val BROWN = Color(0xFF7A5A2E)

internal fun Entity.moveTo(p: Vector3) { components[TransformComponent::class.java]?.setPosition(p) }

/** The wooden wall every menu-like screen stands on, plus its light. */
internal fun wallEntities(): List<Entity> {
    val wall = ModelEntity(MeshResource.createBox(Vector3(1.75f, 1.3f, 0.03f), 0.03f), woodMaterial()).apply {
        moveTo(Vector3(0f, 1.5f, WALL_Z - 0.03f))
    }
    val sun = Entity().apply {
        components.set(DirectionalLightComponent(Color4(1f, 0.96f, 0.9f, 1f), 1500f, true))
        components[TransformComponent::class.java]?.setEulerAngles(EulerAngles(-35f, 25f, 0f))
    }
    return listOf(wall, sun)
}

/** Dark pill with a title and one subtitle line. */
@Composable
internal fun titlePill(e: Entity, title: String, subtitle: String) {
    e.components.set(attachmentPanelComponent(size = panelSize(900.dp, 130.dp)) {
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxSize().clip(RoundedCornerShape(36.dp)).background(Color(0xE01B2A44)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            Text(title, fontSize = 44.sp, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(subtitle, fontSize = 26.sp, color = Color(0xFFF2D9A6), maxLines = 1)
        }
    })
}

/** Brown pill button, the same look on every screen. */
@Composable
internal fun pillButton(e: Entity, label: String, widthDp: Int, onClick: () -> Unit) {
    e.components.set(attachmentPanelComponent(size = panelSize(widthDp.dp, 84.dp)) {
        Box(
            Modifier.fillMaxSize().clip(RoundedCornerShape(42.dp)).background(Color(0xF07A5A2E)).clickable { onClick() },
            contentAlignment = Alignment.Center,
        ) { Text(label, fontSize = 32.sp, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1) }
    })
}
