package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RacingOrange
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Adrenaline-pumping speed sensation overlay (active above 100 km/h):
 * - Tapered radial anime/arcade speed streaks flying outward from the vanishing point
 * - Progressive tunnel vignette & warm/cyan edge glow
 * - Nitro warp arcs pulsing near the screen sides above 180 km/h or with Nitro
 */
@Composable
fun SpeedRushOverlay(
    speedKmh: Int,
    isNitroActive: Boolean,
    modifier: Modifier = Modifier
) {
    if (speedKmh < 100 && !isNitroActive) return

    val intensity = when {
        isNitroActive -> ((speedKmh - 80f) / 140f).coerceIn(0.65f, 1.0f)
        else -> ((speedKmh - 100f) / 150f).coerceIn(0.16f, 1.0f)
    }
    val hyper = ((speedKmh - 190f) / 80f).coerceIn(0f, 1f)

    val transition = rememberInfiniteTransition(label = "speedRush")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isNitroActive) 340 else 520, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rushPhase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.52f
        val maxR = hypot(cx, cy)

        // 1. Peripheral tunnel vignette + glowing edge tint
        val edgeColor = when {
            isNitroActive -> Color(0xFF003B5C)
            hyper > 0.35f -> Color(0xFF3A1208)
            else -> Color(0xFF070C1C)
        }
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    (0.54f - intensity * 0.14f) to Color.Transparent,
                    1.0f to edgeColor.copy(alpha = 0.28f + intensity * 0.42f)
                ),
                center = Offset(cx, cy),
                radius = maxR
            )
        )

        // 2. Chromatic side energy arcs on high speed / Nitro
        if (isNitroActive || hyper > 0.1f) {
            val arcAlpha = (if (isNitroActive) 0.42f else hyper * 0.30f) * (0.7f + sin(phase * 2f * PI.toFloat()) * 0.3f)
            val arcColorLeft = if (isNitroActive) NitroCyan else RacingOrange
            val arcColorRight = if (isNitroActive) Color(0xFF56F0FF) else Color(0xFFFFD166)
            val arcSize = Size(size.width * 0.92f, size.height * 0.96f)
            val topLeft = Offset((size.width - arcSize.width) * 0.5f, (size.height - arcSize.height) * 0.5f)
            drawArc(
                color = arcColorLeft.copy(alpha = arcAlpha),
                startAngle = 148f,
                sweepAngle = 64f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 4f + intensity * 6f)
            )
            drawArc(
                color = arcColorRight.copy(alpha = arcAlpha),
                startAngle = -32f,
                sweepAngle = 64f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 4f + intensity * 6f)
            )
        }

        // 3. Tapered needle-sharp radial speed lines (44 layered streaks!)
        val lineCount = 44
        val basePath = Path()
        for (i in 0 until lineCount) {
            val seed = (i * 0.6180339f) % 1f
            val angle = (i.toFloat() / lineCount) * 2f * PI.toFloat() + seed * 0.12f
            val progress = (phase + seed * 3.1f) % 1f

            // Stagger inner start so the center road stays completely readable
            val minClear = maxR * (0.58f - intensity * 0.19f)
            val travel = maxR * 0.62f * progress
            val innerR = minClear + travel * 0.55f
            val outerR = (innerR + maxR * (0.14f + intensity * 0.24f + (i % 3) * 0.04f)).coerceAtMost(maxR * 1.15f)
            if (innerR >= outerR) continue

            val ca = cos(angle)
            val sa = sin(angle)
            val perpX = -sa
            val perpY = ca
            val halfThick = (1.1f + (i % 4) * 0.85f) * (0.65f + intensity * 1.2f)

            val tipX = cx + ca * innerR
            val tipY = cy + sa * innerR
            val endX = cx + ca * outerR
            val endY = cy + sa * outerR

            val fade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
            val alpha = fade * (0.20f + intensity * 0.52f)
            val strokeColor = when {
                isNitroActive && i % 2 == 0 -> NitroCyan.copy(alpha = alpha)
                isNitroActive -> Color(0xFFE0FFFF).copy(alpha = alpha * 0.9f)
                hyper > 0.25f && i % 5 == 0 -> RacingOrange.copy(alpha = alpha * 0.92f)
                else -> Color.White.copy(alpha = alpha * 0.78f)
            }

            basePath.reset()
            basePath.moveTo(tipX, tipY)
            basePath.lineTo(endX + perpX * halfThick, endY + perpY * halfThick)
            basePath.lineTo(endX - perpX * halfThick, endY - perpY * halfThick)
            basePath.close()
            drawPath(path = basePath, color = strokeColor)
        }
    }
}
