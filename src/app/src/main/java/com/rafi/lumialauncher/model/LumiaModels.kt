package com.rafi.lumialauncher.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap

enum class TileSize(val spanCount: Int) {
    SMALL(1),
    MEDIUM(2),
    WIDE(4),
}

enum class MetroAccent(val label: String, val color: Color) {
    AMBER("Amber", Color(0xFFF0A30A)),
    CYAN("Cyan", Color(0xFF1BA1E2)),
    EMERALD("Emerald", Color(0xFF60A917)),
    CRIMSON("Crimson", Color(0xFFA20025)),
    VIOLET("Violet", Color(0xFF6A00FF)),
    COBALT("Cobalt", Color(0xFF0050EF)),
}

@Immutable
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: ImageBitmap?,
)

@Immutable
data class PinnedTile(
    val id: String,
    val packageName: String,
    val label: String,
    val size: TileSize,
    val customColorHex: Long? = null,
    val isLiveClockOrCalendar: Boolean = false,
)
