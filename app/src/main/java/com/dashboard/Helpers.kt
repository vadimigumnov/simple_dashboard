package com.dashboard

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@SuppressLint("DefaultLocale")
fun formatTime(timeInMillis: Long): String {
    val milliseconds = timeInMillis % 1000
    val totalSeconds = timeInMillis / 1000
    val seconds = totalSeconds % 60
    val minutes = totalSeconds / 60

    val returnTime = if (timeInMillis > 0) { String.format("%d:%02d:%03d", minutes, seconds, milliseconds) } else { String.format("--:--:--") }
    return returnTime
}


@Composable
fun IndicatorLight(text: String, isActive: Boolean, activeColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (isActive) activeColor else Color(0xFF2C2C2C))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isActive) Color.Black else Color(0xFF555555),
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
    }
}