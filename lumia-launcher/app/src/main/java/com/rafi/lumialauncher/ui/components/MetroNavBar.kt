package com.rafi.lumialauncher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MetroNavBar(
    onBack: () -> Unit,
    onBackLongPress: () -> Unit,
    onStart: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(Color.Black),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Back arrow (<-) — tap: back, long-press: Windows Phone Task Switcher & Cache
        Box(
            modifier = Modifier
                .width(72.dp)
                .height(44.dp)
                .combinedClickable(
                    onClick = { onBack() },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onBackLongPress()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "←",
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 20.sp,
                fontWeight = FontWeight.Light,
            )
        }

        // Classic Windows Phone Start Logo (4-pane perspective flag)
        Box(
            modifier = Modifier
                .width(72.dp)
                .height(44.dp)
                .clickable { onStart() },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                val w = size.width
                val h = size.height
                val gap = w * 0.08f
                val midX = w * 0.45f
                val midY = h * 0.5f

                // Top-left
                drawPath(
                    path = Path().apply {
                        moveTo(0f, h * 0.14f)
                        lineTo(midX - gap, h * 0.07f)
                        lineTo(midX - gap, midY - gap)
                        lineTo(0f, midY - gap)
                        close()
                    },
                    color = Color.White.copy(alpha = 0.9f),
                )
                // Top-right
                drawPath(
                    path = Path().apply {
                        moveTo(midX + gap, h * 0.06f)
                        lineTo(w, 0f)
                        lineTo(w, midY - gap)
                        lineTo(midX + gap, midY - gap)
                        close()
                    },
                    color = Color.White.copy(alpha = 0.9f),
                )
                // Bottom-left
                drawPath(
                    path = Path().apply {
                        moveTo(0f, midY + gap)
                        lineTo(midX - gap, midY + gap)
                        lineTo(midX - gap, h * 0.93f)
                        lineTo(0f, h * 0.86f)
                        close()
                    },
                    color = Color.White.copy(alpha = 0.9f),
                )
                // Bottom-right
                drawPath(
                    path = Path().apply {
                        moveTo(midX + gap, midY + gap)
                        lineTo(w, midY + gap)
                        lineTo(w, h)
                        lineTo(midX + gap, h * 0.94f)
                        close()
                    },
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }

        // Search magnifier
        Box(
            modifier = Modifier
                .width(72.dp)
                .height(44.dp)
                .clickable { onSearch() },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(17.dp)) {
                val r = size.minDimension * 0.34f
                val center = Offset(size.width * 0.42f, size.height * 0.42f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.88f),
                    radius = r,
                    center = center,
                    style = Stroke(width = 2.4f),
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.88f),
                    start = Offset(center.x + r * 0.72f, center.y + r * 0.72f),
                    end = Offset(size.width * 0.92f, size.height * 0.92f),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
