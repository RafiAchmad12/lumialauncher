package com.rafi.lumialauncher

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.rafi.lumialauncher.data.AppRepository
import com.rafi.lumialauncher.data.LauncherPrefs
import com.rafi.lumialauncher.data.SystemStatusMonitor
import com.rafi.lumialauncher.data.TilesState
import com.rafi.lumialauncher.lockscreen.LumiaLockService
import com.rafi.lumialauncher.model.AppEntry
import com.rafi.lumialauncher.model.MetroAccent
import com.rafi.lumialauncher.model.PinnedTile
import com.rafi.lumialauncher.model.TileSize
import com.rafi.lumialauncher.notifications.LumiaNotificationListener
import com.rafi.lumialauncher.ui.components.MetroNavBar
import com.rafi.lumialauncher.ui.components.MetroStatusBar
import com.rafi.lumialauncher.ui.screens.AllAppsScreen
import com.rafi.lumialauncher.ui.screens.LumiaLockScreen
import com.rafi.lumialauncher.ui.screens.LumiaTaskSwitcherScreen
import com.rafi.lumialauncher.ui.screens.StartScreen
import com.rafi.lumialauncher.ui.theme.MetroTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var appRepository: AppRepository
    private lateinit var launcherPrefs: LauncherPrefs
    private lateinit var systemStatusMonitor: SystemStatusMonitor

    private var immersiveEnabled = true
    private var autoLockEnabled = false
    private val homePressCounter = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        applyImmersiveSystemBars(true)

        val lumiaApp = application as LumiaApplication
        appRepository = lumiaApp.appRepository
        launcherPrefs = lumiaApp.launcherPrefs
        systemStatusMonitor = SystemStatusMonitor(applicationContext)

        lifecycleScope.launch {
            appRepository.ensureLoaded()
        }

        setContent {
            val accent by launcherPrefs.accentFlow.collectAsState(initial = MetroAccent.AMBER)
            val tilesState by launcherPrefs.tilesStateFlow.collectAsState(initial = TilesState.Loading)
            val immersiveBars by launcherPrefs.immersiveBarsFlow.collectAsState(initial = true)
            val showMetroNav by launcherPrefs.showMetroNavFlow.collectAsState(initial = true)
            val autoLockScreen by launcherPrefs.autoLockScreenFlow.collectAsState(initial = false)
            val autoSleepOnOff by launcherPrefs.autoSleepOnOffFlow.collectAsState(initial = true)
            val apps by appRepository.apps.collectAsState()
            val badgeCounts by LumiaNotificationListener.badgeCounts.collectAsState()
            val systemStatus by systemStatusMonitor.status.collectAsState()
            val homePressTick by homePressCounter

            LaunchedEffect(immersiveBars) {
                immersiveEnabled = immersiveBars
                applyImmersiveSystemBars(immersiveBars)
            }

            LaunchedEffect(autoLockScreen) {
                autoLockEnabled = autoLockScreen
                syncLockService(autoLockScreen)
            }

            val scope = rememberCoroutineScope()
            val pagerState = rememberPagerState(pageCount = { 2 })
            var showSetupDialog by remember { mutableStateOf(false) }
            var showLockScreen by remember { mutableStateOf(false) }
            var showTaskSwitcher by remember { mutableStateOf(false) }
            var cacheStatusMessage by remember { mutableStateOf<String?>(null) }
            val recentApps = remember { mutableStateListOf<AppEntry>() }

            fun launchAndTrack(app: AppEntry) {
                if (appRepository.launchApp(app)) {
                    recentApps.removeAll { it.packageName == app.packageName }
                    recentApps.add(0, app)
                    if (recentApps.size > 12) {
                        recentApps.removeAt(recentApps.lastIndex)
                    }
                }
            }

            // Pressing system Home button resets overlays and returns to Start Screen
            LaunchedEffect(homePressTick) {
                if (homePressTick > 0) {
                    showSetupDialog = false
                    showTaskSwitcher = false
                    showLockScreen = false
                    if (pagerState.currentPage != 0) {
                        pagerState.animateScrollToPage(0)
                    }
                }
            }

            // Initialize default tiles ONLY after DataStore confirms no saved tiles exist
            LaunchedEffect(apps, tilesState) {
                if (apps.isNotEmpty() && tilesState is TilesState.NotInitialized) {
                    launcherPrefs.saveTiles(launcherPrefs.buildDefaultTiles(apps))
                }
            }

            val activeTiles = (tilesState as? TilesState.Ready)?.tiles ?: emptyList()
            val appsByPackage = remember(apps) { apps.associateBy { it.packageName } }
            val pinnedPackages = remember(activeTiles) { activeTiles.map { it.packageName }.toSet() }
            val totalNotifications = remember(badgeCounts) { badgeCounts.values.sum() }

            // Prune uninstalled apps from recentApps automatically
            LaunchedEffect(appsByPackage) {
                if (appsByPackage.isNotEmpty() && recentApps.isNotEmpty()) {
                    recentApps.removeAll { !appsByPackage.containsKey(it.packageName) }
                }
            }

            BackHandler(enabled = true) {
                when {
                    showSetupDialog -> showSetupDialog = false
                    showTaskSwitcher -> showTaskSwitcher = false
                    showLockScreen -> showLockScreen = false
                    pagerState.currentPage != 0 -> scope.launch { pagerState.animateScrollToPage(0) }
                }
            }

            MetroTheme(accent = accent) {
                val density = LocalDensity.current
                val systemStatusVisible = WindowInsets.statusBars.getTop(density) > 0
                val systemNavVisible = WindowInsets.navigationBars.getBottom(density) > 0

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .let { mod -> if (systemStatusVisible) mod.statusBarsPadding() else mod }
                        .let { mod -> if (systemNavVisible) mod.navigationBarsPadding() else mod },
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (!systemStatusVisible) {
                            MetroStatusBar(status = systemStatus)
                        }

                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .weight(1f)
                                .background(Color.Black),
                        ) { page ->
                            if (page == 0) {
                                StartScreen(
                                    tiles = activeTiles,
                                    appsByPackage = appsByPackage,
                                    badgeCounts = badgeCounts,
                                    accent = accent,
                                    today = systemStatus.today,
                                    onLaunchApp = { app -> launchAndTrack(app) },
                                    onSelectAccent = { chosen ->
                                        scope.launch { launcherPrefs.setAccent(chosen) }
                                    },
                                    onResizeTile = { tile, newSize ->
                                        val updated = activeTiles.map {
                                            if (it.id == tile.id) it.copy(size = newSize) else it
                                        }
                                        scope.launch { launcherPrefs.saveTiles(updated) }
                                    },
                                    onMoveTile = { tile, delta ->
                                        val idx = activeTiles.indexOfFirst { it.id == tile.id }
                                        if (idx != -1) {
                                            val target = (idx + delta).coerceIn(0, activeTiles.lastIndex)
                                            if (target != idx) {
                                                val mutable = activeTiles.toMutableList()
                                                val item = mutable.removeAt(idx)
                                                mutable.add(target, item)
                                                scope.launch { launcherPrefs.saveTiles(mutable) }
                                            }
                                        }
                                    },
                                    onUnpinTile = { tile ->
                                        val updated = activeTiles.filterNot { it.id == tile.id }
                                        scope.launch { launcherPrefs.saveTiles(updated) }
                                    },
                                    onOpenAllApps = {
                                        scope.launch { pagerState.animateScrollToPage(1) }
                                    },
                                    onOpenLauncherSettings = { showSetupDialog = true },
                                )
                            } else {
                                AllAppsScreen(
                                    apps = apps,
                                    pinnedPackages = pinnedPackages,
                                    accent = accent,
                                    onLaunchApp = { app -> launchAndTrack(app) },
                                    onPinToStart = { app ->
                                        val newTile = PinnedTile(
                                            id = "${app.packageName}_${System.currentTimeMillis()}",
                                            packageName = app.packageName,
                                            label = app.label,
                                            size = TileSize.SMALL,
                                        )
                                        scope.launch {
                                            launcherPrefs.saveTiles(activeTiles + newTile)
                                            pagerState.animateScrollToPage(0)
                                        }
                                    },
                                    onBackToStart = {
                                        scope.launch { pagerState.animateScrollToPage(0) }
                                    },
                                )
                            }
                        }

                        if (showMetroNav) {
                            MetroNavBar(
                                onBack = {
                                    when {
                                        showSetupDialog -> showSetupDialog = false
                                        showTaskSwitcher -> showTaskSwitcher = false
                                        pagerState.currentPage != 0 -> scope.launch {
                                            pagerState.animateScrollToPage(0)
                                        }
                                    }
                                },
                                onBackLongPress = {
                                    showSetupDialog = false
                                    cacheStatusMessage = null
                                    showTaskSwitcher = !showTaskSwitcher
                                },
                                onStart = {
                                    showSetupDialog = false
                                    showTaskSwitcher = false
                                    scope.launch { pagerState.animateScrollToPage(0) }
                                },
                                onSearch = {
                                    showSetupDialog = false
                                    showTaskSwitcher = false
                                    scope.launch { pagerState.animateScrollToPage(1) }
                                },
                            )
                        }
                    }

                    if (showTaskSwitcher) {
                        LumiaTaskSwitcherScreen(
                            recentApps = recentApps,
                            accent = accent,
                            cacheStatusMessage = cacheStatusMessage,
                            onResumeApp = { app ->
                                showTaskSwitcher = false
                                launchAndTrack(app)
                            },
                            onCloseTab = { app ->
                                recentApps.removeAll { it.packageName == app.packageName }
                            },
                            onCloseAllTabs = {
                                recentApps.clear()
                                cacheStatusMessage = "All recent tabs closed"
                            },
                            onOpenAppCacheSettings = { app ->
                                runCatching {
                                    startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", app.packageName, null)
                                        },
                                    )
                                }
                            },
                            onClearLauncherCache = {
                                scope.launch {
                                    val cleared = appRepository.clearIconCache()
                                    cacheStatusMessage = "Cleared $cleared cached icons & refreshed app list"
                                }
                            },
                            onOpenSystemStorage = {
                                runCatching {
                                    startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
                                }
                            },
                            onDismiss = { showTaskSwitcher = false },
                        )
                    }

                    if (showLockScreen) {
                        LumiaLockScreen(
                            status = systemStatus,
                            totalNotifications = totalNotifications,
                            accent = accent,
                            onUnlock = { showLockScreen = false },
                        )
                    }
                }

                if (showSetupDialog) {
                    AlertDialog(
                        onDismissRequest = { showSetupDialog = false },
                        containerColor = Color(0xFF1A1A1A),
                        titleContentColor = Color.White,
                        textContentColor = Color.White,
                        title = {
                            Text("lumia setup", fontWeight = FontWeight.Light, fontSize = 24.sp)
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Immersive fullscreen", fontSize = 14.sp)
                                    Switch(
                                        checked = immersiveBars,
                                        onCheckedChange = { enabled ->
                                            scope.launch { launcherPrefs.setImmersiveBars(enabled) }
                                        },
                                        colors = SwitchDefaults.colors(checkedTrackColor = accent.color),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Lumia bottom bar", fontSize = 14.sp)
                                    Switch(
                                        checked = showMetroNav,
                                        onCheckedChange = { enabled ->
                                            scope.launch { launcherPrefs.setShowMetroNav(enabled) }
                                        },
                                        colors = SwitchDefaults.colors(checkedTrackColor = accent.color),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Lumia lock on wake", fontSize = 14.sp)
                                    Switch(
                                        checked = autoLockScreen,
                                        onCheckedChange = { enabled ->
                                            if (enabled && !Settings.canDrawOverlays(this@MainActivity)) {
                                                scope.launch { launcherPrefs.setAutoLockScreen(true) }
                                                runCatching {
                                                    startActivity(
                                                        Intent(
                                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                            Uri.fromParts("package", packageName, null),
                                                        ),
                                                    )
                                                }
                                            } else {
                                                scope.launch { launcherPrefs.setAutoLockScreen(enabled) }
                                            }
                                        },
                                        colors = SwitchDefaults.colors(checkedTrackColor = accent.color),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Auto sleep (no AOS)", fontSize = 14.sp)
                                        Text(
                                            text = "Turn display fully off on power button",
                                            fontSize = 11.sp,
                                            color = Color.White.copy(alpha = 0.55f),
                                        )
                                    }
                                    Switch(
                                        checked = autoSleepOnOff,
                                        onCheckedChange = { enabled ->
                                            scope.launch { launcherPrefs.setAutoSleepOnOff(enabled) }
                                        },
                                        colors = SwitchDefaults.colors(checkedTrackColor = accent.color),
                                    )
                                }

                                Text(
                                    text = "reset start layout",
                                    color = Color(0xFFFF6B6B),
                                    fontSize = 13.sp,
                                    modifier = Modifier
                                        .clickable {
                                            showSetupDialog = false
                                            scope.launch {
                                                launcherPrefs.saveTiles(launcherPrefs.buildDefaultTiles(apps))
                                            }
                                        }
                                        .padding(vertical = 4.dp),
                                )
                            }
                        },
                        confirmButton = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = {
                                        showSetupDialog = false
                                        showLockScreen = true
                                    },
                                ) {
                                    Text("lock screen", color = Color.White)
                                }
                                TextButton(
                                    onClick = {
                                        showSetupDialog = false
                                        runCatching {
                                            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                                        }
                                    },
                                ) {
                                    Text("default home", color = accent.color)
                                }
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    showSetupDialog = false
                                    runCatching {
                                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                    }
                                },
                            ) {
                                Text("badge access", color = Color.White)
                            }
                        },
                    )
                }
            }
        }
    }

    private fun syncLockService(enabled: Boolean) {
        val serviceIntent = Intent(this, LumiaLockService::class.java)
        if (enabled && Settings.canDrawOverlays(this)) {
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                runCatching {
                    ContextCompat.startForegroundService(this, serviceIntent)
                }
            }
        } else {
            runCatching { stopService(serviceIntent) }
        }
    }

    private fun applyImmersiveSystemBars(immersive: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (immersive) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveSystemBars(immersiveEnabled)
    }

    override fun onStart() {
        super.onStart()
        systemStatusMonitor.start()
    }

    override fun onStop() {
        super.onStop()
        systemStatusMonitor.stop()
    }

    override fun onResume() {
        super.onResume()
        applyImmersiveSystemBars(immersiveEnabled)
        syncLockService(autoLockEnabled)
        lifecycleScope.launch {
            appRepository.ensureLoaded()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME) || intent.action == Intent.ACTION_MAIN) {
            homePressCounter.intValue += 1
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}
