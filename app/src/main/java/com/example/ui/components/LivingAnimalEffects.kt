package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.data.model.AnimalHotspot
import com.example.data.model.LocomotionGait
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Full-spread locomotion effects synced strictly to ActorPose:
 * - Soft dust/meadow puffs trailing behind hooves & paws (opposite movingDir!)
 * - Shimmering pond splash droplets & ripple rings for Bebek & Katak
 * - Drifting warm feathers for Ayam & Burung
 * - Fluttering jungle leaves for Monyet
 * - Dynamic speed lines behind fast runners, hoppers & flyers
 * - Heavy stomp ground-thump oval rings for Sapi, Gajah & Dinosaurus
 * - Sound wave arcs & rising musical notes anchored right at the open calling mouth!
 */
@Composable
fun LivingAnimalEffects(
    hotspot: AnimalHotspot,
    pose: ActorPose,
    animProgress: Float,       // 0f..1f
    mouthAmplitude: Float,     // 0f..1f
    modifier: Modifier = Modifier,
    sceneOffsetX: Float = 0f,
    sceneOffsetY: Float = 0f,
    sceneWidth: Float = -1f,
    sceneHeight: Float = -1f
) {
    if (animProgress <= 0f || animProgress >= 1f) return

    val p = animProgress.coerceIn(0f, 1f)
    val fade = when {
        p < 0.08f -> p / 0.08f
        p > 0.90f -> (1f - p) / 0.10f
        else -> 1f
    }.coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = if (sceneWidth > 0f) sceneWidth else size.width
        val h = if (sceneHeight > 0f) sceneHeight else size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val animalH = hotspot.displayHeightFrac * h
        val animalW = animalH * 1.15f
        val minD = minOf(animalW, animalH).coerceAtLeast(48f)

        val cx = sceneOffsetX + pose.centerX * w
        val groundY = sceneOffsetY + hotspot.anchorBottomY * h
        val curCy = sceneOffsetY + (pose.bottomY - hotspot.displayHeightFrac * 0.48f) * h
        val dir = pose.movingDir

        // Approximate open mouth position following the animal's actual facing direction
        val mx = cx + dir * animalW * 0.34f
        val my = sceneOffsetY + (pose.bottomY - hotspot.displayHeightFrac * 0.68f) * h

        // 1. Speed / wind lines behind fast runners, hoppers & flyers
        if (pose.speedIntensity > 0.25f) {
            val trailAlpha = (pose.speedIntensity * fade * 0.58f).coerceIn(0f, 0.62f)
            val startX = cx - dir * animalW * 0.34f
            repeat(3) { i ->
                val lineY = curCy + (i - 1) * animalH * 0.18f
                val pulseLen = animalW * (0.14f + 0.10f * abs(sin(p * 16f + i * 1.4f)))
                drawLine(
                    color = Color.White.copy(alpha = trailAlpha * (1f - i * 0.16f)),
                    start = Offset(startX, lineY),
                    end = Offset(startX - dir * pulseLen, lineY + (if (hotspot.gait == LocomotionGait.FLY_ARC) 6f else 0f)),
                    strokeWidth = (4.5f - i * 0.9f).coerceAtLeast(2f),
                    cap = StrokeCap.Round
                )
            }
        }

        // 2. Character-specific trail particles synced to actual moving feet/wings
        when (hotspot.gait) {
            LocomotionGait.FLY_ARC, LocomotionGait.SCUTTLE_FLUTTER -> {
                val isInsect = hotspot.animalId == "lebah" || hotspot.animalId == "nyamuk"
                if (isInsect) {
                    val sparkCol = if (hotspot.animalId == "lebah") Color(0xFFFFEE58) else Color(0xFFE1F5FE)
                    repeat(4) { i ->
                        val drift = ((p * 3.8f + i * 0.25f) % 1f)
                        val sAlpha = sin(drift * PI.toFloat()) * fade * 0.82f
                        val sx = cx - dir * animalW * (0.14f + drift * 0.36f) + sin(drift * 9f + i) * 8f
                        val sy = curCy + (i - 1.5f) * animalH * 0.14f + sin(drift * 6f + i) * 6f
                        drawSparkle(Offset(sx, sy), 5f + (i % 2) * 2.5f, sparkCol.copy(alpha = sAlpha))
                    }
                } else {
                    repeat(4) { i ->
                        val drift = ((p * 3.0f + i * 0.25f) % 1f)
                        val fAlpha = sin(drift * PI.toFloat()) * fade * 0.85f
                        val fx = cx - dir * animalW * (0.12f + drift * 0.34f) + sin(drift * 6f + i) * 12f
                        val fy = curCy + (i - 1.5f) * animalH * 0.14f + drift * animalH * 0.20f
                        withTransform({ rotate(sin(drift * 8f + i) * 32f, pivot = Offset(fx, fy)) }) {
                            drawOval(
                                color = Color(0xFFFFE082).copy(alpha = fAlpha),
                                topLeft = Offset(fx - 9f, fy - 3.5f),
                                size = Size(18f, 7f)
                            )
                        }
                    }
                }
            }

            LocomotionGait.WALL_SCURRY -> {
                repeat(4) { i ->
                    val localT = ((p * 3.8f + i * 0.25f) % 1f)
                    val sx = cx - dir * animalW * (0.14f + localT * 0.34f)
                    val sy = curCy + (if (i % 2 == 0) 6f else -4f)
                    drawSparkle(Offset(sx, sy), 5f + (i % 2) * 2f, Color(0xFFFFE082).copy(alpha = fade * (1f - localT) * 0.85f))
                }
            }

            LocomotionGait.WADDLE_WALK, LocomotionGait.BIG_HOP -> {
                val isWater = hotspot.animalId == "bebek" || hotspot.animalId == "katak"
                if (isWater) {
                    val ripPhase = (p * 4f) % 1f
                    val rAlpha = (1f - ripPhase) * fade * 0.65f
                    drawOval(
                        color = Color(0xFFB3E5FC).copy(alpha = rAlpha),
                        topLeft = Offset(cx - animalW * (0.25f + ripPhase * 0.34f), groundY - 12f),
                        size = Size(animalW * (0.50f + ripPhase * 0.68f), 24f),
                        style = Stroke(width = 3.5f)
                    )
                }
                val splashColor = if (isWater) Color(0xFF81D4FA) else Color(0xFFFFF8E1)
                repeat(4) { i ->
                    val side = if (i % 2 == 0) -1f else 1f
                    val localT = ((p * 3.8f + i * 0.24f) % 1f)
                    val arcY = -sin(localT * PI.toFloat()) * minD * 0.16f
                    val px = cx + side * minD * (0.10f + localT * 0.26f) - dir * 8f
                    drawCircle(
                        color = splashColor.copy(alpha = fade * (1f - localT) * 0.85f),
                        radius = (5f + (i % 2) * 3f),
                        center = Offset(px, groundY + arcY)
                    )
                }
            }

            LocomotionGait.SLITHER_GLIDE -> {
                repeat(4) { i ->
                    val localT = ((p * 3.5f + i * 0.25f) % 1f)
                    val sx = cx - dir * animalW * (0.10f + localT * 0.34f)
                    val sy = groundY - sin(localT * PI.toFloat()) * 14f
                    drawSparkle(Offset(sx, sy), 6f + (i % 2) * 3f, Color(0xFFC5E1A5).copy(alpha = fade * (1f - localT)))
                }
            }

            LocomotionGait.BRANCH_SWING -> {
                repeat(3) { i ->
                    val localT = ((p * 2.8f + i * 0.33f) % 1f)
                    val lx = cx + sin(localT * 6f + i) * animalW * 0.36f
                    val ly = curCy - animalH * 0.10f + localT * animalH * 0.55f
                    withTransform({ rotate(localT * 140f + i * 40f, pivot = Offset(lx, ly)) }) {
                        drawOval(
                            color = Color(0xFF9CCC65).copy(alpha = fade * (1f - localT) * 0.85f),
                            topLeft = Offset(lx - 9f, ly - 4f),
                            size = Size(18f, 8f)
                        )
                    }
                }
            }

            else -> {
                // Realistic trailing dust puffs kicked up behind alternating stepping feet!
                val isHeavy = hotspot.gait == LocomotionGait.STOMP_MARCH || hotspot.gait == LocomotionGait.HEAVY_WALK
                val puffBase = if (isHeavy) 0.095f else 0.068f
                repeat(4) { i ->
                    val localT = ((p * 4.8f + i * 0.25f) % 1f)
                    val puffAlpha = sin(localT * PI.toFloat()) * fade * (if (isHeavy) 0.62f else 0.48f)
                    val trailX = cx - dir * (animalW * (0.08f + localT * 0.34f)) + (if (i % 2 == 0) -6f else 6f)
                    val trailY = groundY - localT * minD * 0.14f
                    drawCircle(
                        color = Color(0xFFFFFBF0).copy(alpha = puffAlpha),
                        radius = minD * (puffBase * (0.55f + localT * 0.65f)),
                        center = Offset(trailX, trailY)
                    )
                }
                if (isHeavy && pose.stepBeat > 0.38f) {
                    val ringAlpha = (pose.stepBeat - 0.38f) * fade * 0.55f
                    drawOval(
                        color = Color(0xFFFFECB3).copy(alpha = ringAlpha),
                        topLeft = Offset(cx - animalW * 0.40f, groundY - 13f),
                        size = Size(animalW * 0.80f, 26f),
                        style = Stroke(width = 4f)
                    )
                }
            }
        }

        // 3. Sound waves & rising musical notes synced prominently while calling mouth is open!
        val soundBoost = if (pose.isCallingMouth) 1f else (mouthAmplitude * 0.8f).coerceIn(0f, 1f)
        if (soundBoost > 0.15f) {
            val waveBaseR = minD * 0.085f
            listOf(1.0f, 1.55f).forEachIndexed { idx, mult ->
                val arcAlpha = fade * soundBoost * (0.90f - idx * 0.28f)
                val r = waveBaseR * mult * (0.85f + mouthAmplitude * 0.35f)
                val startAngle = if (dir > 0) -45f else 135f
                drawArc(
                    color = Color(0xFFFFF59D).copy(alpha = arcAlpha),
                    startAngle = startAngle,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(mx - r, my - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                )
            }
        }

        val noteColors = listOf(Color(0xFFFFD54F), Color(0xFFFF8A65), Color(0xFFFFFFFF))
        repeat(3) { i ->
            val delay = 0.28f + i * 0.10f
            val localP = ((p - delay) / 0.46f).coerceIn(0f, 1f)
            if (localP > 0f && localP < 1f) {
                val nAlpha = sin(localP * PI.toFloat()) * 0.94f
                val sway = sin(localP * 4f * PI.toFloat() + i * 1.4f) * minD * 0.055f
                val nx = mx + dir * (minD * 0.06f * (i + 1) * localP) + sway
                val ny = my - localP * minD * (0.36f + i * 0.05f)
                val nScale = minD * (0.046f + (i % 2) * 0.012f) * (0.6f + 0.4f * sin(localP * PI.toFloat()))
                drawMusicNote(Offset(nx, ny), nScale, noteColors[i % noteColors.size].copy(alpha = nAlpha))
            }
        }
    }
}

private fun DrawScope.drawMusicNote(center: Offset, size: Float, color: Color) {
    drawOval(
        color = color,
        topLeft = Offset(center.x - size * 0.6f, center.y + size * 0.15f),
        size = Size(size * 0.75f, size * 0.55f)
    )
    drawLine(
        color = color,
        start = Offset(center.x + size * 0.08f, center.y + size * 0.35f),
        end = Offset(center.x + size * 0.08f, center.y - size * 0.85f),
        strokeWidth = (size * 0.18f).coerceAtLeast(3f),
        cap = StrokeCap.Round
    )
    val flag = Path().apply {
        moveTo(center.x + size * 0.08f, center.y - size * 0.85f)
        quadraticTo(
            center.x + size * 0.85f, center.y - size * 0.55f,
            center.x + size * 0.52f, center.y - size * 0.12f
        )
    }
    drawPath(flag, color = color, style = Stroke(width = (size * 0.18f).coerceAtLeast(3f), cap = StrokeCap.Round))
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.32f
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
