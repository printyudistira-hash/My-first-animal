package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.FredokaFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private data class EyeOverlaySpec(
    val cx: Float,
    val cy: Float,
    val rx: Float,
    val ry: Float,
    val lidColor: Color,
    val smileColor: Color,
    val rotationDeg: Float = 0f
)

private data class BootMascotSpec(
    val id: String,
    val audioAnimalId: String?,
    val tapLeft: Float,
    val tapTop: Float,
    val tapRight: Float,
    val tapBottom: Float,
    val blinkPeriod: Float,
    val blinkOffset: Float,
    val leftEye: EyeOverlaySpec,
    val rightEye: EyeOverlaySpec,
    val cheekLeft: Offset,
    val cheekRight: Offset,
    val cheekRadius: Float,
    val blushColor: Color,
    val burstCenter: Offset
)

private data class TapBurstParticle(
    val originNormX: Float,
    val originNormY: Float,
    val angleRad: Float,
    val speedFrac: Float,
    val radiusFrac: Float,
    val color: Color,
    val bornAtSec: Float,
    val durationSec: Float
)

/**
 * Pixel-verified normalized coordinates on R.drawable.img_kenzo_boot_hero (1672x941).
 * Panda uses a dark eyelid matching its eye patch plus a bright cream-white smiling crescent (`^ ^`)
 * so its happy blinks remain crisp and joyful!
 */
private val BOOT_MASCOTS = listOf(
    BootMascotSpec(
        id = "gajah",
        audioAnimalId = "gajah",
        tapLeft = 0.16f, tapTop = 0.05f, tapRight = 0.42f, tapBottom = 0.36f,
        blinkPeriod = 3.4f, blinkOffset = 0.25f,
        leftEye = EyeOverlaySpec(0.280f, 0.213f, 0.0165f, 0.032f, Color(0xFFB8BCDD), Color(0xFF3A3050), -10f),
        rightEye = EyeOverlaySpec(0.342f, 0.183f, 0.0175f, 0.036f, Color(0xFFC3C7E8), Color(0xFF3A3050), -10f),
        cheekLeft = Offset(0.275f, 0.272f),
        cheekRight = Offset(0.365f, 0.232f),
        cheekRadius = 0.022f,
        blushColor = Color(0xFFFF8DAA),
        burstCenter = Offset(0.30f, 0.20f)
    ),
    BootMascotSpec(
        id = "panda",
        audioAnimalId = null, // No separate panda recording; triggers joyful blink + sparkle burst!
        tapLeft = 0.15f, tapTop = 0.30f, tapRight = 0.35f, tapBottom = 0.56f,
        blinkPeriod = 2.8f, blinkOffset = 1.15f,
        leftEye = EyeOverlaySpec(0.235f, 0.414f, 0.0155f, 0.029f, Color(0xFF1D1B20), Color(0xFFFFF7EC), -14f),
        rightEye = EyeOverlaySpec(0.292f, 0.384f, 0.0155f, 0.029f, Color(0xFF1D1B20), Color(0xFFFFF7EC), -14f),
        cheekLeft = Offset(0.222f, 0.452f),
        cheekRight = Offset(0.312f, 0.414f),
        cheekRadius = 0.020f,
        blushColor = Color(0xFFFF7A9E),
        burstCenter = Offset(0.26f, 0.40f)
    ),
    BootMascotSpec(
        id = "singa",
        audioAnimalId = "singa",
        tapLeft = 0.36f, tapTop = 0.05f, tapRight = 0.64f, tapBottom = 0.48f,
        blinkPeriod = 3.7f, blinkOffset = 0.65f,
        leftEye = EyeOverlaySpec(0.471f, 0.263f, 0.0225f, 0.044f, Color(0xFFFDD22B), Color(0xFF5B2306), 0f),
        rightEye = EyeOverlaySpec(0.553f, 0.274f, 0.0225f, 0.044f, Color(0xFFFFD028), Color(0xFF5B2306), 0f),
        cheekLeft = Offset(0.435f, 0.335f),
        cheekRight = Offset(0.578f, 0.340f),
        cheekRadius = 0.028f,
        blushColor = Color(0xFFFF7B54),
        burstCenter = Offset(0.505f, 0.28f)
    ),
    BootMascotSpec(
        id = "jerapah",
        audioAnimalId = "jerapah",
        tapLeft = 0.62f, tapTop = 0.02f, tapRight = 0.79f, tapBottom = 0.38f,
        blinkPeriod = 3.0f, blinkOffset = 1.90f,
        leftEye = EyeOverlaySpec(0.666f, 0.153f, 0.0155f, 0.031f, Color(0xFFFDDE4E), Color(0xFF5A2A08), 8f),
        rightEye = EyeOverlaySpec(0.717f, 0.172f, 0.0170f, 0.034f, Color(0xFFFDD533), Color(0xFF5A2A08), 8f),
        cheekLeft = Offset(0.652f, 0.205f),
        cheekRight = Offset(0.728f, 0.228f),
        cheekRadius = 0.018f,
        blushColor = Color(0xFFFF8F66),
        burstCenter = Offset(0.69f, 0.17f)
    ),
    BootMascotSpec(
        id = "zebra",
        audioAnimalId = "zebra",
        tapLeft = 0.70f, tapTop = 0.24f, tapRight = 0.90f, tapBottom = 0.56f,
        blinkPeriod = 3.2f, blinkOffset = 2.40f,
        leftEye = EyeOverlaySpec(0.755f, 0.366f, 0.0125f, 0.031f, Color(0xFFF4F5F7), Color(0xFF242228), 8f),
        rightEye = EyeOverlaySpec(0.814f, 0.401f, 0.0170f, 0.034f, Color(0xFFF8F8FA), Color(0xFF242228), 8f),
        cheekLeft = Offset(0.738f, 0.415f),
        cheekRight = Offset(0.832f, 0.448f),
        cheekRadius = 0.020f,
        blushColor = Color(0xFFFF92B2),
        burstCenter = Offset(0.79f, 0.38f)
    )
)

