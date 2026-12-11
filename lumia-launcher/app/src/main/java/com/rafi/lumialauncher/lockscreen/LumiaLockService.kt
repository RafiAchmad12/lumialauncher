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

/**
 * Lightweight foreground service that pre-warms LumiaLockScreenActivity on ACTION_SCREEN_OFF
 * and ensures it stays in front on ACTION_SCREEN_ON to minimize One UI lockscreen flicker.
 */
class LumiaLockService : Service() {

    private var armedForWake = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!Settings.canDrawOverlays(this@LumiaLockService)) return

            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    armedForWake = true
                    launchLockScreen(reorderOnly = false)
                }

                Intent.ACTION_SCREEN_ON -> {
                    if (armedForWake || LumiaLockScreenActivity.isShowing) {
                        launchLockScreen(reorderOnly = true)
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
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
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
