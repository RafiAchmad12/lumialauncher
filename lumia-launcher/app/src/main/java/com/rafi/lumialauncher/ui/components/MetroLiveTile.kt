package com.rafi.lumialauncher.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.rafi.lumialauncher.model.PinnedTile
import com.rafi.lumialauncher.model.TileSize
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun MetroLiveTile(
    tile: PinnedTile,
    icon: ImageBitmap?,
    badgeCount: Int,
    accentColor: Color,
    tileHeight: Dp,
    today: LocalDate,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var isPressed by remember { mutableStateOf(false) }
    var targetRotX by remember { mutableFloatStateOf(0f) }
    var targetRotY by remember { mutableFloatStateOf(0f) }
    var showBackFace by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val canFlip = tile.isLiveClockOrCalendar || badgeCount > 0

    // Lifecycle-aware live flip: only ticks while Home screen is actively resumed
    LaunchedEffect(canFlip, lifecycleOwner) {
        if (!canFlip) {
            showBackFace = false
            return@LaunchedEffect
        }
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(5200)
                showBackFace = !showBackFace
            }
        }
    }

    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.955f else 1f,
        animationSpec = tween(durationMillis = 110),
        label = "tileScale",
    )
    val rotXState = animateFloatAsState(
        targetValue = if (isPressed) targetRotX else 0f,
        animationSpec = tween(durationMillis = 110),
        label = "tileRotX",
    )
    val rotYState = animateFloatAsState(
        targetValue = if (isPressed) targetRotY else 0f,
        animationSpec = tween(durationMillis = 110),
        label = "tileRotY",
    )
    val flipAngleState = animateFloatAsState(
        targetValue = if (showBackFace) 180f else 0f,
        animationSpec = tween(durationMillis = 480),
        label = "tileFlip",
    )
    val showFrontFace by remember { derivedStateOf { flipAngleState.value <= 90f } }

    val density = LocalDensity.current.density
    val bgColor = tile.customColorHex?.let { Color(it) } ?: accentColor

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(tileHeight)
            .onSizeChanged { boxSize = it }
            .graphicsLayer {
                cameraDistance = 12f * density
                scaleX = scaleState.value
                scaleY = scaleState.value
                rotationX = rotXState.value + flipAngleState.value
                rotationY = rotYState.value
            }
            .background(bgColor)
            .pointerInput(tile.id) {
                detectTapGestures(
                    onPress = { offset ->
                        val w = boxSize.width.coerceAtLeast(1)
                        val h = boxSize.height.coerceAtLeast(1)
                        val nx = offset.x / w - 0.5f
                        val ny = offset.y / h - 0.5f
                        targetRotX = -ny * 14f
                        targetRotY = nx * 14f
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = { onClick() },
                    onLongPress = {
                        isPressed = false
                        onLongClick()
                    },
                )
            }
            .padding(10.dp),
    ) {
        if (showFrontFace) {
            TileFrontFace(
                tile = tile,
                icon = icon,
                badgeCount = badgeCount,
                today = today,
            )
        } else {
            // Mirror back-face vertically so rotated 180deg text reads upright
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationX = 180f },
            ) {
                TileBackFace(tile = tile, badgeCount = badgeCount)
            }
        }
    }
}

@Composable
private fun TileFrontFace(
    tile: PinnedTile,
    icon: ImageBitmap?,
    badgeCount: Int,
    today: LocalDate,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (tile.size == TileSize.WIDE && tile.isLiveClockOrCalendar) {
            val dayName = remember(today) {
                today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
            }
            val monthName = remember(today) {
                today.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dayName,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Light,
                    )
                    Text(
                        text = "$monthName ${today.year}",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                    )
                }
                Text(
                    text = today.dayOfMonth.toString(),
                    color = Color.White,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Light,
                    modifier = Modifier.align(Alignment.Bottom),
                )
            }
        } else {
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = tile.label,
                        modifier = Modifier.size(if (tile.size == TileSize.SMALL) 36.dp else 48.dp),
                    )
                } else {
                    Text(
                        text = tile.label.take(1).uppercase(),
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Light,
                    )
                }

                if (badgeCount > 0) {
                    Text(
                        text = badgeCount.toString(),
                        color = Color.White,
                        fontSize = if (tile.size == TileSize.SMALL) 20.sp else 28.sp,
                        fontWeight = FontWeight.Light,
                    )
                }
            }
        }

        if (tile.size != TileSize.SMALL) {
            Text(
                text = tile.label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
    }
}

@Composable
private fun TileBackFace(
    tile: PinnedTile,
    badgeCount: Int,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = tile.label,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (badgeCount > 0) {
                    "$badgeCount unread notification${if (badgeCount > 1) "s" else ""}"
                } else {
                    "Tap to open ${tile.label}"
                },
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = tile.label,
            color = Color.White.copy(alpha = 0.75f),
            fontSize = 11.sp,
            maxLines = 1,
        )
    }
}
