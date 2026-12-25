package com.akifacar.catchthefish.content

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.sense.base.AnchorUpdate
import com.pico.spatial.sense.plane.PlaneTrackingManager
import com.pico.spatial.tracking.hand.HandTrackingData
import com.pico.spatial.tracking.hand.HandTrackingProvider
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import androidx.compose.ui.input.pointer.pointerInput

private const val TAG = "CTF_SPIKE"
private const val HAND_PERM = "com.picovr.permission.HAND_TRACKING"
private const val SPATIAL_PERM = "com.picovr.permission.SPATIAL_DATA"

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/**
 * Spike screen. Answers four questions and logs the answers under logcat tag CTF_SPIKE:
 *  1. Does hand tracking deliver data (pinch value and position)?
 *  2. Can a pinch grab and move a 3D cube?
 *  3. Does plane detection report planes (and a TABLE)?
 *  4. Are the permissions granted?
 */
@Composable
fun SpikeStage() {
    val context = LocalContext.current
    var permsOk by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val needed = arrayOf(HAND_PERM, SPATIAL_PERM)
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        Log.i(TAG, "permissions missing=$missing")
        if (missing.isNotEmpty()) {
            context.findActivity()?.let { ActivityCompat.requestPermissions(it, missing.toTypedArray(), 1) }
        }
        permsOk = missing.isEmpty()
    }

    val hand = remember { HandTrackingProvider() }
    val handData by hand.dataFlow.collectAsState(initial = HandTrackingData(null, null, 0L))
    DisposableEffect(hand) {
        hand.start()
        onDispose { hand.stop() }
    }

    val planes = remember { mutableMapOf<java.util.UUID, String>() }
    var planeSummary by remember { mutableStateOf("planes: none") }
    DisposableEffect(permsOk) {
        if (permsOk) {
            PlaneTrackingManager.subscribeAnchorUpdate {
                when (it.event) {
                    AnchorUpdate.Event.REMOVED -> planes.remove(it.anchor.anchorUUID)
                    else -> planes[it.anchor.anchorUUID] = it.anchor.semantics.toString()
                }
                val counts = planes.values.groupingBy { s -> s }.eachCount()
                planeSummary = "planes: $counts"
                Log.i(TAG, planeSummary)
            }
        }
        onDispose { }
    }

    val root = remember { Entity() }
    fun unlit(r: Float, g: Float, b: Float) = UnlitMaterial.create().apply { setBaseColor(Color4(r, g, b, 1f)) }
    // Stage coordinates: origin at the floor under the user, -z is forward, +y is up.
    val cube = remember { ModelEntity(MeshResource.createBox(Vector3(0.08f, 0.08f, 0.08f)), unlit(0.2f, 0.7f, 1f)) }
    val marker = remember { ModelEntity(MeshResource.createSphere(0.015f), unlit(1f, 0.2f, 0.2f)) }
    val landmark = remember { ModelEntity(MeshResource.createSphere(0.15f), unlit(1f, 0.85f, 0.1f)) }
    var grabbed by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("waiting for hand") }

    var taps by remember { mutableStateOf(0) }
    val converter = LocalPhysicalLengthConverter.current
    fun pxToM(px: Float): Float = converter.dpToLength((px / converter.density).dp, LengthUnit.Meters)
    SpatialView(
        modifier = Modifier
            .pointerInput(Unit) {
                detectSpatialTapGesture(context, TargetEntity.any()) {
                    taps++
                    Log.i(TAG, "TAP on entity, taps=$taps")
                }
            }
            .pointerInput(Unit) {
                detectSpatialDragGesture(context, TargetEntity.any()) { v ->
                    val t = cube.components[TransformComponent::class.java]
                    val pos = t?.position ?: Vector3.ZERO
                    val d = v.dragAmount
                    t?.setPosition(Vector3(pos.x + pxToM(d.x), pos.y - pxToM(d.y), pos.z + pxToM(d.z)))
                    Log.i(TAG, "DRAG px=(${d.x},${d.y},${d.z}) cube=${t?.position}")
                }
            },
        update = { _, _ ->
            val pinch = handData.rightPinch
            if (pinch != null && pinch.isReady) {
                val p = root.convertPositionFrom(pinch.pinchPose.position, null)
                marker.components[TransformComponent::class.java]?.setPosition(p)
                val cubeT = cube.components[TransformComponent::class.java]
                val cubePos = cubeT?.position ?: Vector3.ZERO
                val dist = Vector3.distance(p, cubePos)
                if (pinch.pinchValue > 0.9f) {
                    if (!grabbed && dist < 0.12f) grabbed = true
                    if (grabbed) cubeT?.setPosition(p)
                } else {
                    grabbed = false
                }
                status = "pinch=${"%.2f".format(pinch.pinchValue)} dist=${"%.2f".format(dist)} grabbed=$grabbed"
            } else {
                status = "no right-hand pinch data"
            }
        },
    ) { content, _ ->
        landmark.components[TransformComponent::class.java]?.setPosition(Vector3(0f, 1.3f, -1.5f))
        cube.components.set(InteractableComponent())
        cube.components.set(
            CollisionComponent(
                collisionShape = listOf(ShapeResource.createBox(Vector3(0.08f, 0.08f, 0.08f))),
                physicsMaterial = PhysicsMaterialResource(),
            )
        )
        cube.components[TransformComponent::class.java]?.setPosition(Vector3(0f, 1.45f, -0.6f))
        marker.components[TransformComponent::class.java]?.setPosition(Vector3(0f, 1.3f, -0.6f))
        root.addChild(landmark)
        root.addChild(cube)
        root.addChild(marker)
        content.addEntity(root)
    }

    LaunchedEffect(Unit) {
        while (true) {
            Log.i(TAG, "tick status=$status grabbed=$grabbed $planeSummary")
            kotlinx.coroutines.delay(1000)
        }
    }
}
