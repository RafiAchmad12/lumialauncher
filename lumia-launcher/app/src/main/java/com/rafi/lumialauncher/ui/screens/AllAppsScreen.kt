package com.rafi.lumialauncher.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafi.lumialauncher.model.AppEntry
import com.rafi.lumialauncher.model.MetroAccent
import kotlinx.coroutines.launch

private val ALPHABET_JUMP_CHUNKS: List<List<String>> =
    (listOf("#") + ('a'..'z').map { it.toString() }).chunked(4)

private sealed interface AppListRow {
    data class Header(val letter: String) : AppListRow
    data class App(val entry: AppEntry) : AppListRow
}

@Composable
fun AllAppsScreen(
    apps: List<AppEntry>,
    pinnedPackages: Set<String>,
    accent: MetroAccent,
    onLaunchApp: (AppEntry) -> Unit,
    onPinToStart: (AppEntry) -> Unit,
    onBackToStart: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var showJumpGrid by remember { mutableStateOf(false) }
    var selectedForPin by remember { mutableStateOf<AppEntry?>(null) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val filteredApps = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps else apps.filter { it.label.lowercase().contains(q) }
    }

    val rows = remember(filteredApps) {
        val result = ArrayList<AppListRow>(filteredApps.size + 26)
        var lastHeader: String? = null
        for (app in filteredApps) {
            val ch = app.label.firstOrNull()?.uppercaseChar()
            val header = if (ch != null && ch in 'A'..'Z') ch.lowercase() else "#"
            if (header != lastHeader) {
                result.add(AppListRow.Header(header))
                lastHeader = header
            }
            result.add(AppListRow.App(app))
        }
        result
    }

    val headerIndices = remember(rows) {
        val map = HashMap<String, Int>()
        rows.forEachIndexed { index, row ->
            if (row is AppListRow.Header) {
                map[row.letter] = index
            }
        }
        map
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color.White, CircleShape)
                        .clickable { onBackToStart() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "←", color = Color.White, fontSize = 16.sp)
                }

                Text(
                    text = "apps",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Light,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Classic white Metro search box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "search apps",
                        color = Color(0xFF666666),
                        fontSize = 15.sp,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    cursorBrush = SolidColor(Color.Black),
                    textStyle = TextStyle(color = Color.Black, fontSize = 15.sp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = rows,
                    key = { row ->
                        when (row) {
                            is AppListRow.Header -> "h_${row.letter}"
                            is AppListRow.App -> "a_${row.entry.packageName}"
                        }
                    },
                ) { row ->
                    when (row) {
                        is AppListRow.Header -> {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp, bottom = 2.dp)
                                    .size(36.dp)
                                    .border(1.5.dp, accent.color)
                                    .clickable { showJumpGrid = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = row.letter,
                                    color = accent.color,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Normal,
                                )
                            }
                        }

                        is AppListRow.App -> {
                            val app = row.entry
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = { selectedForPin = app },
                                    )
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(accent.color),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (app.icon != null) {
                                        Image(
                                            bitmap = app.icon,
                                            contentDescription = app.label,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    } else {
                                        Text(
                                            text = app.label.take(1).uppercase(),
                                            color = Color.White,
                                            fontSize = 18.sp,
                                        )
                                    }
                                }

                                Text(
                                    text = app.label,
                                    color = Color.White,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Light,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Iconic Windows Phone Alphabet Jump Overlay
        if (showJumpGrid) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { showJumpGrid = false }
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ALPHABET_JUMP_CHUNKS.forEach { chunk ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            chunk.forEach { letter ->
                                val idx = headerIndices[letter]
                                val enabled = idx != null
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .background(if (enabled) accent.color else Color(0xFF1C1C1C))
                                        .clickable(enabled = enabled) {
                                            showJumpGrid = false
                                            if (idx != null) {
                                                scope.launch { listState.scrollToItem(idx) }
                                            }
                                        },
                                    contentAlignment = Alignment.BottomStart,
                                ) {
                                    Text(
                                        text = letter,
                                        color = if (enabled) Color.White else Color.White.copy(alpha = 0.25f),
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Light,
                                        modifier = Modifier.padding(8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedForPin?.let { app ->
        val alreadyPinned = pinnedPackages.contains(app.packageName)
        AlertDialog(
            onDismissRequest = { selectedForPin = null },
            containerColor = Color(0xFF1A1A1A),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = { Text(app.label, fontWeight = FontWeight.Light, fontSize = 22.sp) },
            text = {
                Text(
                    if (alreadyPinned) {
                        "${app.label} is already pinned to Start. Pin another tile?"
                    } else {
                        "Pin ${app.label} to your Start screen?"
                    },
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onPinToStart(app)
                        selectedForPin = null
                    },
                ) {
                    Text("pin to start", color = accent.color)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedForPin = null }) {
                    Text("cancel", color = Color.White)
                }
            },
        )
    }
}
