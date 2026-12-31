package com.dashboard.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

private const val GAUGE_START_ANGLE = 145f
private const val GAUGE_SWEEP_ANGLE = 250f
private const val GAUGE_SEGMENTS = 32
private const val SEGMENT_GAP_ANGLE = 1.5f

@Composable
fun RpmGauge(
    modifier: Modifier = Modifier,
    currentRpm: Float,
    maxRpm: Float = 8000f,
    redlineRpm: Float = 7000f,
    currentGear: String = "N",
    activeColor: Color = Color(0xFF3B82F6),
    redlineColor: Color = Color(0xFFEF4444),
    inactiveColor: Color = Color(0xFF262626)
) {
    val density = LocalDensity.current
    val tickTextPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = with(density) { 16.dp.toPx() }
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
    }
    val textBaselineOffset = remember(tickTextPaint) {
        -(tickTextPaint.descent() + tickTextPaint.ascent()) / 2f
    }

    val safeMaxRpm = maxRpm.coerceAtLeast(1000f)
    val safeRpm = currentRpm.coerceAtLeast(0f)
    val maxThousands = (safeMaxRpm / 1000f).toInt().coerceAtLeast(1)

    val gearStyle = remember {
        TextStyle(
            fontFeatureSettings = "tnum",
            fontSize = 140.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            color = Color.White
        )
    }
    val rpmStyle = remember {
        TextStyle(
            fontFeatureSettings = "tnum",
            fontSize = 30.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            color = Color.White
        )
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val centerYOffset = 20.dp.toPx()
            val center = Offset(width / 2f, (height / 2f) + centerYOffset)

            val outerRadius = (minOf(width, height) / 2f) - 56.dp.toPx()
            val arcStrokeWidth = 28.dp.toPx()
            val arcTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
            val arcSize = Size(outerRadius * 2f, outerRadius * 2f)
            val segmentStroke = Stroke(width = arcStrokeWidth, cap = StrokeCap.Butt)

            val segmentSweepAngle =
                (GAUGE_SWEEP_ANGLE - (GAUGE_SEGMENTS * SEGMENT_GAP_ANGLE)) / GAUGE_SEGMENTS
            val currentProgress = (safeRpm / safeMaxRpm).coerceIn(0f, 1f)
            val activeSegmentsCount = (GAUGE_SEGMENTS * currentProgress).toInt()
            val rpmPerSegment = safeMaxRpm / GAUGE_SEGMENTS

            for (i in 0 until GAUGE_SEGMENTS) {
                val segmentStartAngle = GAUGE_START_ANGLE + i * (segmentSweepAngle + SEGMENT_GAP_ANGLE)
                val segmentRpm = rpmPerSegment * i

                val color = when {
                    i < activeSegmentsCount && segmentRpm >= redlineRpm -> redlineColor
                    i < activeSegmentsCount -> activeColor
                    else -> inactiveColor
                }

                drawArc(
                    color = color,
                    startAngle = segmentStartAngle,
                    sweepAngle = segmentSweepAngle,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = segmentStroke
                )
            }

            val lineRadius = outerRadius + (arcStrokeWidth / 2f) + 4.dp.toPx()
            val tickLength = 10.dp.toPx()
            val lineTopLeft = Offset(center.x - lineRadius, center.y - lineRadius)
            val lineSize = Size(lineRadius * 2f, lineRadius * 2f)

            drawArc(
                color = Color.White.copy(alpha = 0.6f),
                startAngle = GAUGE_START_ANGLE,
                sweepAngle = GAUGE_SWEEP_ANGLE,
                useCenter = false,
                topLeft = lineTopLeft,
                size = lineSize,
                style = Stroke(width = 1.5.dp.toPx())
            )

            val tickStrokePx = 2.dp.toPx()
            val textRadius = lineRadius + tickLength + 14.dp.toPx()
            val canvas = drawContext.canvas.nativeCanvas

            for (i in 0..maxThousands) {
                val fraction = i.toFloat() / maxThousands
                val angleRad = Math.toRadians((GAUGE_START_ANGLE + GAUGE_SWEEP_ANGLE * fraction).toDouble())
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()

                drawLine(
                    color = Color.White,
                    start = Offset(center.x + lineRadius * cosA, center.y + lineRadius * sinA),
                    end = Offset(center.x + (lineRadius + tickLength) * cosA, center.y + (lineRadius + tickLength) * sinA),
                    strokeWidth = tickStrokePx
                )

                canvas.drawText(
                    i.toString(),
                    center.x + textRadius * cosA,
                    center.y + textRadius * sinA + textBaselineOffset,
                    tickTextPaint
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = currentGear,
                modifier = Modifier
                    .padding(top = 60.dp)
                    .fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = gearStyle
            )
            Text(
                text = safeRpm.toInt().toString(),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = rpmStyle
            )
        }
    }
}
