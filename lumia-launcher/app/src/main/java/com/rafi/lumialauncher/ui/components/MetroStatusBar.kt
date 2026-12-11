package com.rafi.lumialauncher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafi.lumialauncher.data.SystemStatus

private val SIGNAL_BAR_FRACTIONS = floatArrayOf(0.32f, 0.54f, 0.76f, 1.0f)

@Composable
fun MetroStatusBar(
    status: SystemStatus,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: Signal bars + 4G / Wi-Fi
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Canvas(modifier = Modifier.size(width = 16.dp, height = 11.dp)) {
                val barW = size.width / 5.5f
                val gap = barW * 0.45f
                for (idx in SIGNAL_BAR_FRACTIONS.indices) {
                    val h = size.height * SIGNAL_BAR_FRACTIONS[idx]
                    val x = idx * (barW + gap)
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barW, h),
                    )
                }
            }

            Text(
                text = status.networkLabel,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Right: Battery % + Battery icon + Clock
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (status.isCharging) "⚡${status.batteryPercent}%" else "${status.batteryPercent}%",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )

            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(11.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val bodyW = size.width - 3f
                    drawRect(
                        color = Color.White,
                        topLeft = Offset.Zero,
                        size = Size(bodyW, size.height),
                        style = Stroke(width = 2.2f),
                    )
                    // Positive terminal nub
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(bodyW + 0.5f, size.height * 0.28f),
                        size = Size(2.5f, size.height * 0.44f),
                    )
                    val fillFrac = (status.batteryPercent.coerceIn(0, 100)) / 100f
                    val innerW = (bodyW - 5f) * fillFrac
                    if (innerW > 0f) {
                        drawRect(
                            color = if (status.batteryPercent <= 15 && !status.isCharging) {
                                Color(0xFFE53935)
                            } else {
                                Color.White
                            },
                            topLeft = Offset(2.5f, 2.5f),
                            size = Size(innerW, size.height - 5f),
                        )
                    }
                }
            }

            Text(
                text = status.timeText,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
