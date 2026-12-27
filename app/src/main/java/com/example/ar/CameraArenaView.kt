package com.example.ar

import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.TeamSide
import com.example.ui.theme.BlueTeamColor
import com.example.ui.theme.CrimsonOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlasmaGreen
import com.example.ui.theme.RedTeamColor
import com.example.ui.theme.SolarGold
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CameraArenaViewport(
    battleState: BattleFrameState,
    useLiveCamera: Boolean,
    showPlaneGrid: Boolean,
    onDragAim: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var cameraAvailable by remember(useLiveCamera) { mutableStateOf(useLiveCamera) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDragAim(-dragAmount.x * 0.14f, dragAmount.y * 0.12f)
                }
            }
    ) {
        if (cameraAvailable) {
            DisposableEffect(lifecycleOwner) {
                onDispose {
                    try {
                        ProcessCameraProvider.getInstance(context).get().unbindAll()
                    } catch (_: Exception) {
                    }
                }
            }
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        val providerFuture = ProcessCameraProvider.getInstance(ctx)
                        providerFuture.addListener({
                            try {
                                val provider = providerFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.setSurfaceProvider(surfaceProvider)
                                }
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview
                                )
                            } catch (_: Exception) {
                                cameraAvailable = false
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            // Subtle dark contrast vignette so neon AR elements pop cleanly over real camera video
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x6604070E),
                                Color(0x2204070E),
                                Color(0x7704070E)
                            )
                        )
                    )
            )
        }

        // Holographic AR Arena Overlay + Simulated Arena Fallback Grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            if (!cameraAvailable) {
                drawSimulatedArenaBackdrop(w, h, battleState.cameraYawDeg, battleState.cameraPitchDeg)
            }

            if (showPlaneGrid) {
                drawArPlaneMesh(w, h, battleState.planeLockStrength, battleState.cameraYawDeg)
            }

            // Draw floating 3D-projected targets & rival avatars
            battleState.targets.forEach { target ->
                val relYaw = target.yawDeg - battleState.cameraYawDeg
                val relPitch = target.pitchDeg - battleState.cameraPitchDeg
                val normX = 0.5f + (relYaw / 68f) * 0.5f
                val normY = 0.48f - (relPitch / 44f) * 0.42f
                if (normX in -0.15f..1.15f && normY in 0.05f..0.95f) {
                    val scale = (4.2f / target.distanceM).coerceIn(0.62f, 1.35f)
                    val radiusPx = (w * target.kind.baseRadius * scale).coerceIn(28f, 96f)
                    val cx = normX * w
                    val cy = normY * h
                    val isLocked = target.id == battleState.lockedTargetId
                    drawArenaTarget(cx, cy, radiusPx, target, isLocked)
                }
            }

            // Plasma projectile beams
            battleState.beams.forEach { beam ->
                val start = Offset(beam.startNormX * w, beam.startNormY * h)
                val end = Offset(beam.endNormX * w, beam.endNormY * h)
                drawLine(
                    color = beam.color.copy(alpha = beam.life * 0.45f),
                    start = start,
                    end = end,
                    strokeWidth = 22f * beam.life,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = beam.life * 0.9f),
                    start = start,
                    end = end,
                    strokeWidth = 6f * beam.life,
                    cap = StrokeCap.Round
                )
                // Impact core
                drawCircle(
                    color = beam.color.copy(alpha = beam.life * 0.85f),
                    radius = 28f * (1.2f - beam.life * 0.4f),
                    center = end
                )
            }

            // Burst particles
            battleState.particles.forEach { p ->
                drawCircle(
                    color = p.color.copy(alpha = p.life.coerceIn(0f, 1f)),
                    radius = p.radius * p.life,
                    center = Offset(p.xNorm * w, p.yNorm * h)
                )
            }

            // Floating score popups
            battleState.popups.forEach { pop ->
                drawContext.canvas.nativeCanvas.apply {
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.argb(
                            (pop.life.coerceIn(0f, 1f) * 255).toInt(),
                            (pop.color.red * 255).toInt(),
                            (pop.color.green * 255).toInt(),
                            (pop.color.blue * 255).toInt()
                        )
                        textSize = 44f
                        isFakeBoldText = true
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                    drawText(pop.text, pop.xNorm * w, pop.yNorm * h, paint)
                }
            }

            // Center holographic crosshair reticle
            drawCrosshairReticle(
                cx = w / 2f,
                cy = h * 0.48f,
                teamColor = if (battleState.playerTeam == TeamSide.BLUE) ElectricBlue else CrimsonOrange,
                locked = battleState.lockedTargetId != null,
                recoil = battleState.recoilKick
            )

            // Active virtual Energy Shield hex-glow rim
            if (battleState.shieldActive) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, ElectricBlue.copy(alpha = 0.28f)),
                        center = Offset(w / 2f, h / 2f),
                        radius = w * 0.85f
                    ),
                    size = size
                )
                drawRect(
                    color = ElectricBlue.copy(alpha = 0.55f),
                    size = size,
                    style = Stroke(width = 8f)
                )
            }

            // Damage flash vignette
            if (battleState.damageFlash > 0.02f || battleState.health <= 25) {
                val alpha = maxOf(
                    battleState.damageFlash * 0.45f,
                    if (battleState.health <= 25) 0.22f else 0f
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, ErrorRed.copy(alpha = alpha)),
                        center = Offset(w / 2f, h / 2f),
                        radius = w * 0.8f
                    ),
                    size = size
                )
            }
        }
    }
}

