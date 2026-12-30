package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StarParticle(
    val angleRad: Float,
    val distanceFraction: Float,
    val sizeDp: Float,
    val color: Color,
    val spinDeg: Float
)

/**
 * Gentle floating stars appreciation effect shown when a toddler touches an animal.
 * Smooth fade and float — never flashes rapidly.
 */
@Composable
fun StarBurstOverlay(
    triggerKey: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (!enabled || triggerKey == 0) return

    val progress = remember { Animatable(0f) }
    val particles = remember(triggerKey) {
        val colors = listOf(
            Color(0xFFFFD84D),
            Color(0xFFFF8BA7),
            Color(0xFF56CCF2),
            Color(0xFF6FCF97),
            Color(0xFFFFA94D)
        )
        List(10) { idx ->
            val angle = ((idx * 36f) - 18f + (triggerKey % 15)) * (PI / 180.0).toFloat()
            StarParticle(
                angleRad = angle,
                distanceFraction = 0.24f + (idx % 3) * 0.08f,
                sizeDp = if (idx % 2 == 0) 20f else 14f,
                color = colors[(idx + triggerKey) % colors.size],
                spinDeg = if (idx % 2 == 0) 55f else -45f
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing)
        )
    }

    val p = progress.value
    if (p <= 0f || p >= 1f) return

    val alpha = when {
        p < 0.22f -> p / 0.22f
        p > 0.68f -> (1f - p) / 0.32f
        else -> 1f
    }.coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height * 0.46f)
        val maxDist = size.minDimension * 0.92f

        particles.forEach { star ->
            val dist = maxDist * star.distanceFraction * (0.28f + 0.72f * p)
            val lift = -p * 42f
            val pos = Offset(
                center.x + cos(star.angleRad) * dist,
                center.y + sin(star.angleRad) * dist + lift
            )
            val scale = (0.5f + sin(p * PI).toFloat() * 0.75f).coerceAtLeast(0.1f)
            val radius = star.sizeDp * density * 0.65f * scale

            withTransform({
                rotate(star.spinDeg * p, pivot = pos)
            }) {
                drawFivePointStar(pos, radius, star.color.copy(alpha = alpha * 0.92f))
            }
        }
    }
}

private fun DrawScope.drawFivePointStar(center: Offset, outerRadius: Float, color: Color) {
    val innerRadius = outerRadius * 0.46f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}
