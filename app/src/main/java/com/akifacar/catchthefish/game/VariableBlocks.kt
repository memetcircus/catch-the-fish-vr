package com.akifacar.catchthefish.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val VZ = -1.3f + 0.012f          // just in front of the board face
private val LANE_Y = listOf(1.84f, 1.61f, 1.38f) // three lanes for "times 3"
private const val CUBE = 0.017f
private const val MAXN = 20
private val OFF = Vector3(0f, -10f, 0f)

/** The five steps of the trick. [Variable.apply] runs one on a number; [expr] writes it with n. */
internal object Variable {
    val steps = listOf("+ 20", "x 3", "+ 300", "/ 3", "- your number")
    fun apply(step: Int, value: Int, n: Int) = when (step) { 0 -> value + 20; 1 -> value * 3; 2 -> value + 300; 3 -> value / 3; else -> value - n }
    fun chain(n: Int): List<Int> { var v = n; return listOf(n) + steps.indices.map { v = apply(it, v, n); v } }
    val expr = listOf("n", "n + 20", "3n + 60", "3n + 360", "n + 120", "120")
}

private fun Entity.tf() = components[TransformComponent::class.java]
private fun Entity.put(p: Vector3) { tf()?.setPosition(p) }

private fun cubeAt(i: Int, ly: Float) = Vector3(-0.44f + (i % 10) * 0.02f, ly + 0.012f - (i / 10) * 0.024f, VZ + CUBE / 2)
private fun bagAt(ly: Float) = Vector3(-0.35f, ly, VZ + 0.03f)
private fun rodAt(j: Int, ly: Float) = Vector3(-0.17f + j * 0.032f, ly, VZ + CUBE / 2)
private fun plateAt(ly: Float) = Vector3(0.05f, ly, VZ + 0.005f)

