package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val startXFraction: Float,
    val angleRad: Float,
    val speed: Float,
    val sizeDp: Float,
    val color: Color,
    val spinSpeed: Float,
    val isCircle: Boolean
)

/**
 * Celebratory confetti burst overlay triggered whenever `burstKey` increments.
 */
@Composable
fun ConfettiBurstOverlay(
    burstKey: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }

    val particles = remember(burstKey) {
        if (burstKey == 0) emptyList()
        else {
            val palette = listOf(
                Color(0xFFF5A623),
                Color(0xFF22C55E),
                Color(0xFF3B82F6),
                Color(0xFFEC4899),
                Color(0xFF8B5CF6),
                Color(0xFFEF4444),
                Color(0xFFFACC15)
            )
            List(52) {
                ConfettiParticle(
                    startXFraction = 0.25f + Random.nextFloat() * 0.50f,
                    angleRad = (-Math.PI * (0.20 + Random.nextDouble() * 0.60)).toFloat(),
                    speed = 320f + Random.nextFloat() * 440f,
                    sizeDp = 7f + Random.nextFloat() * 8f,
                    color = palette[Random.nextInt(palette.size)],
                    spinSpeed = (Random.nextFloat() - 0.5f) * 720f,
                    isCircle = Random.nextBoolean()
                )
            }
        }
    }

    LaunchedEffect(burstKey) {
        if (burstKey > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1250, easing = LinearEasing)
            )
        }
    }

    if (burstKey > 0 && progress.value < 1f && particles.isNotEmpty()) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val t = progress.value
            val alpha = (1f - t * t).coerceIn(0f, 1f)
            val gravity = 980f
            val originY = size.height * 0.42f

            particles.forEach { p ->
                val vx = cos(p.angleRad) * p.speed
                val vy = sin(p.angleRad) * p.speed
                val x = size.width * p.startXFraction + vx * t
                val y = originY + vy * t + 0.5f * gravity * t * t
                val pxSize = p.sizeDp * density * (1f - t * 0.25f)
                val c = p.color.copy(alpha = alpha)

                if (p.isCircle) {
                    drawCircle(color = c, radius = pxSize / 2f, center = Offset(x, y))
                } else {
                    rotate(degrees = p.spinSpeed * t, pivot = Offset(x, y)) {
                        drawRect(
                            color = c,
                            topLeft = Offset(x - pxSize / 2f, y - pxSize * 0.3f),
                            size = Size(pxSize, pxSize * 0.6f)
                        )
                    }
                }
            }
        }
    }
}
