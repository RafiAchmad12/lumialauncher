package com.rafi.lumialauncher.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rafi.lumialauncher.model.AppEntry
import com.rafi.lumialauncher.model.MetroAccent
import com.rafi.lumialauncher.model.PinnedTile
import com.rafi.lumialauncher.model.TileSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.lumiaDataStore by preferencesDataStore(name = "lumia_prefs")

sealed interface TilesState {
    data object Loading : TilesState
    data object NotInitialized : TilesState
    data class Ready(val tiles: List<PinnedTile>) : TilesState
}

class LauncherPrefs(private val context: Context) {

    private object Keys {
        val ACCENT = stringPreferencesKey("accent")
        val TILES = stringPreferencesKey("pinned_tiles")
        val IMMERSIVE_BARS = booleanPreferencesKey("immersive_bars")
        val SHOW_METRO_NAV = booleanPreferencesKey("show_metro_nav")
        val AUTO_LOCK_SCREEN = booleanPreferencesKey("auto_lock_screen")
        val AUTO_SLEEP_ON_OFF = booleanPreferencesKey("auto_sleep_on_off")
    }

    val accentFlow: Flow<MetroAccent> = context.lumiaDataStore.data.map { prefs ->
        val raw = prefs[Keys.ACCENT]
        MetroAccent.entries.firstOrNull { it.name == raw } ?: MetroAccent.AMBER
    }

    val tilesStateFlow: Flow<TilesState> = context.lumiaDataStore.data.map { prefs ->
        val raw = prefs[Keys.TILES]
        if (raw == null) {
            TilesState.NotInitialized
        } else {
            TilesState.Ready(decodeTiles(raw))
        }
    }

    val immersiveBarsFlow: Flow<Boolean> = context.lumiaDataStore.data.map { prefs ->
        prefs[Keys.IMMERSIVE_BARS] ?: true
    }

    val showMetroNavFlow: Flow<Boolean> = context.lumiaDataStore.data.map { prefs ->
        prefs[Keys.SHOW_METRO_NAV] ?: true
    }

    val autoLockScreenFlow: Flow<Boolean> = context.lumiaDataStore.data.map { prefs ->
        prefs[Keys.AUTO_LOCK_SCREEN] ?: false
    }

    val autoSleepOnOffFlow: Flow<Boolean> = context.lumiaDataStore.data.map { prefs ->
        prefs[Keys.AUTO_SLEEP_ON_OFF] ?: true
    }

    suspend fun setAccent(accent: MetroAccent) {
        context.lumiaDataStore.edit { it[Keys.ACCENT] = accent.name }
    }

    suspend fun saveTiles(tiles: List<PinnedTile>) {
        context.lumiaDataStore.edit { it[Keys.TILES] = encodeTiles(tiles) }
    }

    suspend fun setImmersiveBars(enabled: Boolean) {
        context.lumiaDataStore.edit { it[Keys.IMMERSIVE_BARS] = enabled }
    }

    suspend fun setShowMetroNav(enabled: Boolean) {
        context.lumiaDataStore.edit { it[Keys.SHOW_METRO_NAV] = enabled }
    }

    suspend fun setAutoLockScreen(enabled: Boolean) {
        context.lumiaDataStore.edit { it[Keys.AUTO_LOCK_SCREEN] = enabled }
    }

    suspend fun setAutoSleepOnOff(enabled: Boolean) {
        context.lumiaDataStore.edit { it[Keys.AUTO_SLEEP_ON_OFF] = enabled }
    }

