package com.dashboard.components

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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

private const val SideBlinkHalfPeriodMs = 50L

@Composable
fun SideLights(
    modifier: Modifier = Modifier,
    active: Boolean,
    color: Color,
    amount: Int
) {
    var blinkAlpha by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(active) {
        if (!active) {
            blinkAlpha = 1f
            return@LaunchedEffect
        }

        val fullPeriodMs = SideBlinkHalfPeriodMs * 2L
        while (true) {
            withFrameNanos {
                val phase = (SystemClock.uptimeMillis() % fullPeriodMs).toFloat() / SideBlinkHalfPeriodMs
                blinkAlpha = if (phase <= 1f) phase else 2f - phase
            }
        }
    }

    val borderColor = remember(color) { color.copy(alpha = 0.5f) }

    Canvas(
        modifier = modifier.fillMaxWidth()
    ) {
        if (amount <= 0) return@Canvas

        val strokePx = 1.dp.toPx()
        val maxRadiusByWidth = (size.width - strokePx * 2f) * 0.5f
        val slotHeight = size.height / amount
        val radius = minOf(maxRadiusByWidth, slotHeight * 0.4f, 12.dp.toPx()).coerceAtLeast(1f)
        val cx = size.width * 0.5f

        val dotColor = if (active) color.copy(alpha = blinkAlpha) else Color.Black

        for (i in 0 until amount) {
            val cy = slotHeight * (i + 0.5f)
            val center = Offset(cx, cy)

            drawCircle(color = dotColor, radius = radius, center = center)
            drawCircle(
                color = borderColor,
                radius = radius,
                center = center,
                style = Stroke(width = strokePx)
            )
        }
    }
}