/** Chapter 3, problem 3.4: "think of a number", built from base-ten blocks and then from a sack called n. */
@Composable
fun VariableStage(onMenu: (() -> Unit)? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var n by remember { mutableStateOf(7) }
    var step by remember { mutableStateOf(0) }          // steps done on the bench, 0..5
    var useN by remember { mutableStateOf(false) }      // the sack replaces the cubes
    var busy by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(0) }
    val log = remember { mutableStateListOf<Int>() }    // numbers run to the end

    val green = remember { pbr(0.30f, 0.72f, 0.36f, 0.6f) }
    val blue = remember { pbr(0.25f, 0.55f, 0.92f, 0.5f) }
    val orange = remember { pbr(0.96f, 0.64f, 0.24f, 0.5f) }
    val sack = remember { pbr(0.62f, 0.44f, 0.24f, 0.95f) }
    val cubeMesh = remember { MeshResource.createBox(Vector3(CUBE, CUBE, CUBE), 0.003f) }
    val rodMesh = remember { MeshResource.createBox(Vector3(CUBE, 0.19f, CUBE), 0.003f) }
    val plateMesh = remember { MeshResource.createBox(Vector3(0.19f, 0.19f, 0.01f), 0.004f) }

    // One set of pieces per lane; lanes 1 and 2 only fill in at "x 3".
    val cubes = remember { List(3) { List(MAXN) { ModelEntity(cubeMesh, green).apply { put(OFF) } } } }
    val rods = remember { List(3) { List(2) { ModelEntity(rodMesh, blue).apply { put(OFF) } } } }
    val plates = remember { List(3) { ModelEntity(plateMesh, orange).apply { put(OFF) } } }
    val bagTags = remember { List(3) { Entity().apply { put(Vector3(0f, 0f, 0.034f)) } } }
    val bags = remember {
        List(3) { k ->
            Entity().apply {
                addChild(ModelEntity(MeshResource.createSphere(0.05f), sack).apply { tf()?.setScaleVector(Vector3(1f, 1.1f, 0.6f)) })
                addChild(bagTags[k])
                put(OFF)
            }
        }
    }
    val laneValue = remember { mutableStateListOf("", "", "") }
    val labels = remember {
        List(3) { l ->
            Entity().apply {
                put(Vector3(0.34f, LANE_Y[l], VZ + 0.01f))
            }
        }
    }
    bagTags.forEach { b ->
        b.components.set(attachmentPanelComponent(size = panelSize(60.dp, 60.dp)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { T("n", 40, Color.White, true) }
        })
    }
    labels.forEachIndexed { l, e ->
        e.components.set(attachmentPanelComponent(size = panelSize(200.dp, 70.dp)) {
            val t = laneValue[l]
            if (t.isNotEmpty()) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(35.dp)).background(Color(0xE01B2A44)), contentAlignment = Alignment.Center) {
                T(t, 30, Color.White, true)
            }
        })
    }

    val chain = Variable.chain(n)
    fun valueText(s: Int) = if (useN) Variable.expr[s] else chain[s].toString()
    /** What one lane holds after [s] steps (the bench total is in the status line). */
    fun laneText(s: Int): String {
        val add = when (s) { 0 -> 0; 1, 2 -> 20; 3, 4 -> 120; else -> 120 }
        return when {
            s == 5 -> "120"
            useN -> if (add == 0) "n" else "n + $add"
            else -> (n + add).toString()
        }
    }

    /** Lay out lane [l] for the state after [s] steps, without animation. */
    fun layLane(l: Int, s: Int) {
        val ly = LANE_Y[l]
        val live = if (l == 0) s < 5 else s in 2..3
        cubes[l].forEachIndexed { i, c -> c.put(if (live && !useN && i < n) cubeAt(i, ly) else OFF) }
        bags[l].put(if (live && useN) bagAt(ly) else OFF)
        val rodsOn = if (l == 0) s >= 1 else s in 2..3
        rods[l].forEachIndexed { j, r -> r.put(if (rodsOn) rodAt(j, ly) else OFF) }
        plates[l].put(if ((l == 0 && s >= 3) || (l > 0 && s == 3)) plateAt(ly) else OFF)
        laneValue[l] = if (live || (l == 0 && s == 5)) laneText(s) else ""
    }
    fun layAll(s: Int) = (0..2).forEach { layLane(it, s) }
    fun from(p: Vector3, dx: Float = 0f, dy: Float = 0f) = Vector3(p.x + dx, p.y + dy, p.z)

    suspend fun runStep(s: Int) {
        when (s) {
            0 -> rods[0].forEachIndexed { j, r -> r.put(from(rodAt(j, LANE_Y[0]), dy = 0.5f)); scope.launch { delay(j * 120L); tweenTo(r, rodAt(j, LANE_Y[0]), 420); Sfx.snap() } }
            1 -> for (l in 1..2) {
                // Copies of lane 0 slide down into lanes 1 and 2.
                cubes[l].take(n).forEachIndexed { i, c -> if (!useN) c.put(cubeAt(i, LANE_Y[0])) }
                rods[l].forEachIndexed { j, r -> r.put(rodAt(j, LANE_Y[0])) }
                if (useN) bags[l].put(bagAt(LANE_Y[0]))
                delay(150)
                cubes[l].take(n).forEachIndexed { i, c -> if (!useN) scope.launch { tweenTo(c, cubeAt(i, LANE_Y[l]), 480) } }
                rods[l].forEachIndexed { j, r -> scope.launch { tweenTo(r, rodAt(j, LANE_Y[l]), 480) } }
                if (useN) scope.launch { tweenTo(bags[l], bagAt(LANE_Y[l]), 480) }
                Sfx.snap()
                laneValue[l] = laneText(1)
                delay(350)
            }
            2 -> for (l in 0..2) {
                plates[l].put(from(plateAt(LANE_Y[l]), dy = 0.6f))
                scope.launch { tweenTo(plates[l], plateAt(LANE_Y[l]), 450); pop(plates[l]) }
                Sfx.snap(); delay(200)
            }
            3 -> {
                // Three equal lanes: keep one share, the other two slide away.
                for (l in 1..2) {
                    val all = cubes[l].take(n).filter { !useN } + rods[l] + plates[l] + listOf(bags[l]).filter { useN }
                    all.forEach { e -> val p = e.tf()?.position ?: return@forEach; scope.launch { tweenTo(e, Vector3(p.x + 1.3f, p.y, p.z), 600); e.put(OFF) } }
                    laneValue[l] = ""
                }
                Sfx.snap()
                delay(650)
            }
            4 -> {
                // Take your own number back off the bench: only 1 plate and 2 rods stay.
                val mine = if (useN) listOf(bags[0]) else cubes[0].take(n)
                mine.forEach { e -> val p = e.tf()?.position ?: return@forEach; scope.launch { tweenTo(e, Vector3(p.x - 0.9f, p.y + 0.1f, p.z + 0.1f), 600); e.put(OFF) } }
                Sfx.snap()
                delay(650)
                pop(plates[0])
            }
        }
    }

    fun press(s: Int) {
        if (busy || s != step || done) return
        busy = true
        scope.launch {
            runStep(s)
            step = s + 1
            laneValue[0] = laneText(step)
            if (step in 2..3) { laneValue[1] = laneText(step); laneValue[2] = laneText(step) }
            if (step == 5) {
                if (!useN && n !in log) log.add(n)
                if (useN) Sfx.sideOk()
            }
            busy = false
        }
    }
    fun newRun(v: Int, variable: Boolean = useN) {
        if (busy) return
        n = v.coerceIn(1, MAXN); useN = variable; step = 0
        layAll(0)
        (if (useN) listOf(bags[0]) else cubes[0].take(n)).forEach { scope.launch { pop(it) } }
    }
    fun reset() { log.clear(); wrong = 0; done = false; newRun(7, false) }

    LaunchedEffect(Unit) { layAll(0) }

    // Debug only: `setprop debug.ctf.autoplay solve` runs three numbers, then the sack.
    LaunchedEffect(Unit) {
        val debuggable = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!debuggable) return@LaunchedEffect
        val mode = try { Runtime.getRuntime().exec(arrayOf("getprop", "debug.ctf.autoplay")).inputStream.bufferedReader().readText().trim() } catch (_: Throwable) { "" }
        if (mode != "solve" && mode != "steps") return@LaunchedEffect
        delay(3000)
        val runs = if (mode == "solve") listOf(7 to false, 12 to false, 3 to false, 7 to true) else listOf(13 to false)
        for ((v, variable) in runs) {
            newRun(v, variable); delay(600)
            for (s in 0..4) { press(s); while (busy) delay(50); delay(500) }
            delay(800)
        }
        if (mode == "solve") done = true
    }

    val ready = log.size >= 3
    val status = when {
        done -> "Yes! (3n + 360) / 3 - n = 120. The sack n cancels out."
        step == 5 && useN -> "The sack is gone and 120 is left. Why?"
        step == 5 -> "$n -> ${chain.drop(1).joinToString(" -> ")}. 120 again! (${log.size}/3 numbers)"
        step == 0 && useN -> "The sack holds any number n. Run the same steps."
        step == 0 -> "Your number is $n. Press ${Variable.steps[0]} to start."
        else -> "${Variable.steps[step - 1]}: the bench holds ${valueText(step)}. Next: ${Variable.steps[step]}"
    }

    Puzzle(
        "3.4", "Think of a number",
        "Pick a number. Add 20. Times 3. Add 300. Divide by 3. Take away your number. The answer is always 120. Why?",
        "Use a Variable",
        "Green cubes are your number, blue rods are tens, orange plates are hundreds. After three numbers, put your number in a sack called n.",
        status = status, solved = done, tries = log.size + wrong,
        hint = when {
            wrong >= 1 -> "Follow the sack: it goes in, gets tripled, is shared out, then leaves."
            useN -> null
            ready -> "Three numbers gave 120. Now try the sack."
            else -> null
        },
        onReset = { reset() }, onMenu = onMenu,
        scene = cubes.flatten() + rods.flatten() + plates + bags + labels, benchHeight = 150,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (step == 5 && useN && !done) {
                T("Why 120?", 30, KINK, true)
                Btn("Lucky numbers") { wrong++; Sfx.wrong() }
                Btn("n cancels out", KGREEN) { done = true }
                Btn("Small numbers only") { wrong++; Sfx.wrong() }
            } else if (step == 0 || step == 5) {
                if (!useN) { Btn("-", enabled = !busy) { newRun(n - 1, false) }; T("$n", 38, KINK, true); Btn("+", enabled = !busy) { newRun(n + 1, false) } }
                if (step == 5 && !useN) Btn("New number") { newRun(if (n >= MAXN) 1 else n + 1, false) }
                if (ready && !useN) Btn("Use a sack n", KGREEN) { newRun(n, true) }
                if (step == 0) Btn(Variable.steps[0], KBLUE, enabled = !busy) { press(0) }
                if (step == 5 && useN && done) T("n + 120 - n = 120", 32, KGREEN, true)
            } else {
                Variable.steps.forEachIndexed { i, label ->
                    Btn(label, if (i < step) KGREEN else if (i == step) KBLUE else Color(0xFFB8B2A5), enabled = i == step && !busy) { press(i) }
                }
            }
        }
    }
}