private fun DrawScope.drawSimulatedArenaBackdrop(w: Float, h: Float, camYaw: Float, camPitch: Float) {
    val horizonY = (h * 0.46f + camPitch * 5f).coerceIn(h * 0.25f, h * 0.65f)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF04070E),
                Color(0xFF09152B),
                Color(0xFF050A14)
            )
        ),
        size = Size(w, h)
    )
    // Atmospheric side glows
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(ElectricBlue.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(w * 0.12f, horizonY),
            radius = w * 0.55f
        ),
        center = Offset(w * 0.12f, horizonY),
        radius = w * 0.55f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(CrimsonOrange.copy(alpha = 0.2f), Color.Transparent),
            center = Offset(w * 0.88f, horizonY),
            radius = w * 0.55f
        ),
        center = Offset(w * 0.88f, horizonY),
        radius = w * 0.55f
    )

    // Perspective horizon floor grid shifted by aim yaw
    val shiftX = -camYaw * 6f
    val floorLines = 9
    for (i in 0..floorLines) {
        val t = i.toFloat() / floorLines
        val y = horizonY + (h - horizonY) * (t * t)
        drawLine(
            color = ElectricBlue.copy(alpha = 0.10f + t * 0.22f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.5f
        )
    }
    val verticalCount = 12
    for (i in -verticalCount..verticalCount) {
        val vx = w / 2f + i * (w * 0.18f) + shiftX
        val topX = w / 2f + i * (w * 0.025f) + shiftX * 0.25f
        drawLine(
            color = if (i < 0) ElectricBlue.copy(alpha = 0.22f) else CrimsonOrange.copy(alpha = 0.2f),
            start = Offset(topX, horizonY),
            end = Offset(vx, h),
            strokeWidth = 1.6f
        )
    }
    // Horizon laser bar
    drawLine(
        brush = Brush.horizontalGradient(listOf(ElectricBlue, Color.White, CrimsonOrange)),
        start = Offset(0f, horizonY),
        end = Offset(w, horizonY),
        strokeWidth = 2.5f
    )
}

private fun DrawScope.drawArPlaneMesh(w: Float, h: Float, strength: Float, camYaw: Float) {
    val alpha = (0.14f + 0.16f * strength)
    val baseY = h * 0.72f
    val shift = (-camYaw * 2.5f) % 60f
    for (row in 0..4) {
        val y = baseY + row * 48f
        drawLine(
            color = PlasmaGreen.copy(alpha = alpha * (1f - row * 0.15f)),
            start = Offset(w * 0.12f, y),
            end = Offset(w * 0.88f, y),
            strokeWidth = 1.2f
        )
    }
    for (col in -3..3) {
        val x = w / 2f + col * 85f + shift
        drawLine(
            color = PlasmaGreen.copy(alpha = alpha * 0.7f),
            start = Offset(x, baseY),
            end = Offset(x + col * 24f, h * 0.9f),
            strokeWidth = 1.2f
        )
    }
}