/**
 * High-resolution "Kenzo Mini Zoo" animated booting screen built directly on the user's
 * attached reference artwork (R.drawable.img_kenzo_boot_hero).
 * All overlays (smooth feathered eyelids, bright panda smiling arcs, twinkling eye glints,
 * rosy blush glows, sparkles, butterflies, and tap zones) share the exact ContentScale.Crop
 * coordinate transform so they remain pixel-locked on every screen aspect ratio!
 */
@Composable
fun KenzoMiniZooBootScreen(
    bootProgress: Float,
    onEnterNow: () -> Unit,
    onTapAnimal: (String) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current

    // Continuous 60fps scene clock for smooth eyelids, sparkles, sunbeams & fluttering butterflies
    var timeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                timeSec = (now - startNanos) / 1_000_000_000f
            }
        }
    }

    // Track per-animal tap reaction start timestamp so tapping triggers a joyful double-blink + blush!
    val lastTapTimes = remember { mutableStateMapOf<String, Float>() }
    val burstParticles = remember { mutableStateListOf<TapBurstParticle>() }

    // Prune expired burst particles smoothly
    LaunchedEffect((timeSec * 4f).toInt()) {
        if (burstParticles.isNotEmpty()) {
            burstParticles.removeAll { timeSec - it.bornAtSec > it.durationSec }
        }
    }

    // Gentle living Ken-Burns breathing camera motion shared by BOTH image & animated overlay!
    val infinite = rememberInfiniteTransition(label = "boot_camera")
    val cameraScale by infinite.animateFloat(
        initialValue = 1.00f,
        targetValue = 1.028f,
        animationSpec = infiniteRepeatable(
            animation = tween(3800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "camera_scale"
    )
    val cameraShiftX by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "camera_shift"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1AA4F6))
            .testTag("kenzo_boot_screen")
    ) {
        val boxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val boxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // Exact ContentScale.Crop mapping from hero image (0f..1f) into screen coordinates
        val scaleCrop = max(boxW / 1672f, boxH / 941f)
        val drawnW = 1672f * scaleCrop
        val drawnH = 941f * scaleCrop
        val offsetX = (boxW - drawnW) * 0.5f
        val offsetY = (boxH - drawnH) * 0.5f

        fun mapX(normX: Float): Float = offsetX + normX * drawnW
        fun mapY(normY: Float): Float = offsetY + normY * drawnH

        // Shared camera-transformed stage so art + blinking eyelids + sparkles NEVER drift apart!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = cameraScale
                    scaleY = cameraScale
                    translationX = cameraShiftX
                }
                .pointerInput(boxW, boxH) {
                    detectTapGestures { pos ->
                        // Convert screen tap back into normalized image coordinates (accounting for cameraScale)
                        val cx = boxW * 0.5f
                        val cy = boxH * 0.5f
                        val imgScreenX = (pos.x - cameraShiftX - cx) / cameraScale + cx
                        val imgScreenY = (pos.y - cy) / cameraScale + cy
                        val normX = ((imgScreenX - offsetX) / drawnW).coerceIn(0f, 1f)
                        val normY = ((imgScreenY - offsetY) / drawnH).coerceIn(0f, 1f)

                        val hit = BOOT_MASCOTS.firstOrNull { m ->
                            normX in m.tapLeft..m.tapRight && normY in m.tapTop..m.tapBottom
                        }
                        if (hit != null) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            lastTapTimes[hit.id] = timeSec
                            // Spawn cheerful golden star burst around the tapped friend
                            val palette = listOf(
                                Color(0xFFFFEE58),
                                Color(0xFFFFFFFF),
                                Color(0xFFFF8A80),
                                Color(0xFF81F250),
                                Color(0xFF80D8FF)
                            )
                            repeat(10) { i ->
                                val ang = (i.toFloat() / 10f) * 2f * PI.toFloat() + (timeSec % 0.6f)
                                burstParticles += TapBurstParticle(
                                    originNormX = hit.burstCenter.x,
                                    originNormY = hit.burstCenter.y,
                                    angleRad = ang,
                                    speedFrac = 0.085f + (i % 3) * 0.028f,
                                    radiusFrac = 0.015f + (i % 2) * 0.008f,
                                    color = palette[i % palette.size],
                                    bornAtSec = timeSec,
                                    durationSec = 0.85f
                                )
                            }
                            if (hit.audioAnimalId != null) {
                                onTapAnimal(hit.audioAnimalId)
                            }
                        } else if (bootProgress >= 0.96f) {
                            onEnterNow()
                        }
                    }
                }
        ) {
            // LAYER 1: Exact high-resolution reference artwork (1672x941, full-bleed 16:9)
            Image(
                painter = painterResource(id = R.drawable.img_kenzo_boot_hero),
                contentDescription = "Kenzo Mini Zoo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // LAYER 2: Pixel-locked living animation overlays (eyelids, smiles, glints, sunbeams, butterflies, bursts)
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Soft warm diagonal sunlit beams shimmering from top-left sky
                drawSunbeams(drawnW, drawnH, offsetX, offsetY, timeSec)

                // Per-animal smooth feathered eyelid blinks, smiling arcs, eye glints & rosy blush glows
                BOOT_MASCOTS.forEach { mascot ->
                    val tapElapsed = lastTapTimes[mascot.id]?.let { timeSec - it } ?: 99f
                    val reactionBlink = computeDoubleBlink(tapElapsed)
                    val ambientBlink = computeSmoothBlink(timeSec, mascot.blinkPeriod, mascot.blinkOffset)
                    val blink = max(ambientBlink, reactionBlink)
                    val blushBoost = (if (tapElapsed < 1.2f) (1f - tapElapsed / 1.2f) else 0f)
                        .coerceIn(0f, 1f)

                    // Warm glowing rosy cheeks when blinking happily or tapped!
                    val blushAlpha = (0.08f + blink * 0.24f + blushBoost * 0.34f).coerceIn(0f, 0.60f)
                    if (blushAlpha > 0.06f) {
                        val cr = mascot.cheekRadius * drawnW
                        listOf(mascot.cheekLeft, mascot.cheekRight).forEach { ck ->
                            val center = Offset(mapX(ck.x), mapY(ck.y))
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        mascot.blushColor.copy(alpha = blushAlpha),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = cr
                                ),
                                radius = cr,
                                center = center
                            )
                        }
                    }

                    // Left & Right smooth eyelids + happy smiling crescent arcs (`^ ^`)
                    drawFeatheredEyelidBlink(
                        eye = mascot.leftEye,
                        mapX = ::mapX,
                        mapY = ::mapY,
                        drawnW = drawnW,
                        drawnH = drawnH,
                        blink = blink,
                        timeSec = timeSec
                    )
                    drawFeatheredEyelidBlink(
                        eye = mascot.rightEye,
                        mapX = ::mapX,
                        mapY = ::mapY,
                        drawnW = drawnW,
                        drawnH = drawnH,
                        blink = blink,
                        timeSec = timeSec
                    )
                }

                // Gentle fluttering cartoon butterflies drifting across the bright sunny sky
                drawFlutteringButterfly(
                    center = Offset(
                        x = mapX(((0.08f + timeSec * 0.045f) % 0.30f)),
                        y = mapY(0.18f + sin(timeSec * 3.1f) * 0.025f)
                    ),
                    sizePx = drawnH * 0.032f,
                    wingPhase = timeSec * 15f,
                    color = Color(0xFFFFEE58)
                )
                drawFlutteringButterfly(
                    center = Offset(
                        x = mapX(0.95f - ((timeSec * 0.038f) % 0.24f)),
                        y = mapY(0.24f + cos(timeSec * 2.7f) * 0.022f)
                    ),
                    sizePx = drawnH * 0.028f,
                    wingPhase = timeSec * 13.5f + 1.2f,
                    color = Color(0xFFFF9EC7)
                )

                // Soft drifting golden sparkles above the characters
                repeat(7) { idx ->
                    val phase = (timeSec * 0.38f + idx * 0.143f) % 1f
                    val sx = mapX(0.12f + idx * 0.125f + sin(timeSec * 1.9f + idx) * 0.018f)
                    val sy = mapY(0.30f - phase * 0.22f)
                    val alpha = sin(phase * PI.toFloat()).coerceIn(0f, 1f) * 0.85f
                    drawSparkleStar(
                        center = Offset(sx, sy),
                        radius = drawnH * (0.016f + (idx % 2) * 0.006f),
                        color = Color(0xFFFFF8B5).copy(alpha = alpha)
                    )
                }

                // Joyful star burst particles when a toddler taps any zoo animal!
                burstParticles.forEach { p ->
                    val age = (timeSec - p.bornAtSec).coerceAtLeast(0f)
                    val t = (age / p.durationSec).coerceIn(0f, 1f)
                    val dist = p.speedFrac * (1f - (1f - t) * (1f - t)) * drawnW
                    val px = mapX(p.originNormX) + cos(p.angleRad) * dist
                    val py = mapY(p.originNormY) + sin(p.angleRad) * dist - (t * t * drawnH * 0.04f)
                    val alpha = (1f - t).coerceIn(0f, 1f)
                    val rad = p.radiusFrac * drawnW * (0.55f + 0.65f * (1f - t))
                    drawSparkleStar(Offset(px, py), rad, p.color.copy(alpha = alpha))
                }
            }
        }

        // LAYER 3: High-contrast compact wood-toned loading pill + friendly "Mulai!" button at bottom safe area
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 10.dp, start = 16.dp, end = 16.dp)
                .shadow(8.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF421F09).copy(alpha = 0.86f))
                .border(2.dp, Color(0xFFFFE082).copy(alpha = 0.92f), RoundedCornerShape(28.dp))
                .padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
        ) {
            // Smooth progress track
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF281204))
                    .border(1.dp, Color(0xFFFFE082).copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(bootProgress.coerceIn(0.08f, 1f))
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFFFE04A), Color(0xFF83F02A))
                            )
                        )
                )
            }
            Text(
                text = if (bootProgress >= 0.99f) "Siap!" else "Memuat...",
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = Color(0xFFFFF8E1)
            )
            Spacer(Modifier.width(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF9AF53D), Color(0xFF56C91C))
                        )
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
                    .clickable(onClick = onEnterNow)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("boot_start_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Mulai membaca",
                    tint = Color(0xFF1F4A07),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Mulai",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFF1F4A07)
                )
            }
        }
    }
}

