package com.rafi.lumialauncher.lockscreen

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.rafi.lumialauncher.data.LauncherPrefs
import com.rafi.lumialauncher.data.SystemStatusMonitor
import com.rafi.lumialauncher.model.MetroAccent
import com.rafi.lumialauncher.notifications.LumiaNotificationListener
import com.rafi.lumialauncher.ui.screens.LumiaLockScreen
import com.rafi.lumialauncher.ui.theme.MetroTheme

class LumiaLockScreenActivity : ComponentActivity() {

    private lateinit var launcherPrefs: LauncherPrefs
    private lateinit var systemStatusMonitor: SystemStatusMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockWindow()
        hideSystemBars()

        launcherPrefs = LauncherPrefs(applicationContext)
        systemStatusMonitor = SystemStatusMonitor(applicationContext)

        setContent {
            val accent by launcherPrefs.accentFlow.collectAsState(initial = MetroAccent.AMBER)
            val status by systemStatusMonitor.status.collectAsState()
            val badgeCounts by LumiaNotificationListener.badgeCounts.collectAsState()
            val totalNotifications = remember(badgeCounts) { badgeCounts.values.sum() }

            // Require slide-up to unlock; Back key does not bypass lock screen
            BackHandler(enabled = true) { }

            MetroTheme(accent = accent) {
                LumiaLockScreen(
                    status = status,
                    totalNotifications = totalNotifications,
                    accent = accent,
                    onUnlock = { unlockAndClose() },
                )
            }
        }
    }

    private fun configureLockWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun unlockAndClose() {
        val km = getSystemService(KeyguardManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && km != null && km.isKeyguardLocked) {
            km.requestDismissKeyguard(this, null)
        }
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onStart() {
        super.onStart()
        isShowing = true
        systemStatusMonitor.start()
    }

    override fun onStop() {
        super.onStop()
        systemStatusMonitor.stop()
    }

    override fun onDestroy() {
        isShowing = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isShowing: Boolean = false
            private set
    }
}
