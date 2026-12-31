package com.dashboard.dashboards

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.dashboard.DashboardViewModel
import com.dashboard.components.ShiftLights
import com.dashboard.components.RpmGauge
import com.dashboard.components.SimpleCompound
import com.dashboard.formatTime

class RallyDashboard {
    @Composable
    fun DashboardScreen(viewModel: DashboardViewModel) {
        val maxRpm = viewModel.maxRpmState.floatValue
        val rpmValue = viewModel.rpmState.floatValue
        val currentSpeed = viewModel.speedState.floatValue
        val currentGear = viewModel.gearState.value
        val currentTime = viewModel.time0State.intValue
        val engineTemp = viewModel.paramState.intValue

        val minRpmLights = maxRpm * 0.80f
        val shiftPoint = maxRpm * 0.90f
        val warningPoint = maxRpm * 0.95f
        val isWarningLightActive = rpmValue >= warningPoint

        val infiniteTransition = rememberInfiniteTransition(label = "BlinkerTransition")

        val blinkAlpha by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 0.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 50, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "BlinkAlpha"
        )

        val bgColor = when {
            isWarningLightActive -> Color.Red.copy(alpha = blinkAlpha)
            else -> Color.Black
        }

        // Dashboard
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = CenterVertically
                ) {
                    Column(
                        modifier = Modifier,
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SimpleCompound(
                            title = "oil temp",
                            value = engineTemp.toString(),
                            valueColor = if (engineTemp > 95) Color.Red else Color.White,
                            valueFontSize = 30.sp,
                            modifier = Modifier
                                .width(110.dp)
                                .height(80.dp)
                        )
                    }
                    Column(
                        modifier = Modifier,
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                    RpmGauge(
                        currentRpm = rpmValue,
                        maxRpm = 8000f,
                        redlineRpm = 6800f,
                        currentGear = currentGear,
                        modifier = Modifier
                            .width(350.dp)
                            .height(350.dp)
                    )
                    }
                    Column(
                        modifier = Modifier,
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SimpleCompound(
                            title = "speed",
                            value = currentSpeed.toInt().toString(),
                            valueColor = Color.White,
                            valueFontSize = 30.sp,
                            modifier = Modifier
                                .width(110.dp)
                                .height(80.dp)
                        )
                    }
                }
            }
        }
    }
}