    /**
     * Generates a classic Nokia Lumia starter layout matched against apps installed
     * across general Android devices (Samsung, Pixel, Xiaomi, Oppo, Vivo, Motorola, etc.).
     */
    fun buildDefaultTiles(installedApps: List<AppEntry>): List<PinnedTile> {
        fun findApp(vararg hints: String): AppEntry? {
            for (hint in hints) {
                val match = installedApps.firstOrNull {
                    it.packageName.contains(hint, ignoreCase = true) ||
                        it.label.contains(hint, ignoreCase = true)
                }
                if (match != null) return match
            }
            return null
        }

        val candidates = listOfNotNull(
            findApp("dialer", "telecom", "phone")?.let {
                PinnedTile("phone", it.packageName, it.label, TileSize.SMALL)
            },
            findApp("messaging", "mms", "messages")?.let {
                PinnedTile("messages", it.packageName, it.label, TileSize.SMALL)
            },
            findApp("whatsapp", "telegram")?.let {
                PinnedTile("chat", it.packageName, it.label, TileSize.SMALL, customColorHex = 0xFF107C10)
            },
            findApp("vending", "play store", "galaxy store")?.let {
                PinnedTile("store", it.packageName, it.label, TileSize.SMALL)
            },
            findApp("contacts", "people")?.let {
                PinnedTile("people", it.packageName, it.label, TileSize.MEDIUM)
            },
            findApp("music", "spotify", "ytm")?.let {
                PinnedTile("music", it.packageName, it.label, TileSize.SMALL, customColorHex = 0xFF008A00)
            },
            findApp("camera")?.let {
                PinnedTile("camera", it.packageName, it.label, TileSize.SMALL, customColorHex = 0xFF2D2D2D)
            },
            findApp("sbrowser", "chrome", "firefox", "browser")?.let {
                PinnedTile("browser", it.packageName, it.label, TileSize.SMALL, customColorHex = 0xFF0050EF)
            },
            findApp("settings")?.let {
                PinnedTile("settings", it.packageName, it.label, TileSize.SMALL, customColorHex = 0xFF3A3A3A)
            },
            findApp("calendar", "clock")?.let {
                PinnedTile(
                    id = "calendar",
                    packageName = it.packageName,
                    label = it.label,
                    size = TileSize.WIDE,
                    isLiveClockOrCalendar = true,
                )
            },
            findApp("gallery", "photos")?.let {
                PinnedTile("gallery", it.packageName, it.label, TileSize.MEDIUM, customColorHex = 0xFF1BA1E2)
            },
            findApp("youtube", "gmail")?.let {
                PinnedTile("media", it.packageName, it.label, TileSize.MEDIUM, customColorHex = 0xFFA20025)
            },
        )

        if (candidates.isNotEmpty()) return candidates

        return installedApps.take(8).mapIndexed { index, app ->
            PinnedTile(
                id = "${app.packageName}_$index",
                packageName = app.packageName,
                label = app.label,
                size = if (index == 4) TileSize.MEDIUM else TileSize.SMALL,
            )
        }
    }

    private fun encodeTiles(tiles: List<PinnedTile>): String {
        val arr = JSONArray()
        for (t in tiles) {
            val obj = JSONObject().apply {
                put("id", t.id)
                put("pkg", t.packageName)
                put("label", t.label)
                put("size", t.size.name)
                if (t.customColorHex != null) put("color", t.customColorHex)
                put("live", t.isLiveClockOrCalendar)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeTiles(raw: String): List<PinnedTile> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()

        // JSON format (immune to newline / delimiter injection)
        if (trimmed.startsWith("[")) {
            return runCatching {
                val arr = JSONArray(trimmed)
                val list = ArrayList<PinnedTile>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "")
                    val pkg = obj.optString("pkg", "")
                    val label = obj.optString("label", "")
                    if (id.isEmpty() || pkg.isEmpty()) continue
                    val size = TileSize.entries.firstOrNull { it.name == obj.optString("size") }
                        ?: TileSize.SMALL
                    val color = if (obj.has("color")) obj.optLong("color") else null
                    val live = obj.optBoolean("live", false)
                    list.add(PinnedTile(id, pkg, label, size, color, live))
                }
                list
            }.getOrDefault(emptyList())
        }

        // Backward-compatible legacy pipe-delimited decoder
        return trimmed.lines().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size < 4) return@mapNotNull null
            val size = TileSize.entries.firstOrNull { it.name == parts[3] } ?: TileSize.SMALL
            PinnedTile(
                id = parts[0],
                packageName = parts[1],
                label = parts[2],
                size = size,
                customColorHex = parts.getOrNull(4)?.toLongOrNull(),
                isLiveClockOrCalendar = parts.getOrNull(5)?.toBooleanStrictOrNull() ?: false,
            )
        }
    }
}
