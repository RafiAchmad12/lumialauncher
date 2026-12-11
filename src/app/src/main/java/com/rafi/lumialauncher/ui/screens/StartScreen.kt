package com.rafi.lumialauncher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafi.lumialauncher.model.AppEntry
import com.rafi.lumialauncher.model.MetroAccent
import com.rafi.lumialauncher.model.PinnedTile
import com.rafi.lumialauncher.model.TileSize
import com.rafi.lumialauncher.ui.components.MetroLiveTile
import java.time.LocalDate

private data class PlacedTile(
    val tile: PinnedTile,
    val col: Int,
    val row: Int,
    val spanX: Int,
    val spanY: Int,
)

/**
 * Packs tiles into a 4-column Windows Phone Metro grid without row-stretching gaps.
 */
private fun packMetroTiles(tiles: List<PinnedTile>): Pair<List<PlacedTile>, Int> {
    val occupied = mutableListOf<BooleanArray>()
    val placed = ArrayList<PlacedTile>(tiles.size)
    var maxRow = 0

    fun ensureRows(needed: Int) {
        while (occupied.size < needed) {
            occupied.add(BooleanArray(4))
        }
    }

    fun canFit(col: Int, row: Int, spanX: Int, spanY: Int): Boolean {
        if (col + spanX > 4) return false
        ensureRows(row + spanY)
        for (r in row until row + spanY) {
            for (c in col until col + spanX) {
                if (occupied[r][c]) return false
            }
        }
        return true
    }

    fun mark(col: Int, row: Int, spanX: Int, spanY: Int) {
        for (r in row until row + spanY) {
            for (c in col until col + spanX) {
                occupied[r][c] = true
            }
        }
        if (row + spanY > maxRow) maxRow = row + spanY
    }

    for (tile in tiles) {
        val spanX = tile.size.spanCount
        val spanY = if (tile.size == TileSize.SMALL) 1 else 2

        var found = false
        var r = 0
        while (!found) {
            for (c in 0..(4 - spanX)) {
                if (canFit(c, r, spanX, spanY)) {
                    mark(c, r, spanX, spanY)
                    placed.add(PlacedTile(tile, c, r, spanX, spanY))
                    found = true
                    break
                }
            }
            r++
        }
    }

    return placed to maxRow
}

@Composable
fun StartScreen(
    tiles: List<PinnedTile>,
    appsByPackage: Map<String, AppEntry>,
    badgeCounts: Map<String, Int>,
    accent: MetroAccent,
    today: LocalDate,
    onLaunchApp: (AppEntry) -> Unit,
    onSelectAccent: (MetroAccent) -> Unit,
    onResizeTile: (PinnedTile, TileSize) -> Unit,
    onMoveTile: (PinnedTile, Int) -> Unit,
    onUnpinTile: (PinnedTile) -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenLauncherSettings: () -> Unit,
) {
    var editingTile by remember { mutableStateOf<PinnedTile?>(null) }
    val scrollState = rememberScrollState()

    val (placedTiles, totalRows) = remember(tiles) { packMetroTiles(tiles) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val gap = 8.dp
            val cellSize = (maxWidth - gap * 3) / 4
            val gridHeight = if (totalRows == 0) 0.dp else cellSize * totalRows + gap * (totalRows - 1)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight),
            ) {
                for (item in placedTiles) {
                    key(item.tile.id) {
                        val x = (cellSize + gap) * item.col
                        val y = (cellSize + gap) * item.row
                        val w = cellSize * item.spanX + gap * (item.spanX - 1)
                        val h = cellSize * item.spanY + gap * (item.spanY - 1)

                        val app = appsByPackage[item.tile.packageName]
                        val badges = badgeCounts[item.tile.packageName] ?: 0

                        MetroLiveTile(
                            tile = item.tile,
                            icon = app?.icon,
                            badgeCount = badges,
                            accentColor = accent.color,
                            tileHeight = h,
                            today = today,
                            onClick = {
                                if (app != null) {
                                    onLaunchApp(app)
                                } else {
                                    // Uninstalled app ghost tile: open edit sheet so user can unpin it
                                    editingTile = item.tile
                                }
                            },
                            onLongClick = { editingTile = item.tile },
                            modifier = Modifier
                                .offset(x = x, y = y)
                                .width(w),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Start Footer: Accent color dots + All Apps (->) button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MetroAccent.entries.forEach { option ->
                    val isSelected = option == accent
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(option.color)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.35f),
                            )
                            .clickable { onSelectAccent(option) },
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "setup",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clickable { onOpenLauncherSettings() }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color.White, CircleShape)
                        .clickable { onOpenAllApps() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "→",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }

    editingTile?.let { tile ->
        AlertDialog(
            onDismissRequest = { editingTile = null },
            containerColor = Color(0xFF1A1A1A),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            title = {
                Text(text = tile.label, fontWeight = FontWeight.Light, fontSize = 24.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tile size", fontSize = 12.sp, color = Color.White.copy(alpha = 0.65f))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TileSize.entries.forEach { sizeOption ->
                            val active = tile.size == sizeOption
                            Box(
                                modifier = Modifier
                                    .background(if (active) accent.color else Color(0xFF2C2C2C))
                                    .clickable {
                                        onResizeTile(tile, sizeOption)
                                        editingTile = null
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(sizeOption.name.lowercase(), color = Color.White, fontSize = 13.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Position", fontSize = 12.sp, color = Color.White.copy(alpha = 0.65f))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF2C2C2C))
                                .clickable {
                                    onMoveTile(tile, -1)
                                    editingTile = null
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text("move earlier", color = Color.White, fontSize = 13.sp)
                        }
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF2C2C2C))
                                .clickable {
                                    onMoveTile(tile, 1)
                                    editingTile = null
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text("move later", color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingTile = null }) {
                    Text("done", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onUnpinTile(tile)
                        editingTile = null
                    },
                ) {
                    Text("unpin", color = Color(0xFFFF6B6B))
                }
            },
        )
    }
}
