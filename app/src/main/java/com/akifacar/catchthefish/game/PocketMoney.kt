package com.akifacar.catchthefish.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val MONEY = listOf(8, 12, 20, 36)          // after machine 3, 2, 1, and before machine 1
private fun stackX(i: Int) = 0.36f - i * 0.24f       // the end (8) sits on the right
private fun coinAt(i: Int, c: Int) = bv(stackX(i), 1.40f + c * 0.058f, 0.02f)

/** Chapter 14, problem 14.5: coin stacks. Start from the 8 dollars at the right and undo each machine. */
@Composable
fun BackwardsStage(onMenu: (() -> Unit)? = null) {
    var step by remember { mutableStateOf(0) }
    var wrong by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    val goldM = remember { pbr(0.86f, 0.68f, 0.26f, 0.35f) }
    val coins = remember { MONEY.map { v -> List(v / 4) { bDisc(0.026f, 0.01f, goldM) } } }
    val values = remember { MONEY.indices.map { i -> bLabel(stackX(i), 1.31f) } }
    val machines = remember { (0..2).map { i -> bLabel(stackX(i) - 0.12f, 1.62f) } }
    val legend = remember { bLabel(0f, 1.94f) }

    fun show(upTo: Int, animate: Boolean) {
        coins.forEachIndexed { i, stack ->
            stack.forEachIndexed { c, e ->
                if (i <= upTo) {
                    val fresh = animate && i == upTo
                    if (fresh) scope.launch { delay(c * 90L); e.bPut(coinAt(i, c)); Sfx.snap(); pop(e) } else e.bPut(coinAt(i, c))
                } else e.bPut(HIDE)
            }
        }
    }
    val solved = step == 3
    val cur = MONEY[step]
    val correct = 2 * (cur - 2)
    val options = listOf(correct + 4, correct, cur * 2, cur + 2).distinct().sorted()
    fun pick(o: Int) {
        if (solved) return
        if (o == correct) { step++; show(step, true) } else { wrong++; Sfx.wrong() }
    }
    LaunchedEffect(Unit) { show(0, false) }
    Autoplay { mode ->
        if (mode == "solve") repeat(3) { pick(2 * (MONEY[step] - 2)); delay(1800) }
    }

    MONEY.forEachIndexed { i, v ->
        values[i].Pill(
            if (i <= step) "$$v" else "?", 120, 56, 28,
            when { i <= step -> Color(0xE02F7A3E); i == step + 1 -> Color(0xE02E6FC0); else -> Color(0xE01B2A44) },
        )
    }
    (0..2).forEach { i -> machines[i].Pill("Machine ${3 - i}", 150, 50, 22, Color(0xE07A5A2E)) }
    legend.Pill("1 coin = 4 dollars", 280, 50, 22)

    Puzzle(
        "14.5", "Pocket money", "Cem plays three machines. On each he spends half his cash minus 2 dollars. He ends with 8. How much did he start with?",
        "Work Backwards", "Start from the end. Undo each machine: he had x, spent x/2 - 2, now has x/2 + 2.",
        status = if (solved) "Cem started with 36 dollars." else "He has $cur after machine ${3 - step}. How much did he have before it?",
        solved = solved, tries = step + wrong, hint = if (wrong >= 2) "After a machine he has x/2 + 2. So x = 2 x (money - 2)." else null,
        onReset = { step = 0; wrong = 0; show(0, false) }, onMenu = onMenu,
        scene = coins.flatten() + values + machines + listOf(legend), benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!solved) {
                T("Before it he had:", 28, KINK, true)
                options.forEach { o -> Btn("$$o") { pick(o) } }
            } else T("36 -> 20 -> 12 -> 8", 30, KGREEN, true)
        }
    }
}
