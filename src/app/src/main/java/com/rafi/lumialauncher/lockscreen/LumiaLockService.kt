package com.rafi.lumialauncher.lockscreen

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.rafi.lumialauncher.LumiaApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Battery-friendly lock screen listener.
 * When autoSleepOnOff is enabled (default), pressing Power Off immediately dismisses any
 * active LumiaLockScreenActivity and lets the screen sleep completely (no Always-On-Screen),
 * only presenting LumiaLockScreenActivity once the user wakes the display (ACTION_SCREEN_ON).
 */
class LumiaLockService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var autoSleepOnOff = true

    private var armedForWake = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!Settings.canDrawOverlays(this@LumiaLockService)) {
                stopSelf()
                return
            }

            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    armedForWake = true
                    if (autoSleepOnOff) {
                        // Release lock activity while sleeping so display stays fully OFF (no AOS)
                        LumiaLockScreenActivity.dismissForSleep()
                    } else {
                        // Optional pre-warm without waking the display (turnScreenOn is false)
                        launchLockScreen(reorderOnly = false)
                    }
                }

                Intent.ACTION_SCREEN_ON -> {
                    if (armedForWake || LumiaLockScreenActivity.isShowing) {
                        launchLockScreen(reorderOnly = !autoSleepOnOff)
                    }
                }

                Intent.ACTION_USER_PRESENT -> {
                    armedForWake = false
                }
            }
        }
    }

    private fun launchLockScreen(reorderOnly: Boolean) {
        val lockIntent = Intent(this, LumiaLockScreenActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION or
                    if (reorderOnly) Intent.FLAG_ACTIVITY_REORDER_TO_FRONT else Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        }
        runCatching { startActivity(lockIntent) }
    }

    override fun onCreate() {
        super.onCreate()
        startSilentForeground()

        val prefs = (application as LumiaApplication).launcherPrefs
        serviceScope.launch {
            prefs.autoSleepOnOffFlow.collectLatest { enabled ->
                autoSleepOnOff = enabled
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(screenReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        runCatching { unregisterReceiver(screenReceiver) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startSilentForeground() {
        val channelId = "lumia_lock_service"
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            channelId,
            "Lumia Lock Screen",
            NotificationManager.IMPORTANCE_MIN,
        ).apply {
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
        }
        nm.createNotificationChannel(channel)

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Lumia Lock Screen active")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                1001,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(1001, notification)
        }
    }
}
