package com.rafi.lumialauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.rafi.lumialauncher.model.MetroAccent

@Composable
fun MetroTheme(
    accent: MetroAccent,
    content: @Composable () -> Unit,
) {
    val colors = darkColorScheme(
        primary = accent.color,
        onPrimary = Color.White,
        background = Color.Black,
        onBackground = Color.White,
        surface = Color(0xFF141414),
        onSurface = Color.White,
    )

    MaterialTheme(
        colorScheme = colors,
        content = content,
    )
}
