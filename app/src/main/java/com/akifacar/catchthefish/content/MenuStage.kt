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
import androidx.compose.runtime.remember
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



/**
 * Main menu ("Tool Wall"): a wooden wall about 1.3 m away with one shelf per group of techniques.
 * Everything is world-locked and sized for reading at arm's length; each card is one big target.
 */
@Composable
fun MenuStage(onOpen: (Technique) -> Unit) {
    val message = "Pick a tool from the wall"
    val root = remember { Entity() }

    fun tap(t: Technique) {
        Log.i(TAG, "tap chapter=${t.chapter} playable=${t.playable}")
        onOpen(t)
    }

    val decor = remember { wallEntities() }
    val koiContext = androidx.compose.ui.platform.LocalContext.current
    val school = remember { koiSchool(koiContext) }
    KoiSwim(school)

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

    val ctx = androidx.compose.ui.platform.LocalContext.current
    val counts = remember { ProblemBank.load(ctx).groupingBy { it.chapter }.eachCount() }
    val shelfX = mapOf(Shelf.Picture to -0.50f, Shelf.Try to 0f, Shelf.Reason to 0.50f)
    // Panels taller than about 720 dp get cut off at the bottom, so the shelves stay at 700 dp.
    // The shelves stand off the wall in wooden frames, the side ones turned toward the player.
    val frameM = remember { pbr(0.36f, 0.24f, 0.13f, 0.6f) }
    val shelfEntities = remember {
        Shelf.entries.associateWith { s ->
            val x = shelfX.getValue(s)
            Entity().apply {
                moveTo(Vector3(x * 1.04f, 1.44f, WALL_Z + if (x == 0f) 0.08f else 0.12f))
                components[TransformComponent::class.java]?.setEulerAngles(EulerAngles(0f, -x * 28f, 0f))
                addChild(ModelEntity(MeshResource.createBox(Vector3(0.55f, 0.73f, 0.05f), 0.02f), frameM).apply { moveTo(Vector3(0f, 0f, -0.03f)) })
            }
        }
    }
    Shelf.entries.forEach { shelf ->
        shelfEntities.getValue(shelf).components.set(attachmentPanelComponent(size = panelSize(520.dp, 700.dp)) {
            Column(
                Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(PAPER).padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(shelf.title, fontSize = 40.sp, color = INK, fontWeight = FontWeight.Bold)
                Text(shelf.subtitle, fontSize = 24.sp, color = BROWN)
                Spacer(Modifier.height(2.dp))
                Techniques.onShelf(shelf).forEach { t -> TechniqueCard(t, counts[t.chapter] ?: 0) { tap(t) } }
            }
        })
    }

    val musicE = remember { Entity().apply { moveTo(Vector3(0.70f, 2.0f, WALL_Z + 0.02f)) } }
    pillButton(musicE, if (Ambient.on) "Music: On" else "Music: Off", 280) { Ambient.toggle() }

    val introEntity = remember { Entity().apply { moveTo(Vector3(0f, 1.855f, WALL_Z + 0.02f)) } }
    introEntity.components.set(attachmentPanelComponent(size = panelSize(900.dp, 84.dp)) {
        Row(
            Modifier.fillMaxSize().clip(RoundedCornerShape(42.dp)).background(Color(0xF07A5A2E))
                .clickable { tap(Techniques.intro) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text("Start here: How to Solve a Problem  (${counts[1] ?: 0})", fontSize = 34.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }
    })

    SpatialView { content, _ ->
        decor.forEach { root.addChild(it) }
        school.forEach { root.addChild(it.root) }
        root.addChild(titleEntity)
        shelfEntities.values.forEach { root.addChild(it) }
        root.addChild(introEntity)
        root.addChild(musicE)
        content.addEntity(root)
        Log.i(TAG, "menu ready")
    }
}

@Composable
private fun TechniqueCard(t: Technique, count: Int, onClick: () -> Unit) {
    // Every chapter with a game opens it directly (see GAME_OF_CHAPTER); Guess and Test stays highlighted as the first one.
    val playable = t.playable || t.chapter in GAME_OF_CHAPTER
    val bg = if (t.playable) AMBER else DIM
    val fg = if (playable) INK else Color(0xFF7B766A)
    Row(
        Modifier.fillMaxWidth().height(62.dp).clip(RoundedCornerShape(18.dp)).background(bg)
            .clickable { onClick() }.padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(if (playable) INK else Color(0xFFB9B2A0)), contentAlignment = Alignment.Center) {
            Text(t.chapter.toString(), fontSize = 24.sp, color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(t.title, fontSize = 25.sp, color = fg, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(if (playable) "Playable  -  $count problems" else "$count problems", fontSize = 18.sp, color = fg)
        }
    }
}