private fun DrawScope.drawArenaTarget(
    cx: Float,
    cy: Float,
    radius: Float,
    target: ArenaTarget,
    locked: Boolean
) {
    val primaryColor = when (target.kind) {
        TargetKind.BONUS_CRYSTAL -> SolarGold
        TargetKind.SHIELDED_CORE -> PlasmaGreen
        TargetKind.RIVAL_AVATAR -> RedTeamColor
        TargetKind.STANDARD_DRONE -> BlueTeamColor
    }
    val renderColor = if (target.hitFlash > 0.25f) Color.White else primaryColor

    // Outer ambient halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(renderColor.copy(alpha = 0.35f), Color.Transparent),
            center = Offset(cx, cy),
            radius = radius * 1.55f
        ),
        radius = radius * 1.55f,
        center = Offset(cx, cy)
    )

    if (target.kind == TargetKind.RIVAL_AVATAR) {
        // Futuristic hexagonal visor emblem for rival player
        val path = Path().apply {
            for (i in 0..5) {
                val angle = Math.toRadians((i * 60 - 30).toDouble())
                val x = cx + cos(angle).toFloat() * radius
                val y = cy + sin(angle).toFloat() * radius
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(path, color = renderColor.copy(alpha = 0.25f))
        drawPath(path, color = renderColor, style = Stroke(width = 4f))
        // Visor slit
        drawRoundRect(
            color = Color.White.copy(alpha = 0.9f),
            topLeft = Offset(cx - radius * 0.48f, cy - radius * 0.14f),
            size = Size(radius * 0.96f, radius * 0.22f),
            cornerRadius = CornerRadius(6f, 6f)
        )
    } else if (target.kind == TargetKind.BONUS_CRYSTAL) {
        val diamond = Path().apply {
            moveTo(cx, cy - radius)
            lineTo(cx + radius * 0.78f, cy)
            lineTo(cx, cy + radius)
            lineTo(cx - radius * 0.78f, cy)
            close()
        }
        drawPath(diamond, color = renderColor.copy(alpha = 0.30f))
        drawPath(diamond, color = renderColor, style = Stroke(width = 4f))
        drawCircle(color = Color.White, radius = radius * 0.24f, center = Offset(cx, cy))
    } else {
        // Concentric holographic target rings
        drawCircle(
            color = renderColor.copy(alpha = 0.18f),
            radius = radius,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = renderColor,
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = if (target.kind == TargetKind.SHIELDED_CORE) 5.5f else 3.5f)
        )
        drawCircle(
            color = renderColor.copy(alpha = 0.85f),
            radius = radius * 0.56f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.5f)
        )
        drawCircle(
            color = Color.White,
            radius = radius * 0.20f,
            center = Offset(cx, cy)
        )
    }

    // HP Bar above target
    val barW = radius * 1.6f
    val barH = 7f
    val barLeft = cx - barW / 2f
    val barTop = cy - radius - 18f
    val frac = (target.hp.toFloat() / target.maxHp).coerceIn(0f, 1f)
    drawRoundRect(
        color = Color(0x99000000),
        topLeft = Offset(barLeft, barTop),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = renderColor,
        topLeft = Offset(barLeft, barTop),
        size = Size(barW * frac, barH),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Lock-on bracket corners when aimed inside reticle
    if (locked) {
        val b = radius * 1.28f
        val l = radius * 0.42f
        val col = SolarGold
        listOf(
            Offset(cx - b, cy - b) to Pair(Offset(l, 0f), Offset(0f, l)),
            Offset(cx + b, cy - b) to Pair(Offset(-l, 0f), Offset(0f, l)),
            Offset(cx - b, cy + b) to Pair(Offset(l, 0f), Offset(0f, -l)),
            Offset(cx + b, cy + b) to Pair(Offset(-l, 0f), Offset(0f, -l))
        ).forEach { (origin, dirs) ->
            drawLine(col, origin, origin + dirs.first, strokeWidth = 4.5f)
            drawLine(col, origin, origin + dirs.second, strokeWidth = 4.5f)
        }
    }

    // Label + distance
    drawContext.canvas.nativeCanvas.apply {
        val paint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 24f
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
        drawText("${target.label} ${"%.1f".format(target.distanceM)}m", cx, cy + radius + 24f, paint)
    }
}

private fun DrawScope.drawCrosshairReticle(
    cx: Float,
    cy: Float,
    teamColor: Color,
    locked: Boolean,
    recoil: Float
) {
    val col = if (locked) SolarGold else teamColor
    val r = (if (locked) 42f else 34f) + recoil * 14f
    val gap = 14f + recoil * 8f

    drawCircle(
        color = col.copy(alpha = if (locked) 0.9f else 0.65f),
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = if (locked) 3.5f else 2.2f)
    )
    drawLine(col, Offset(cx - r - 18f, cy), Offset(cx - gap, cy), strokeWidth = 3f)
    drawLine(col, Offset(cx + gap, cy), Offset(cx + r + 18f, cy), strokeWidth = 3f)
    drawLine(col, Offset(cx, cy - r - 18f), Offset(cx, cy - gap), strokeWidth = 3f)
    drawLine(col, Offset(cx, cy + gap), Offset(cx, cy + r + 18f), strokeWidth = 3f)
    drawCircle(color = if (locked) SolarGold else Color.White, radius = 4.5f, center = Offset(cx, cy))
}
