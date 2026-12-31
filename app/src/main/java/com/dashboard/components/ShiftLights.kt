package com.dashboard.components

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private val ShiftDotColors = arrayOf(
    Color(0xFF00FF00), Color(0xFF00FF00), Color(0xFF00FF00),
    Color(0xFF00FF00), Color(0xFF00FF00), Color(0xFF00FF00),
    Color(0xFF0000FF), Color(0xFF0000FF), Color(0xFF0000FF),
    Color(0xFF0000FF), Color(0xFF0000FF), Color(0xFF0000FF),
    Color(0xFFFF0000), Color(0xFFFF0000), Color(0xFFFF0000),
    Color(0xFFFF0000)
)

private val ShiftBorderColor = Color(0x80FFFFFF)
private const val BlinkHalfPeriodMs = 50L

@Composable
fun ShiftLights(
    shiftPoint: Float,
    minRpmLights: Float,
    rpmProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val isShiftActive by remember(shiftPoint) {
        derivedStateOf { rpmProvider() >= shiftPoint }
    }

    var blinkAlpha by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(isShiftActive) {
        if (!isShiftActive) {
            blinkAlpha = 1f
            return@LaunchedEffect
        }

        val fullPeriodMs = BlinkHalfPeriodMs * 2L
        while (true) {
            withFrameNanos {
                val phase = (SystemClock.uptimeMillis() % fullPeriodMs).toFloat() / BlinkHalfPeriodMs
                val tri = if (phase <= 1f) phase else 2f - phase
                blinkAlpha = 0.25f + tri * 0.70f
            }
        }
    }

    Canvas(
        modifier = modifier.fillMaxSize(),
    ) {
        val rpm = rpmProvider()
        val count = ShiftDotColors.size
        val span = (shiftPoint - minRpmLights).coerceAtLeast(1f)
        val stepRpm = span / count

        val radius = minOf(size.height * 0.4f, size.width / (count * 3f))
        val spacing = (size.width - radius * 2f * count) / (count + 1f)
        val cy = size.height * 0.5f
        val strokePx = 1.dp.toPx()

        val shiftActive = rpm >= shiftPoint
        val activeAlpha = if (shiftActive) blinkAlpha else 1.5f

        for (i in 0 until count) {
            val cx = spacing + radius + i * (radius * 2f + spacing)
            val threshold = minRpmLights + i * stepRpm
            val center = Offset(cx, cy)

            val color = when {
                shiftActive -> Color.White.copy(alpha = activeAlpha)
                rpm >= threshold -> ShiftDotColors[i]
                else -> Color.Black
            }

            drawCircle(color = color, radius = radius, center = center)
            drawCircle(
                color = ShiftBorderColor,
                radius = radius,
                center = center,
                style = Stroke(width = strokePx)
            )
        }
    }
}
