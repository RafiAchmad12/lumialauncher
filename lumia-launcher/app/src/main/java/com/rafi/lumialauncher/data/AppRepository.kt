package com.rafi.lumialauncher.data

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.rafi.lumialauncher.model.AppEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Lightweight, bounded-memory app repository for general Android devices (budget to flagship).
 * Dynamically scales app icons based on screen density (64px–144px) on Dispatchers.IO.
 */
class AppRepository(private val context: Context) {

    private val iconSizePx: Int =
        (48f * context.resources.displayMetrics.density).roundToInt().coerceIn(64, 144)

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val iconCache = LruCache<String, ImageBitmap>(160)
    private var receiverRegistered = false
    private var reloadJob: Job? = null
    @Volatile
    private var hasLoadedOnce = false

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val pkg = intent?.data?.schemeSpecificPart
            if (pkg != null) {
                iconCache.remove(pkg)
            }
            reloadJob?.cancel()
            reloadJob = repoScope.launch {
                delay(300)
                loadApps()
            }
        }
    }

    fun registerPackageReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(packageReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(packageReceiver, filter)
        }
        receiverRegistered = true
    }

    fun unregisterPackageReceiver() {
        if (!receiverRegistered) return
        runCatching { context.unregisterReceiver(packageReceiver) }
        receiverRegistered = false
    }

    fun destroy() {
        unregisterPackageReceiver()
        reloadJob?.cancel()
        repoScope.cancel()
    }

    suspend fun clearIconCache(): Int {
        val count = iconCache.size()
        iconCache.evictAll()
        loadApps(forceRefreshIcons = true)
        return count
    }

    suspend fun ensureLoaded() {
        if (!hasLoadedOnce) {
            loadApps()
        }
    }

    suspend fun loadApps(forceRefreshIcons: Boolean = false) = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPackage = context.packageName
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        val entries = resolved
            .asSequence()
            .filter { it.activityInfo.packageName != selfPackage }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val act = info.activityInfo.name
                val label = info.loadLabel(pm).toString()
                val cached = if (!forceRefreshIcons) iconCache.get(pkg) else null
                val icon = cached ?: runCatching { info.loadIcon(pm) }
                    .getOrNull()
                    ?.toScaledImageBitmap(iconSizePx)
                    ?.also { bmp -> iconCache.put(pkg, bmp) }

                AppEntry(
                    packageName = pkg,
                    activityName = act,
                    label = label,
                    icon = icon,
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .toList()

        _apps.value = entries
        hasLoadedOnce = true
    }

    fun launchApp(entry: AppEntry): Boolean {
        val launchIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(entry.packageName, entry.activityName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrElse {
            val fallback = context.packageManager.getLaunchIntentForPackage(entry.packageName)
            if (fallback != null) {
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(fallback); true }.getOrDefault(false)
            } else {
                false
            }
        }
    }
}

private fun Drawable.toScaledImageBitmap(sizePx: Int): ImageBitmap {
    if (this is BitmapDrawable && bitmap != null && bitmap.width <= sizePx && bitmap.height <= sizePx) {
        return bitmap.asImageBitmap()
    }
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, sizePx, sizePx)
    draw(canvas)
    return bmp.asImageBitmap()
}
