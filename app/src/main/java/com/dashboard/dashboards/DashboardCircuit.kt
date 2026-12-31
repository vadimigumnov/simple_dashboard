package com.dashboard.dashboards

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dashboard.DashboardViewModel
import com.dashboard.components.ShiftLights
import com.dashboard.components.SideLights
import com.dashboard.components.SimpleCompound
import com.dashboard.components.TrackGauge
import com.dashboard.components.WedgeRpmBar
import com.dashboard.formatTime

private const val WarningBlinkHalfPeriodMs = 50L
private const val Track = false
private val WarningOverlayColor = Color.Red

class DashboardCircuit {
    @Composable
    fun DashboardScreen(viewModel: DashboardViewModel) {
        val maxRpm = viewModel.maxRpmState.floatValue
        val currentRpm = viewModel.rpmState.floatValue
        val currentSpd = viewModel.speedState.floatValue
        val absState = viewModel.absState.value
        val tcState = viewModel.tcState.value
        val currentGear = viewModel.gearState.value
        val currentLapTime = viewModel.time0State.intValue
        val lastLapTime = viewModel.time1State.intValue
        val bestLapTime = viewModel.time2State.intValue

        val minRpmLights = maxRpm * 0.80f
        val shiftPoint = maxRpm * 0.90f
        val warningPoint = maxRpm * 0.95f

        val isWarningActive by remember(warningPoint) {
            derivedStateOf { viewModel.rpmState.floatValue >= warningPoint }
        }

        var warningAlpha by remember { mutableFloatStateOf(0f) }
        LaunchedEffect(isWarningActive) {
            if (!isWarningActive) {
                warningAlpha = 0f
                return@LaunchedEffect
            }
            val fullPeriodMs = WarningBlinkHalfPeriodMs * 2L
            while (true) {
                withFrameNanos {
                    val phase = (SystemClock.uptimeMillis() % fullPeriodMs).toFloat() / WarningBlinkHalfPeriodMs
                    val tri = if (phase <= 1f) phase else 2f - phase
                    warningAlpha = 0.25f + tri * 0.70f
                }
            }
        }

        val currentLapFormatted = remember(currentLapTime) { formatTime(currentLapTime.toLong()) }
        val lastLapFormatted = remember(lastLapTime) { formatTime(lastLapTime.toLong()) }
        val bestLapFormatted = remember(bestLapTime) { formatTime(bestLapTime.toLong()) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (isWarningActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = warningAlpha }
                        .background(WarningOverlayColor)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp),
                    verticalAlignment = CenterVertically

                ) {
                    ShiftLights(
                        shiftPoint = shiftPoint,
                        minRpmLights = minRpmLights,
                        rpmProvider = { viewModel.rpmState.floatValue },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.weight(7f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = CenterVertically
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SideLights(
                            modifier = Modifier
                                .width(30.dp)
                                .height(84.dp),
                            active = absState,
                            color = Color.Cyan,
                            amount = 3
                        )
                        SideLights(
                            modifier = Modifier
                                .width(30.dp)
                                .height(56.dp),
                            active = tcState,
                            color = Color.Yellow,
                            amount = 2
                        )
                    }

                    if (Track) {
                        TrackGauge (
                            currentRpm = currentRpm,
                            currentSpd = currentSpd,
                            currentGear = currentGear,
                            currentLapFormatted = currentLapFormatted,
                            lastLapFormatted = lastLapFormatted,
                            bestLapFormatted = bestLapFormatted,
                            isLastLapBest = lastLapTime == bestLapTime,
                            modifier = Modifier
                                .width(600.dp)
                                .height(350.dp)
                        )
                    } else {
                        WedgeRpmBar(
                            currentRpm = currentRpm,
                            maxRpm = maxRpm,
                            redlineRpm = shiftPoint,
                            currentSpd = currentSpd,
                            currentGear = currentGear,
                            modifier = Modifier
                                .width(600.dp)
                                .height(350.dp)
                        )
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SideLights(
                            modifier = Modifier
                                .width(30.dp)
                                .height(84.dp),
                            active = absState,
                            color = Color.Cyan,
                            amount = 3
                        )
                        SideLights(
                            modifier = Modifier
                                .width(30.dp)
                                .height(56.dp),
                            active = tcState,
                            color = Color.Yellow,
                            amount = 2
                        )
                    }
                }

                Row(
                    modifier = Modifier.weight(3f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = CenterVertically
                ) {
                    val bottomSlots = remember {
                        listOf(
                            "LAPS" to 80.dp,
                            "ABS" to 60.dp,
                            "TC1" to 60.dp,
                            "TC2" to 60.dp,
                            "BIAS" to 90.dp,
                            "FUEL" to 90.dp,
                            "F.LAPS" to 80.dp,
                            "MAP" to 60.dp
                        )
                    }
                    bottomSlots.forEach { (title, widthDp) ->
                        SimpleCompound(
                            title = title,
                            value = "--",
                            valueColor = Color.Gray,
                            valueFontSize = 20.sp,
                            modifier = Modifier
                                .width(widthDp)
                                .height(60.dp)
                        )
                    }
                }
            }
        }
    }
}
