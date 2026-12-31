package com.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun TrackGauge(
    modifier: Modifier = Modifier,
    currentRpm: Float,
    currentSpd: Float,
    currentGear: String = "N",
    currentLapFormatted: String,
    lastLapFormatted: String,
    bestLapFormatted: String,
    isLastLapBest: Boolean

) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            SimpleCompound(
                title = "SPD",
                value = currentSpd.toInt().toString(),
                valueFontSize = 60.sp,
                modifier = Modifier.width(200.dp).height(110.dp)
            )
            SimpleCompound(
                title = "RPM",
                value = currentRpm.toInt().toString(),
                valueFontSize = 40.sp,
                modifier = Modifier.width(200.dp).height(90.dp)
            )
        }

        SimpleCompound(
            title = "GEAR",
            value = currentGear,
            valueColor = if (currentGear == "R") Color.Red else Color.White,
            valueFontSize = 150.sp,
            modifier = Modifier.width(150.dp).height(200.dp)
        )

        SimpleComposable(
            title = "LAP TIMES",
            modifier = Modifier.width(200.dp).height(200.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LapTimeRow(
                    time = currentLapFormatted,
                    label = "CURRENT LAP",
                    color = Color.White,
                    isHighlighted = true
                )
                LapTimeRow(
                    time = lastLapFormatted,
                    label = "LAST LAP",
                    color = if (isLastLapBest) Color.Green else Color.Red,
                    isHighlighted = false
                )
                LapTimeRow(
                    time = bestLapFormatted,
                    label = "BEST LAP",
                    color = Color.Magenta,
                    isHighlighted = false
                )
            }
        }
    }
}