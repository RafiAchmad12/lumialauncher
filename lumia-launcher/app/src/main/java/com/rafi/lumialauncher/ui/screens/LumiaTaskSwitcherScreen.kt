package com.rafi.lumialauncher.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafi.lumialauncher.model.AppEntry
import com.rafi.lumialauncher.model.MetroAccent
import kotlin.math.roundToInt

@Composable
fun LumiaTaskSwitcherScreen(
    recentApps: List<AppEntry>,
    accent: MetroAccent,
    cacheStatusMessage: String?,
    onResumeApp: (AppEntry) -> Unit,
    onCloseTab: (AppEntry) -> Unit,
    onCloseAllTabs: () -> Unit,
    onOpenAppCacheSettings: (AppEntry) -> Unit,
    onClearLauncherCache: () -> Unit,
    onOpenSystemStorage: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060606))
            .padding(vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Minimal Metro Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "tasks",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-0.5).sp,
            )

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "×",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Light,
                )
            }
        }

        // Horizontal Card Stack (Windows Phone 8.1 style — swipe down or tap X to close)
        if (recentApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "no recent apps",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Light,
                )
            }
        } else {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(items = recentApps, key = { it.packageName }) { app ->
                    TaskCard(
                        app = app,
                        accentColor = accent.color,
                        onResume = { onResumeApp(app) },
                        onClose = { onCloseTab(app) },
                        onOpenCache = { onOpenAppCacheSettings(app) },
                    )
                }
            }
        }

        // Minimal Icon-First Bottom Action Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (cacheStatusMessage != null) {
                Text(
                    text = cacheStatusMessage,
                    color = accent.color,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DockActionButton(
                    label = "cache",
                    onClick = onClearLauncherCache,
                ) {
                    BroomIcon(color = Color.White)
                }

                DockActionButton(
                    label = "storage",
                    onClick = onOpenSystemStorage,
                ) {
                    StorageIcon(color = Color.White)
                }

                if (recentApps.isNotEmpty()) {
                    DockActionButton(
                        label = "clear",
                        tint = Color(0xFFFF6B6B),
                        onClick = onCloseAllTabs,
                    ) {
                        CloseAllIcon(color = Color(0xFFFF6B6B))
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskCard(
    app: AppEntry,
    accentColor: Color,
    onResume: () -> Unit,
    onClose: () -> Unit,
    onOpenCache: () -> Unit,
) {
    var dragY by remember(app.packageName) { mutableFloatStateOf(0f) }
    var isDragging by remember(app.packageName) { mutableStateOf(false) }

    val animatedY by animateFloatAsState(
        targetValue = dragY,
        animationSpec = tween(durationMillis = if (isDragging) 0 else 200),
        label = "cardDragY",
    )
    val cardAlpha = (1f - (animatedY / 360f)).coerceIn(0.25f, 1f)

    Box(
        modifier = Modifier
            .width(236.dp)
            .height(370.dp)
            .offset { IntOffset(0, animatedY.roundToInt()) }
            .alpha(cardAlpha)
            .background(Color(0xFF141414))
            .border(1.dp, Color.White.copy(alpha = 0.14f))
            .pointerInput(app.packageName) {
                detectVerticalDragGestures(
                    onDragStart = { isDragging = true },
                    onVerticalDrag = { _, dragAmount ->
                        val next = dragY + dragAmount
                        dragY = next.coerceAtLeast(0f)
                    },
                    onDragEnd = {
                        isDragging = false
                        if (dragY > 150f) {
                            onClose()
                        } else {
                            dragY = 0f
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        dragY = 0f
                    },
                )
            }
            .clickable { onResume() },
    ) {
        // Thin Metro accent top bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(accentColor)
                .align(Alignment.TopCenter),
        )

        // Top-right close X
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(30.dp)
                .background(Color(0xFF242424))
                .clickable { onClose() },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "×",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Light,
            )
        }

        // Center App Icon + Name only
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    modifier = Modifier.size(72.dp),
                )
            } else {
                Text(
                    text = app.label.take(1).uppercase(),
                    color = Color.White,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Light,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = app.label,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Light,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Bottom-right clean Cache shortcut icon
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(0xFF222222))
                .clickable { onOpenCache() },
            contentAlignment = Alignment.Center,
        ) {
            BroomIcon(color = accentColor, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun DockActionButton(
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .border(1.5.dp, tint.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
        Text(
            text = label,
            color = tint.copy(alpha = 0.8f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Normal,
        )
    }
}

@Composable
private fun BroomIcon(
    color: Color,
    modifier: Modifier = Modifier.size(18.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Handle
        drawLine(
            color = color,
            start = Offset(w * 0.72f, h * 0.14f),
            end = Offset(w * 0.45f, h * 0.46f),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round,
        )
        // Brush head
        drawRect(
            color = color,
            topLeft = Offset(w * 0.22f, h * 0.48f),
            size = Size(w * 0.48f, h * 0.34f),
            style = Stroke(width = 2.2f),
        )
        // Bristle lines
        drawLine(
            color = color,
            start = Offset(w * 0.36f, h * 0.56f),
            end = Offset(w * 0.36f, h * 0.8f),
            strokeWidth = 1.8f,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.54f, h * 0.56f),
            end = Offset(w * 0.54f, h * 0.8f),
            strokeWidth = 1.8f,
        )
    }
}

@Composable
private fun StorageIcon(color: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        drawRect(
            color = color,
            topLeft = Offset(w * 0.15f, h * 0.22f),
            size = Size(w * 0.7f, h * 0.24f),
            style = Stroke(width = 2.2f),
        )
        drawRect(
            color = color,
            topLeft = Offset(w * 0.15f, h * 0.54f),
            size = Size(w * 0.7f, h * 0.24f),
            style = Stroke(width = 2.2f),
        )
    }
}

@Composable
private fun CloseAllIcon(color: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        drawLine(
            color = color,
            start = Offset(w * 0.22f, h * 0.22f),
            end = Offset(w * 0.78f, h * 0.78f),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.78f, h * 0.22f),
            end = Offset(w * 0.22f, h * 0.78f),
            strokeWidth = 2.4f,
            cap = StrokeCap.Round,
        )
    }
}
