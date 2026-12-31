package com.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CompoundCardShape = RoundedCornerShape(8.dp)
private val CompoundBadgeShape = RoundedCornerShape(4.dp)

@Composable
fun SimpleCompound(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Color.White,
    valueFontSize: TextUnit = 48.sp,
    titleColor: Color = valueColor.copy(alpha = 0.75f),
    borderColor: Color = valueColor.copy(alpha = 0.75f),
    borderWidth: Dp = 2.dp,
    backgroundColor: Color = Color.Black
) {
    val upperTitle = remember(title) { title.uppercase() }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp)
                .background(backgroundColor, CompoundCardShape)
                .border(borderWidth, borderColor, CompoundCardShape)
                .padding(top = 16.dp, bottom = 8.dp, start = 8.dp, end = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value,
                fontSize = valueFontSize,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = valueColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
        }

        Text(
            text = upperTitle,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = titleColor,
            letterSpacing = 1.sp,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .background(color = backgroundColor, shape = CompoundBadgeShape)
                .padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
