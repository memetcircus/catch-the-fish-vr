package com.akifacar.catchthefish.content

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize

private const val TAG = "CTF_INTRO"

/** Chapter 1: Polya's four steps and the Data / Unknown / Condition questions, from the book. */
@Composable
fun IntroStage(onBack: () -> Unit, onPractice: () -> Unit) {
    val root = remember { Entity() }
    val decor = remember { wallEntities() }
    val titleE = remember { Entity().apply { moveTo(Vector3(0f, 2.0f, WALL_Z)) } }
    titlePill(titleE, "How to Solve a Problem", "Four steps, then catch the fish")
    val backE = remember { Entity().apply { moveTo(Vector3(-0.68f, 2.0f, WALL_Z + 0.02f)) } }
    pillButton(backE, "Back", 240) { Log.i(TAG, "back"); onBack() }

    @Composable
    fun card(e: Entity, x: Float, head: String, lines: List<Pair<String, String>>) {
        e.moveTo(Vector3(x, 1.50f, WALL_Z + 0.02f))
        e.components.set(attachmentPanelComponent(size = panelSize(660.dp, 700.dp)) {
            Column(
                Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)).background(PAPER).padding(26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(head, fontSize = 40.sp, color = INK, fontWeight = FontWeight.Bold)
                lines.forEach { (a, b) ->
                    Text(a, fontSize = 32.sp, color = BROWN, fontWeight = FontWeight.Bold)
                    Text(b, fontSize = 27.sp, color = INK)
                }
            }
        })
    }
    val stepsE = remember { Entity() }
    card(stepsE, -0.36f, "Polya's four steps", listOf(
        "1. Understand" to "What is asked? Say it in your own words.",
        "2. Plan" to "Pick a technique that fits the problem.",
        "3. Execute" to "Carry the plan out and check each step.",
        "4. Look back" to "Does the answer fit? Could another way work?",
    ))
    val dataE = remember { Entity() }
    card(dataE, 0.36f, "Understand it first", listOf(
        "Data" to "What is given? Problem 1.1: six chips and six circles.",
        "Unknown" to "What do we look for? Where each chip goes.",
        "Condition" to "What must hold? Use each chip once, every side adds up to 10.",
    ))
    val practiceE = remember { Entity().apply { moveTo(Vector3(0.62f, 2.0f, WALL_Z + 0.02f)) } }
    pillButton(practiceE, "Practice", 300) { Log.i(TAG, "practice"); onPractice() }

    SpatialView { content, _ ->
        decor.forEach { root.addChild(it) }
        listOf(titleE, backE, stepsE, dataE, practiceE).forEach { root.addChild(it) }
        content.addEntity(root)
        Log.i(TAG, "intro ready")
    }
}