/**
 * Smooth top-to-bottom feathered eyelid curtain + joyful smiling crescent arc (`^ ^`)
 * blended seamlessly into each character's real painted fur color.
 */
private fun DrawScope.drawFeatheredEyelidBlink(
    eye: EyeOverlaySpec,
    mapX: (Float) -> Float,
    mapY: (Float) -> Float,
    drawnW: Float,
    drawnH: Float,
    blink: Float,
    timeSec: Float
) {
    val cx = mapX(eye.cx)
    val cy = mapY(eye.cy)
    val rx = eye.rx * drawnW
    val ry = eye.ry * drawnH

    withTransform({
        rotate(degrees = eye.rotationDeg, pivot = Offset(cx, cy))
    }) {
        if (blink > 0.02f) {
            // Smooth feathered eyelid patch closing downward so there is NO hard cut!
            val closeAlpha = ((blink - 0.02f) / 0.34f).coerceIn(0f, 1f)
            val lidDrop = (blink * 1.15f).coerceIn(0f, 1f)
            val eyeTop = cy - ry * 1.06f
            val eyeHeight = ry * 2.12f * lidDrop

            // Upper eyelid curtain
            drawOval(
                color = eye.lidColor.copy(alpha = closeAlpha * 0.96f),
                topLeft = Offset(cx - rx * 1.08f, eyeTop),
                size = Size(rx * 2.16f, eyeHeight.coerceAtLeast(2f))
            )
            // Soft outer halo so eyelid edges blend gently into painted shading
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        eye.lidColor.copy(alpha = closeAlpha * 0.98f),
                        eye.lidColor.copy(alpha = closeAlpha * 0.85f),
                        eye.lidColor.copy(alpha = 0f)
                    ),
                    center = Offset(cx, cy),
                    radius = max(rx, ry) * 1.24f
                ),
                topLeft = Offset(cx - rx * 1.24f, cy - ry * 1.24f),
                size = Size(rx * 2.48f, ry * 2.48f)
            )

            // Smoothly fade in cute happy smiling crescent arc (`^ ^`) as eye closes!
            val smileAlpha = ((blink - 0.42f) / 0.38f).coerceIn(0f, 1f)
            if (smileAlpha > 0.02f) {
                val strokeW = (rx * 0.24f).coerceAtLeast(3.2f)
                val arcPath = Path().apply {
                    moveTo(cx - rx * 0.78f, cy + ry * 0.24f)
                    quadraticTo(
                        cx,
                        cy - ry * 0.68f,
                        cx + rx * 0.78f,
                        cy + ry * 0.24f
                    )
                }
                drawPath(
                    path = arcPath,
                    color = eye.smileColor.copy(alpha = smileAlpha),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        } else {
            // Subtle live eye-glint twinkle when eye is sparkling open!
            val twinkle = ((sin(timeSec * 3.8f + eye.cx * 17f) + 1f) * 0.5f)
            val glintAlpha = (twinkle * 0.45f).coerceIn(0f, 0.45f)
            if (glintAlpha > 0.08f) {
                drawSparkleStar(
                    center = Offset(cx - rx * 0.26f, cy - ry * 0.28f),
                    radius = rx * (0.28f + twinkle * 0.14f),
                    color = Color.White.copy(alpha = glintAlpha)
                )
            }
        }
    }
}

