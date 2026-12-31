package com.dashboard.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WedgeRpmBar(
    modifier: Modifier = Modifier,
    currentRpm: Float,
    maxRpm: Float = 8000f,
    redlineRpm: Float,
    currentGear: String,
    currentSpd: Float,
    segmentsCount: Int? = null,
    segmentHeight: Dp = 32.dp,
    startPadding: Dp = 26.dp,
    endPadding: Dp = 26.dp,
    tickOffset: Dp = 0.dp,
    tickLength: Dp = 6.dp,
    textOffset: Dp = 30.dp,
    showTicks: Boolean = true
) {
    val density = LocalDensity.current
    val tickPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = with(density) { 24.dp.toPx() }
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
    }
    val textHeightPx = remember(tickPaint) {
        tickPaint.descent() - tickPaint.ascent()
    }
    val baselineShift = remember(tickPaint) {
        -(tickPaint.descent() + tickPaint.ascent()) / 2f
    }

    val safeMaxRpm = maxRpm.coerceAtLeast(1000f)
    val safeRedline = redlineRpm.coerceIn(safeMaxRpm * 0.4f, safeMaxRpm)
    val effectiveSegmentsCount = remember(segmentsCount, safeMaxRpm) {
        (segmentsCount ?: (safeMaxRpm / 100f).toInt()).coerceIn(16, 120)
    }
    val progress = (currentRpm / safeMaxRpm).coerceIn(0f, 1f)
    val activeSegments = (progress * effectiveSegmentsCount).toInt()
    val tickStep = if (safeMaxRpm <= 9000f) 1000 else 2000


    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            if (width <= 1f || height <= 1f) return@Canvas

            val padStart = startPadding.toPx()
            val padEnd = endPadding.toPx()
            val segHeightPx = segmentHeight.toPx()
            val tickLenPx = tickLength.toPx()
            val tickOffsetPx = tickOffset.toPx()
            val textOffsetPx = textOffset.toPx()

            val tickAreaH = if (showTicks) {
                (tickLenPx + textOffsetPx + textHeightPx * 0.6f).coerceAtLeast(24.dp.toPx())
            } else {
                4.dp.toPx()
            }

            val topPad = (segHeightPx + 4.dp.toPx()).coerceAtMost(height * 0.45f)
            val bottomPad = tickAreaH.coerceAtMost(height * 0.48f)

            val spanW = (width - padStart - padEnd).coerceAtLeast(1f)
            val spanH = (height - topPad - bottomPad).coerceAtLeast(1f)

            val radius = ((spanW * spanW) / (8f * spanH) + spanH / 2f).coerceAtLeast(spanH)
            val arcCenter = Offset(
                x = padStart + spanW / 2f,
                y = topPad + radius
            )

            val leftPt = Offset(padStart, height - bottomPad)
            val rightPt = Offset(width - padEnd, height - bottomPad)

            val startAngleDeg = Math.toDegrees(
                atan2((leftPt.y - arcCenter.y).toDouble(), (leftPt.x - arcCenter.x).toDouble())
            ).toFloat()
            val endAngleDeg = Math.toDegrees(
                atan2((rightPt.y - arcCenter.y).toDouble(), (rightPt.x - arcCenter.x).toDouble())
            ).toFloat()

            val sweepAngleDeg = ((endAngleDeg - startAngleDeg) + 360f) % 360f
            if (sweepAngleDeg <= 1f) return@Canvas

            val gapDeg = (sweepAngleDeg / effectiveSegmentsCount) * 0.22f
            val segSweepDeg = ((sweepAngleDeg - gapDeg * (effectiveSegmentsCount - 1)) / effectiveSegmentsCount)
                .coerceAtLeast(0.4f)

            val green = Color(0xFF22C55E)
            val yellow = Color(0xFFEAB308)
            val orange = Color(0xFFF97316)
            val red = Color(0xFFEF4444)
            val redlineFrac = (safeRedline / safeMaxRpm).coerceIn(0.1f, 1f)

            val segChordPx = (2f * radius * sin(Math.toRadians((segSweepDeg / 2f).toDouble())).toFloat())
                .coerceAtLeast(1.5f)
            val localHeight = segHeightPx.coerceAtMost((topPad - 2.dp.toPx()).coerceAtLeast(4f))

            for (i in 0 until effectiveSegmentsCount) {
                val tMid = (i + 0.5f) / effectiveSegmentsCount
                val angleDeg = startAngleDeg + i * (segSweepDeg + gapDeg) + segSweepDeg / 2f

                val segColor = when {
                    tMid >= redlineFrac -> {
                        val k = ((tMid - redlineFrac) / (1f - redlineFrac)).coerceIn(0f, 1f)
                        lerp(orange, red, k)
                    }
                    tMid >= redlineFrac * 0.72f -> {
                        val k = ((tMid - redlineFrac * 0.72f) / (redlineFrac * 0.28f)).coerceIn(0f, 1f)
                        lerp(yellow, orange, k)
                    }
                    else -> {
                        val k = (tMid / (redlineFrac * 0.72f)).coerceIn(0f, 1f)
                        lerp(green, yellow, k)
                    }
                }

                val color = if (i < activeSegments) segColor else Color(0xFF242933)

                rotate(degrees = angleDeg + 90f, pivot = arcCenter) {
                    drawRect(
                        color = color,
                        topLeft = Offset(arcCenter.x - segChordPx / 2f, arcCenter.y - radius - localHeight),
                        size = Size(segChordPx, localHeight)
                    )
                }
            }

            drawArc(
                color = Color.White.copy(alpha = 0.35f),
                startAngle = startAngleDeg,
                sweepAngle = sweepAngleDeg,
                useCenter = false,
                topLeft = Offset(arcCenter.x - radius, arcCenter.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )

            if (showTicks) {
                val ticksCount = (safeMaxRpm / tickStep).toInt()
                val canvas = drawContext.canvas.nativeCanvas
                val labelRadius = radius + tickLenPx - textOffsetPx - tickOffsetPx

                for (i in 0..ticksCount) {
                    val rpmVal = i * tickStep
                    val frac = (rpmVal / safeMaxRpm).coerceIn(0f, 1f)
                    val angleDeg = startAngleDeg + sweepAngleDeg * frac
                    val angleRad = Math.toRadians(angleDeg.toDouble())
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    val isRed = rpmVal >= safeRedline
                    val major = i % 2 == 0 || ticksCount <= 8

                    val startR = radius + tickOffsetPx
                    val endR = startR + (if (major) tickLenPx else tickLenPx * 0.55f)
                    drawLine(
                        color = if (isRed) red else Color.White.copy(alpha = 0.5f),
                        start = Offset(arcCenter.x + startR * cosA, arcCenter.y + startR * sinA),
                        end = Offset(arcCenter.x + endR * cosA, arcCenter.y + endR * sinA),
                        strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx()
                    )

                    if (major) {
                        val labelX = arcCenter.x + labelRadius * cosA
                        val labelY = arcCenter.y + labelRadius * sinA + baselineShift
                        tickPaint.color = if (isRed) {
                            android.graphics.Color.RED
                        } else {
                            android.graphics.Color.WHITE
                        }
                        tickPaint.alpha = 170

                        canvas.drawText(
                            (rpmVal / 1000).toString(),
                            labelX,
                            labelY,
                            tickPaint
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom
        ) {
            SimpleCompound(
                title = "RPM",
                value = currentRpm.toInt().toString(),
                valueFontSize = 40.sp,
                borderColor = Color.White.copy(alpha = 0f),
                backgroundColor = Color.White.copy(alpha = 0f),
                titleColor = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.width(150.dp).height(90.dp).padding(top = 8.dp, bottom = 2.dp, start = 2.dp, end = 2.dp)
            )

            SimpleCompound(
                title = "",
                value = currentGear,
                valueColor = if (currentGear == "R") Color.Red else Color.White,
                valueFontSize = 120.sp,
                borderColor = Color.White.copy(alpha = 0f),
                backgroundColor = Color.White.copy(alpha = 0f),
                borderWidth = 0.dp,
                modifier = Modifier.width(80.dp).height(155.dp)
            )

            SimpleCompound(
                title = "SPD",
                value = currentSpd.toInt().toString(),
                valueFontSize = 40.sp,
                borderColor = Color.White.copy(alpha = 0f),
                backgroundColor = Color.White.copy(alpha = 0f),
                titleColor = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.width(150.dp).height(90.dp).padding(top = 8.dp, bottom = 2.dp, start = 2.dp, end = 2.dp)
            )
        }
    }
}
