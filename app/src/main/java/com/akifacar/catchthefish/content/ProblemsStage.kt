package com.akifacar.catchthefish.content

import android.util.Log
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize

private const val TAG = "CTF_PROBLEMS"

/** Chapters that have a playable stage for a given problem id. */
private val PLAYABLE_PROBLEMS = setOf("2.1", "3.4", "4.4", "5.1", "6.3", "7.3", "8.4", "9.3", "10.7", "11.4", "12.4", "13.1", "14.5", "15.2", "16.4", "17.2", "18.1", "19.1", "20.2", "21.1", "22.4", "23.1")

/**
 * All problems of one chapter: a list on the left, the chosen problem (text, figure, answer) on the right.
 * [onPlay] starts the playable stage of a problem; [onBack] returns to the Tool Wall.
 */
@Composable
fun ProblemsStage(chapter: Int, onBack: () -> Unit, onPlay: (Problem) -> Unit, onVideo: () -> Unit, initialIndex: Int = 0) {
    val ctx = LocalContext.current
    val problems = remember(chapter) { ProblemBank.forChapter(ctx, chapter) }
    var selected by remember(chapter) { mutableStateOf(problems[initialIndex.coerceIn(problems.indices)]) }
    var showAnswer by remember(chapter) { mutableStateOf(false) }
    val figure = remember(selected.id) { ProblemBank.figure(ctx, selected) }

    val root = remember { Entity() }
    val decor = remember { wallEntities() }
    val titleE = remember { Entity().apply { moveTo(Vector3(0f, 2.0f, WALL_Z)) } }
    titlePill(titleE, Techniques.titleOf(chapter), "Chapter $chapter  -  ${problems.size} problems")
    val backE = remember { Entity().apply { moveTo(Vector3(-0.68f, 2.0f, WALL_Z + 0.02f)) } }
    pillButton(backE, "Back", 240) { Log.i(TAG, "back"); onBack() }

    val musicE = remember { Entity().apply { moveTo(Vector3(0.70f, 2.0f, WALL_Z + 0.02f)) } }
    pillButton(musicE, if (Ambient.on) "Music: On" else "Music: Off", 280) { Ambient.toggle() }

    val listE = remember { Entity().apply { moveTo(Vector3(-0.60f, 1.47f, WALL_Z + 0.02f)) } }
    listE.components.set(attachmentPanelComponent(size = panelSize(520.dp, 840.dp)) {
        Column(
            Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(PAPER).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            problems.forEach { p ->
                val on = p.id == selected.id
                Row(
                    Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(16.dp))
                        .background(if (on) AMBER else DIM)
                        .clickable { selected = p; showAnswer = false; Log.i(TAG, "select ${p.id}") }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(p.id, fontSize = 28.sp, color = INK, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.padding(start = 10.dp))
                    Text(p.snippet, fontSize = 20.sp, color = INK, maxLines = 2)
                }
            }
        }
    })

    val detailE = remember { Entity().apply { moveTo(Vector3(0.28f, 1.47f, WALL_Z + 0.02f)) } }
    detailE.components.set(attachmentPanelComponent(size = panelSize(1000.dp, 840.dp)) {
        Column(
            Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(PAPER).padding(26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Problem ${selected.id}", fontSize = 40.sp, color = INK, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    Modifier.height(72.dp).weight(1f).clip(RoundedCornerShape(36.dp)).background(BROWN)
                        .clickable { showAnswer = !showAnswer },
                    contentAlignment = Alignment.Center,
                ) { Text(if (showAnswer) "Hide answer" else "Show answer", fontSize = 28.sp, color = Color.White, fontWeight = FontWeight.Bold) }
                if (chapter in CHAPTERS_WITH_VIDEO) {
                    Box(
                        Modifier.height(72.dp).weight(1f).clip(RoundedCornerShape(36.dp)).background(Color(0xFF3E7D5A))
                            .clickable { Log.i(TAG, "video"); onVideo() },
                        contentAlignment = Alignment.Center,
                    ) { Text("Watch video", fontSize = 28.sp, color = Color.White, fontWeight = FontWeight.Bold) }
                }
                if (selected.id in PLAYABLE_PROBLEMS) {
                    Box(
                        Modifier.height(72.dp).weight(1f).clip(RoundedCornerShape(36.dp)).background(Color(0xFF2E8BF0))
                            .clickable { Log.i(TAG, "play ${selected.id}"); onPlay(selected) },
                        contentAlignment = Alignment.Center,
                    ) { Text("Play this puzzle", fontSize = 28.sp, color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
            Text(selected.body.replace('\n', ' '), fontSize = 26.sp, color = INK, maxLines = 9)
            if (showAnswer) {
                Text("Answer", fontSize = 28.sp, color = BROWN, fontWeight = FontWeight.Bold)
                Text(selected.answer.ifBlank { "No answer text yet." }, fontSize = 24.sp, color = INK, maxLines = 8)
            } else if (figure != null) {
                Image(
                    bitmap = figure.asImageBitmap(), contentDescription = "Figure of problem ${selected.id}",
                    modifier = Modifier.fillMaxWidth().height(280.dp), contentScale = ContentScale.Fit,
                )
            }
        }
    })

    SpatialView { content, _ ->
        decor.forEach { root.addChild(it) }
        listOf(titleE, backE, musicE, listE, detailE).forEach { root.addChild(it) }
        content.addEntity(root)
        Log.i(TAG, "problems ready chapter=$chapter count=${problems.size}")
    }
}
