package com.akifacar.catchthefish.content

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akifacar.catchthefish.game.pbr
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
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize

private const val TAG = "CTF_MENU"
private const val WALL_Z = -1.3f

private val INK = Color(0xFF1B2A44)
private val PAPER = Color(0xF0F6F1E6)
private val AMBER = Color(0xFFF2A93B)
private val DIM = Color(0xFFD9D2C2)
private val BROWN = Color(0xFF7A5A2E)

private fun Entity.moveTo(p: Vector3) { components[TransformComponent::class.java]?.setPosition(p) }

/**
 * Main menu ("Tool Wall"): a wooden wall about 1.3 m away with one shelf per group of techniques.
 * Everything is world-locked and sized for reading at arm's length; each card is one big target.
 */
@Composable
fun MenuStage(onOpen: (Technique) -> Unit) {
    var message by remember { mutableStateOf("Pick a tool from the wall") }
    val root = remember { Entity() }

    fun tap(t: Technique) {
        Log.i(TAG, "tap chapter=${t.chapter} playable=${t.playable}")
        if (t.playable) onOpen(t) else message = "${t.title}: coming soon"
    }

    val decor = remember {
        val wall = ModelEntity(MeshResource.createBox(Vector3(1.75f, 1.3f, 0.03f), 0.03f), woodMaterial()).apply {
            moveTo(Vector3(0f, 1.5f, WALL_Z - 0.03f))
        }
        val sun = Entity().apply {
            components.set(DirectionalLightComponent(Color4(1f, 0.96f, 0.9f, 1f), 1500f, true))
            components[TransformComponent::class.java]?.setEulerAngles(EulerAngles(-35f, 25f, 0f))
        }
        listOf(wall, sun)
    }

    val titleEntity = remember { Entity().apply { moveTo(Vector3(0f, 2.0f, WALL_Z)) } }
    titleEntity.components.set(attachmentPanelComponent(size = panelSize(900.dp, 130.dp)) {
        Column(
            Modifier.fillMaxSize().clip(RoundedCornerShape(36.dp)).background(Color(0xE01B2A44)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("Catch the Fish", fontSize = 46.sp, color = Color.White, fontWeight = FontWeight.Bold)
            Text(message, fontSize = 26.sp, color = Color(0xFFF2D9A6), maxLines = 1)
        }
    })

    val shelfX = mapOf(Shelf.Picture to -0.50f, Shelf.Try to 0f, Shelf.Reason to 0.50f)
    val shelfEntities = remember { Shelf.entries.associateWith { Entity().apply { moveTo(Vector3(shelfX.getValue(it), 1.46f, WALL_Z + 0.02f)) } } }
    Shelf.entries.forEach { shelf ->
        shelfEntities.getValue(shelf).components.set(attachmentPanelComponent(size = panelSize(520.dp, 780.dp)) {
            Column(
                Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(PAPER).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(shelf.title, fontSize = 42.sp, color = INK, fontWeight = FontWeight.Bold)
                Text(shelf.subtitle, fontSize = 26.sp, color = BROWN)
                Spacer(Modifier.height(4.dp))
                Techniques.onShelf(shelf).forEach { t -> TechniqueCard(t) { tap(t) } }
            }
        })
    }

    val introEntity = remember { Entity().apply { moveTo(Vector3(0f, 1.855f, WALL_Z + 0.02f)) } }
    introEntity.components.set(attachmentPanelComponent(size = panelSize(900.dp, 84.dp)) {
        Row(
            Modifier.fillMaxSize().clip(RoundedCornerShape(42.dp)).background(Color(0xF07A5A2E))
                .clickable { tap(Techniques.intro) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text("Start here: How to Solve a Problem", fontSize = 34.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }
    })

    SpatialView { content, _ ->
        decor.forEach { root.addChild(it) }
        root.addChild(titleEntity)
        shelfEntities.values.forEach { root.addChild(it) }
        root.addChild(introEntity)
        content.addEntity(root)
        Log.i(TAG, "menu ready")
    }
}

@Composable
private fun TechniqueCard(t: Technique, onClick: () -> Unit) {
    val bg = if (t.playable) AMBER else DIM
    val fg = if (t.playable) INK else Color(0xFF7B766A)
    Row(
        Modifier.fillMaxWidth().height(68.dp).clip(RoundedCornerShape(18.dp)).background(bg)
            .clickable { onClick() }.padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(if (t.playable) INK else Color(0xFFB9B2A0)), contentAlignment = Alignment.Center) {
            Text(t.chapter.toString(), fontSize = 26.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(t.title, fontSize = 27.sp, color = fg, fontWeight = FontWeight.Bold, maxLines = 1)
            if (!t.playable) Text("Coming soon", fontSize = 20.sp, color = fg)
        }
    }
}