private fun DrawScope.drawSunbeams(
    drawnW: Float,
    drawnH: Float,
    offsetX: Float,
    offsetY: Float,
    timeSec: Float
) {
    val pulse = 0.09f + sin(timeSec * 1.1f) * 0.03f
    listOf(0.06f to 0.14f, 0.26f to 0.18f, 0.54f to 0.15f).forEachIndexed { idx, (startFrac, widthFrac) ->
        val drift = sin(timeSec * 0.65f + idx * 1.7f) * drawnW * 0.02f
        val x0 = offsetX + startFrac * drawnW + drift
        val rayW = widthFrac * drawnW
        val path = Path().apply {
            moveTo(x0, offsetY)
            lineTo(x0 + rayW * 0.55f, offsetY)
            lineTo(x0 + rayW * 1.65f, offsetY + drawnH * 0.58f)
            lineTo(x0 + rayW * 0.65f, offsetY + drawnH * 0.58f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFF8C4).copy(alpha = pulse),
                    Color.Transparent
                ),
                startY = offsetY,
                endY = offsetY + drawnH * 0.58f
            )
        )
    }
}

private fun DrawScope.drawFlutteringButterfly(
    center: Offset,
    sizePx: Float,
    wingPhase: Float,
    color: Color
) {
    val flap = 0.42f + 0.58f * kotlin.math.abs(sin(wingPhase))
    // Left & right fluttering wings
    listOf(-1f, 1f).forEach { side ->
        val wx = center.x + side * sizePx * 0.58f * flap
        drawOval(
            color = color.copy(alpha = 0.90f),
            topLeft = Offset(wx - sizePx * 0.52f * flap, center.y - sizePx * 0.48f),
            size = Size((sizePx * 1.04f * flap).coerceAtLeast(2f), sizePx * 0.68f)
        )
        drawOval(
            color = color.copy(alpha = 0.78f),
            topLeft = Offset(wx - sizePx * 0.34f * flap, center.y + sizePx * 0.06f),
            size = Size((sizePx * 0.68f * flap).coerceAtLeast(2f), sizePx * 0.46f)
        )
    }
    drawOval(
        color = Color(0xFF4B2C16),
        topLeft = Offset(center.x - sizePx * 0.12f, center.y - sizePx * 0.28f),
        size = Size(sizePx * 0.24f, sizePx * 0.62f)
    )
}

private fun DrawScope.drawSparkleStar(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.30f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner, center.y - inner, center.x + radius, center.y)
        quadraticTo(center.x + inner, center.y + inner, center.x, center.y + radius)
        quadraticTo(center.x - inner, center.y + inner, center.x - radius, center.y)
        quadraticTo(center.x - inner, center.y - inner, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
}

/**
 * Smooth organic single-blink curve (0f open -> 1f closed happy smile -> 0f open).
 */
private fun computeSmoothBlink(timeSec: Float, period: Float, offset: Float): Float {
    val cycle = (timeSec + offset) % period
    val blinkLen = 0.42f
    return if (cycle < blinkLen) {
        sin((cycle / blinkLen) * PI.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
}

/**
 * Joyful double smiling blink triggered immediately when a toddler taps any mascot!
 */
private fun computeDoubleBlink(elapsedSec: Float): Float {
    return when {
        elapsedSec in 0f..0.44f -> sin((elapsedSec / 0.44f) * PI.toFloat()).coerceIn(0f, 1f)
        elapsedSec in 0.56f..1.00f -> sin(((elapsedSec - 0.56f) / 0.44f) * PI.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
}
