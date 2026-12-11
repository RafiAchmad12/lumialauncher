package com.rafi.lumialauncher.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafi.lumialauncher.data.SystemStatus
import com.rafi.lumialauncher.model.MetroAccent
import com.rafi.lumialauncher.ui.components.MetroStatusBar
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LumiaLockScreen(
    status: SystemStatus,
    totalNotifications: Int,
    accent: MetroAccent,
    onUnlock: () -> Unit,
) {
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val animatedOffset by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = tween(durationMillis = if (isDragging) 0 else 240),
        label = "lockSlide",
    )

    val today = remember { LocalDate.now() }
    val dayName = today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
    val monthName = today.month.getDisplayName(TextStyle.FULL, Locale.getDefault())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, animatedOffset.roundToInt()) }
            .background(Color.Black)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        accent.color.copy(alpha = 0.34f),
                        Color(0xFF0A0A0A),
                        Color.Black,
                    ),
                ),
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { isDragging = true },
                    onVerticalDrag = { _, dragAmount ->
                        val next = dragOffsetY + dragAmount
                        dragOffsetY = next.coerceAtMost(0f)
                    },
                    onDragEnd = {
                        isDragging = false
                        if (dragOffsetY < -180f) {
                            onUnlock()
                        } else {
                            dragOffsetY = 0f
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        dragOffsetY = 0f
                    },
                )
            },
    ) {
        MetroStatusBar(
            status = status,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 24.dp, vertical = 48.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Text(
                text = status.timeText,
                color = Color.White,
                fontSize = 84.sp,
                fontWeight = FontWeight.Thin,
                letterSpacing = (-2).sp,
                lineHeight = 84.sp,
            )

            Text(
                text = dayName,
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Light,
            )

            Text(
                text = "$monthName ${today.dayOfMonth}",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 24.sp,
                fontWeight = FontWeight.Light,
            )

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = if (totalNotifications > 0) {
                    "$totalNotifications active notification${if (totalNotifications > 1) "s" else ""}"
                } else {
                    "Battery ${status.batteryPercent}%${if (status.isCharging) " • Charging" else ""}"
                },
                color = accent.color,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "↑ slide up to unlock",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 13.sp,
                letterSpacing = 0.5.sp,
            )
        }
    }
}
