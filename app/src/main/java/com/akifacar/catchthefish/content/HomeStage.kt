package com.akifacar.catchthefish.content

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.akifacar.catchthefish.game.ChipsTriangleStage

/** Tool Wall first; a playable technique opens its stage, which has a Menu button back. */
@Composable
fun HomeStage() {
    var open by remember { mutableStateOf<Technique?>(null) }
    when (open?.chapter) {
        2 -> ChipsTriangleStage(onMenu = { open = null })
        else -> MenuStage { open = it }
    }
}
